package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.CarSpec;
import com.motorworks.CarType;
import com.motorworks.Design;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Headlights that light the road. Each lit car throws a wedge of block light ahead of it, worked out per block (so it
 * has a real beam shape, stops at walls and moves smoothly), and mixed into the light of terrain and mobs on this
 * client only: no light blocks are ever placed in the world. Also draws the faint shafts and the glow of the lamps.
 */
@Environment(EnvType.CLIENT)
public final class Headlights {
    /** Lights switch: worked by the lights key and synced on the car. */
    public static final String[] MODES = {"Auto", "On", "High beam", "Off"};
    private static final double WATCH = 72;
    private static final int RAYS = 9;

    private Headlights() {
    }

    /** One car's beam, fixed once made (chunk builders on other threads read it). */
    private static final class Beam {
        double x, y, z, fx, fz, slope, range, spread, up;
        final double[] reach = new double[RAYS];

        double at(double bx, double by, double bz) {
            double dx = bx - x, dz = bz - z;
            double f = dx * fx + dz * fz;
            if (f < -0.6 || f > range) {
                return 0;
            }
            double l = Math.abs(dx * fz - dz * fx), w = 1.1 + Math.max(0, f) * spread, side = l / w;
            if (side > 1.3) {
                return 0;
            }
            double v = by - (y + f * slope);
            double top = up + Math.max(0, f) * (up > 1 ? 0.16 : 0.03);
            double lv = MathHelper.clamp(top + 1.0 - v, 0, 1) * MathHelper.clamp((v + 4.5 + f * 0.2), 0, 1);
            if (lv <= 0) {
                return 0;
            }
            double r = (dx * fz - dz * fx) / w;                              // which ray this block is on: does it get past the walls?
            double i = MathHelper.clamp((r + 1) / 2 * (RAYS - 1), 0, RAYS - 1);
            int a = (int) i, b = Math.min(RAYS - 1, a + 1);
            double far = reach[a] + (reach[b] - reach[a]) * (i - a);
            double block = MathHelper.clamp(far + 1.2 - f, 0, 1);
            double edge = MathHelper.clamp((1.3 - side) / 0.6, 0, 1), k = f / range;
            return 15 * block * lv * edge * (1 - k * k * k) * MathHelper.clamp(f + 0.6, 0, 1);
        }
    }

    private static volatile Beam[] beams = {};
    private static Set<Long> litSections = new HashSet<>();
    private static List<double[]> last = new ArrayList<>();
    private static int wait;

    // ------------------------------------------------------------------ is it on?

    /** Are this car's lamps lit? */
    public static boolean on(CarEntity car) {
        return switch (car.getLights()) {
            case 1, 2 -> true;
            case 3 -> false;
            default -> car.getControllingPassenger() != null && dark(car);
        };
    }

    static boolean dark(Entity e) {
        World w = e.getEntityWorld();
        BlockPos at = BlockPos.ofFloored(e.getX(), e.getY() + 1.2, e.getZ());
        return CarRenderer.darkOut(w) || Math.max(w.getLightLevel(LightType.SKY, at), w.getLightLevel(LightType.BLOCK, at)) < 9;
    }

    /** Where the lamps are: {x either side, y, z} in blocks, model space; x 0 is a single lamp; null for none. */
    static float[] lamps(CarType t) {
        if (t.design != null) {
            Design d = t.design;
            return new float[]{(d.hw - 3.6f) / 16f, (d.faceTop - 2.4f) / 16f, (d.nose + 0.4f) / 16f};
        }
        return switch (t.id) {
            case "sedan", "taxi", "police", "hatchback", "wagon", "coupe" -> new float[]{10.4f / 16, 10f / 16, 34 / 16f};
            case "sports" -> new float[]{11 / 16f, 10.4f / 16, 32 / 16f};
            case "arc" -> new float[]{11.4f / 16, 11 / 16f, 31 / 16f};
            case "apex" -> new float[]{12 / 16f, 11.6f / 16, 30 / 16f};
            case "pickup", "suv", "van", "minivan" -> new float[]{13 / 16f, 14.5f / 16, 37 / 16f};
            case "offroader" -> new float[]{12.7f / 16, 16.4f / 16, 37 / 16f};
            case "box_truck" -> new float[]{13 / 16f, 14.5f / 16, 50 / 16f};
            case "rv" -> new float[]{13 / 16f, 14.5f / 16, 69 / 16f};
            case "school_bus" -> new float[]{13 / 16f, 18 / 16f, 48 / 16f};
            case "cruiser" -> new float[]{0, 15.4f / 16, 13 / 16f};
            case "dirt_bike" -> new float[]{0, 18.8f / 16, 11 / 16f};
            case "sport_bike" -> new float[]{0, 13.2f / 16, 14.8f / 16};
            case "speedboat" -> new float[]{0, 17.8f / 16, 38.2f / 16};
            case "yacht" -> new float[]{0, 66 / 16f, 7 / 16f};
            case "jet_ski" -> new float[]{0, 11.3f / 16, 14.2f / 16};
            default -> t.isMesh() && !t.isBoat() ? new float[]{0.6f, 0.6f, t.extent()[2]} : null;
        };
    }

    // ------------------------------------------------------------------ light on the world

    /** Block light (0..15, fractional) our beams add at a block; called from chunk builders too. */
    public static double lightAt(int x, int y, int z) {
        Beam[] all = beams;
        double best = 0;
        for (Beam b : all) {
            best = Math.max(best, b.at(x + 0.5, y + 0.5, z + 0.5));
        }
        return best;
    }

    public static boolean any() {
        return beams.length > 0;
    }

    /** Mixes our light into a packed lightmap coordinate. */
    public static int mix(int packed, BlockPos pos) {
        double l = lightAt(pos.getX(), pos.getY(), pos.getZ());
        if (l <= 0.05) {
            return packed;
        }
        int block = packed & 0xFFFF, mine = (int) (l * 16);
        return mine > block ? packed & 0xFFFF0000 | mine : packed;
    }

    /** The same for a plain light level (0..15). */
    public static int level(int was, net.minecraft.world.BlockRenderView world, BlockPos pos) {
        if (was >= 15) {
            return was;
        }
        int mine = (int) Math.round(lightAt(pos.getX(), pos.getY(), pos.getZ()));
        return mine > was && !world.getBlockState(pos).isOpaqueFullCube() ? mine : was;
    }

    static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) {
            beams = new Beam[0];
            litSections.clear();
            last.clear();
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        List<CarEntity> lit = new ArrayList<>();
        for (Entity e : mc.world.getEntities()) {
            if (ClientPrefs.Pref.BEAMS.on() && e instanceof CarEntity c && c.squaredDistanceTo(mc.player) < WATCH * WATCH && on(c) && lamps(c.getCarType()) != null
                    && (CarRenderer.darkOut(mc.world) || dark(c))) {
                lit.add(c);
            }
        }
        lit.sort(java.util.Comparator.comparingDouble(c -> c.squaredDistanceTo(mc.player)));
        if (lit.size() > 12) {
            lit = lit.subList(0, 12);
        }
        List<double[]> now = new ArrayList<>();
        for (CarEntity c : lit) {
            now.add(new double[]{c.getId(), c.getX(), c.getY(), c.getZ(), c.getYaw(), c.getLights() == 2 ? 1 : 0, c.groundPitch});
        }
        if (same(now)) {
            return;
        }
        last = now;
        Beam[] next = new Beam[lit.size()];
        Set<Long> sections = new HashSet<>();
        for (int i = 0; i < next.length; i++) {
            next[i] = beam(mc, lit.get(i), sections);
        }
        beams = next;
        Set<Long> redo = new HashSet<>(litSections);
        redo.addAll(sections);
        litSections = sections;
        for (long s : redo) {
            int x = net.minecraft.util.math.ChunkSectionPos.unpackX(s) << 4, y = net.minecraft.util.math.ChunkSectionPos.unpackY(s) << 4,
                    z = net.minecraft.util.math.ChunkSectionPos.unpackZ(s) << 4;
            mc.worldRenderer.scheduleBlockRenders(x + 1, y + 1, z + 1, x + 14, y + 14, z + 14);        // one section: it adds a block around
        }
        wait = 1;                                                            // every other tick is plenty, and easy on the chunk builder
    }

    private static boolean same(List<double[]> now) {
        if (now.size() != last.size()) {
            return false;
        }
        for (int i = 0; i < now.size(); i++) {
            double[] a = now.get(i), b = last.get(i);
            if (a[0] != b[0] || a[5] != b[5] || Math.abs(a[1] - b[1]) + Math.abs(a[2] - b[2]) + Math.abs(a[3] - b[3]) > 0.12
                    || Math.abs(MathHelper.wrapDegrees(a[4] - b[4])) > 0.7 || Math.abs(a[6] - b[6]) > 2) {
                return false;
            }
        }
        return true;
    }

    private static Beam beam(MinecraftClient mc, CarEntity car, Set<Long> sections) {
        CarType t = car.getCarType();
        float[] p = lamps(t);
        boolean high = car.getLights() == 2, bike = p[0] == 0;
        Beam b = new Beam();
        double r = Math.toRadians(car.getYaw());
        b.fx = -Math.sin(r);
        b.fz = Math.cos(r);
        b.x = car.getX() + b.fx * p[2];
        b.y = car.getY() + p[1] + car.rideOffset();
        b.z = car.getZ() + b.fz * p[2];
        b.slope = -Math.tan(Math.toRadians(MathHelper.clamp(car.groundPitch, -40, 40)));
        int family = t.design != null ? CarSpec.family(t.onlyEra) : CarSpec.era(car.getSpec());
        double age = t.design != null && t.design.decade <= Design.E50 ? 0.7 : family == CarSpec.SEVENTIES ? 0.8 : family == CarSpec.CLASSIC ? 0.88 : family == CarSpec.MODERN ? 1.12 : 1;
        b.range = (high ? 44 : 25) * age * (bike ? 0.9 : 1);
        b.spread = (high ? 0.27 : 0.40) * (bike ? 0.75 : 1);
        b.up = high ? 1.6 : 0.7;
        for (int i = 0; i < RAYS; i++) {
            double side = (i / (double) (RAYS - 1) * 2 - 1), w = 1.1 + b.range * b.spread;
            Vec3d from = new Vec3d(b.x, b.y + 0.15, b.z);
            Vec3d to = from.add(b.fx * b.range + b.fz * side * w, b.slope * b.range + 0.2, b.fz * b.range - b.fx * side * w);
            HitResult hit = mc.world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, car));
            Vec3d d = hit.getPos().subtract(from);
            b.reach[i] = hit.getType() == HitResult.Type.MISS ? b.range + 2 : d.x * b.fx + d.z * b.fz;
        }
        for (double f = 0; f <= b.range + 3; f += 4) {
            double w = 2.5 + f * b.spread * 1.3;
            for (double l = -w; l <= w + 3.9; l += 4) {
                double ll = Math.min(l, w);
                for (double v = -4; v <= 5; v += 4.5) {
                    sections.add(net.minecraft.util.math.ChunkSectionPos.asLong(MathHelper.floor(b.x + b.fx * f + b.fz * ll) >> 4,
                            MathHelper.floor(b.y + b.slope * f + v) >> 4, MathHelper.floor(b.z + b.fz * f - b.fx * ll) >> 4));
                }
            }
        }
        return b;
    }

    // ------------------------------------------------------------------ the shafts and the glare

    static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || ctx.consumers() == null) {
            return;
        }
        boolean night = CarRenderer.darkOut(mc.world);
        VertexConsumerProvider.Immediate vcp = mc.getBufferBuilders().getEntityVertexConsumers();
        RenderLayer layer = GlassLayer.glow();
        VertexConsumer vc = null;
        MatrixStack ms = ctx.matrices();
        Vec3d cam = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
        float td = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(true);
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof CarEntity car) || car.squaredDistanceTo(cam) > 96 * 96 || !on(car)) {
                continue;
            }
            float[] p = lamps(car.getCarType());
            if (p == null) {
                continue;
            }
            float strength = night || dark(car) ? 1f : 0.35f;
            if (vc == null) {
                vc = vcp.getBuffer(layer);
            }
            Vec3d at = car.getLerpedPos(td);
            ms.push();
            ms.translate(at.x - cam.x, at.y - cam.y + MathHelper.lerp(td, car.prevStepOffset, car.stepOffset), at.z - cam.z);
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-car.getYaw(td)));
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(MathHelper.lerp(td, car.prevGroundPitch, car.groundPitch)));
            ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.lerp(td, car.prevGroundRoll, car.groundRoll)));
            ms.translate(0, car.rideOffset(), 0);
            Matrix4f m = ms.peek().getPositionMatrix();
            int family = CarSpec.family(CarSpec.era(car.getSpec()));
            int[] c = family == CarSpec.SEVENTIES ? new int[]{255, 214, 150} : family == CarSpec.CLASSIC ? new int[]{255, 228, 178}
                    : family == CarSpec.MID ? new int[]{255, 242, 214} : new int[]{222, 236, 255};
            double r = Math.toRadians(car.getYaw(td));
            Vec3d fwd = new Vec3d(-Math.sin(r), 0, Math.cos(r)), look = cam.subtract(at.add(fwd.multiply(p[2]))).normalize();
            float facing = (float) MathHelper.clamp(look.dotProduct(fwd) * 1.6, 0, 1);
            boolean high = car.getLights() == 2;
            for (int s = p[0] == 0 ? 1 : -1; s <= 1; s += 2) {
                float x = s * p[0];
                if (strength > 0.9f && facing < 0.95f) {
                    shaft(vc, m, x, p[1], p[2], s * (high ? 0.3f : 0.7f), high ? 9f : 6.5f, high ? 0.25f : 0.05f, c, (int) ((high ? 44 : 36) * (1 - 0.95f * facing)));
                }
                if (facing > 0.02f) {
                    glare(vc, m, x, p[1], p[2] + 0.04f, 0.17f, c, (int) (90 * facing * strength));
                    glare(vc, m, x, p[1], p[2] + 0.05f, 0.34f, c, (int) (46 * facing * strength));
                    glare(vc, m, x, p[1], p[2] + 0.06f, high ? 0.8f : 0.6f, c, (int) (22 * facing * strength));
                }
            }
            ms.pop();
        }
        if (vc != null) {
            vcp.draw(layer);
        }
    }

    /** A soft shaft of light: two crossed fans, brightest along the middle and fading out to the edges and the far end. */
    private static void shaft(VertexConsumer vc, Matrix4f m, float x, float y, float z, float drift, float len, float drop, int[] c, int a) {
        float n = 0.10f, fw = 0.55f + len * 0.17f, fh = 0.30f + len * 0.07f, x1 = x + drift, y1 = y + drop, z1 = z + len;
        for (int e = -1; e <= 1; e += 2) {
            fan(vc, m, x, y, z, x1, y1, z1, e * n, 0, e * fw, 0, c, a);
            fan(vc, m, x, y, z, x1, y1, z1, 0, e * n, 0, e * fh, c, a);
        }
    }

    private static void fan(VertexConsumer vc, Matrix4f m, float x, float y, float z, float x1, float y1, float z1, float nx, float ny, float fx, float fy, int[] c, int a) {
        vc.vertex(m, x, y, z).color(c[0], c[1], c[2], a);
        vc.vertex(m, x + nx, y + ny, z).color(c[0], c[1], c[2], 0);
        vc.vertex(m, x1 + fx, y1 + fy, z1).color(c[0], c[1], c[2], 0);
        vc.vertex(m, x1, y1, z1).color(c[0], c[1], c[2], 0);
    }

    /** An octagonal glow facing forwards, bright in the middle. */
    private static void glare(VertexConsumer vc, Matrix4f m, float x, float y, float z, float r, int[] c, int a) {
        float k = r * 0.4142f;
        float[][] o = {{r, -k}, {r, k}, {k, r}, {-k, r}, {-r, k}, {-r, -k}, {-k, -r}, {k, -r}};
        for (int i = 0; i < 8; i++) {
            float[] p = o[i], q = o[(i + 1) % 8];
            vc.vertex(m, x, y, z).color(c[0], c[1], c[2], a);
            vc.vertex(m, x + p[0], y + p[1], z).color(c[0], c[1], c[2], 0);
            vc.vertex(m, x + q[0], y + q[1], z).color(c[0], c[1], c[2], 0);
            vc.vertex(m, x, y, z).color(c[0], c[1], c[2], a);
        }
    }
}
