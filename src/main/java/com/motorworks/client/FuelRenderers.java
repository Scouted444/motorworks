package com.motorworks.client;

import com.motorworks.CarEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import com.motorworks.fuel.Fuel;
import com.motorworks.fuel.FuelTankBlockEntity;
import com.motorworks.fuel.GasPumpBlock;
import com.motorworks.fuel.GasPumpBlockEntity;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Block entity renderers for the Fuel Tank (2x2x2) and the Gas Pump, built from the same box primitives as the cars. */
final class FuelRenderers {
    private FuelRenderers() {
    }

    /** Fuel tank model, centred on x = z = 0, standing on y = 0, 2 blocks across and tall. {@code level} is 0..1. */
    static void tank(Gfx g, float level) {
        final float a = 0.92f, c = 0.30f;
        // skids
        g.box(-0.94f, 0f, -0.70f, 0.94f, 0.12f, -0.46f, Gfx.TRIM);
        g.box(-0.94f, 0f, 0.46f, 0.94f, 0.12f, 0.70f, Gfx.TRIM);
        // body: an octagonal prism (flat sides, chamfered corners)
        octagon(g, a, c, 0.12f, 1.80f, Gfx.PAINT);
        // reinforcing bands
        octagon(g, a + 0.025f, c + 0.01f, 0.40f, 0.50f, Gfx.PAINT_DARK);
        octagon(g, a + 0.025f, c + 0.01f, 1.40f, 1.50f, Gfx.PAINT_DARK);
        // stepped top and the fill hatch
        octagon(g, a - 0.12f, c - 0.04f, 1.80f, 1.88f, Gfx.PAINT_LIGHT);
        g.box(-0.22f, 1.88f, -0.22f, 0.22f, 1.94f, 0.22f, Gfx.TRIM);
        g.box(-0.16f, 1.94f, -0.16f, 0.16f, 1.98f, 0.16f, Gfx.CHROME);
        // sight gauge on the front (+z): a dark tube showing the fuel level
        float z = a, gy0 = 0.62f, gy1 = 1.30f;
        g.box(-0.10f, gy0 - 0.06f, z, 0.10f, gy1 + 0.06f, z + 0.03f, Gfx.TRIM);
        float lvl = gy0 + (gy1 - gy0) * Math.max(0f, Math.min(1f, level));
        if (lvl > gy0 + 0.005f) {
            g.box(-0.06f, gy0, z + 0.03f, 0.06f, lvl, z + 0.045f, Gfx.AMBER_LIT);
        }
        if (lvl < gy1 - 0.005f) {
            g.box(-0.06f, lvl, z + 0.03f, 0.06f, gy1, z + 0.045f, Gfx.SCREEN_DARK);
        }
        // hazard plate and outlet valve
        g.box(-0.30f, 1.58f, z, 0.30f, 1.72f, z + 0.02f, Gfx.AMBER);
        g.box(0.32f, 0.20f, z, 0.50f, 0.36f, z + 0.10f, Gfx.TRIM);
        g.box(0.36f, 0.36f, z + 0.02f, 0.46f, 0.42f, z + 0.08f, Gfx.TAILLIGHT);
        // ladder up the right side (+x)
        float lx0 = a, lx1 = a + 0.08f;
        g.box(lx0, 0.12f, -0.22f, lx1, 1.88f, -0.17f, Gfx.CHROME);
        g.box(lx0, 0.12f, 0.17f, lx1, 1.88f, 0.22f, Gfx.CHROME);
        for (float y = 0.35f; y < 1.8f; y += 0.28f) {
            g.box(lx0 + 0.01f, y, -0.17f, lx1 - 0.01f, y + 0.04f, 0.17f, Gfx.CHROME);
        }
    }

    /** Octagonal prism of half-width {@code a} with corner chamfers {@code c}, from y0 to y1. */
    private static void octagon(Gfx g, float a, float c, float y0, float y1, int mat) {
        g.box(-a, y0, -a + c, a, y1, a - c, mat);
        float e = a - c;
        // front and back trapezoids
        g.hull(new float[][]{
                {-a, y0, e}, {a, y0, e}, {e, y0, a}, {-e, y0, a},
                {-a, y1, e}, {a, y1, e}, {e, y1, a}, {-e, y1, a}}, mat);
        g.hull(new float[][]{
                {-e, y0, -a}, {e, y0, -a}, {a, y0, -e}, {-a, y0, -e},
                {-e, y1, -a}, {e, y1, -a}, {a, y1, -e}, {-a, y1, -e}}, mat);
    }

    static final class Tank implements BlockEntityRenderer<FuelTankBlockEntity> {
        Tank(BlockEntityRendererFactory.Context ctx) {
        }

        @Override
        public void render(FuelTankBlockEntity be, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light, int overlay) {
            ms.push();
            ms.translate(1.0, 0.0, 1.0);
            Gfx g = new Gfx(ms, vcp, CarRenderer.TEXTURE, light, overlay, 0, false, false);
            g.setSpec(1, 0, 0xFFFFFF);
            tank(g, (float) (be.getFuel() / FuelTankBlockEntity.CAPACITY));
            g.finish();
            ms.pop();
        }

        @Override
        public boolean rendersOutsideBoundingBox(FuelTankBlockEntity be) {
            return true;
        }

        @Override
        public int getRenderDistance() {
            return 96;
        }
    }

    static final class Pump implements BlockEntityRenderer<GasPumpBlockEntity> {
        private final TextRenderer text;

        Pump(BlockEntityRendererFactory.Context ctx) {
            this.text = ctx.getTextRenderer();
        }

        /** World direction of the pump's local +x (its right-hand side, where the nozzle hangs) and +z (front). */
        private static Vec3d local(Direction facing, double x, double y, double z) {
            Vec3i f = facing.getVector(), cw = facing.rotateYClockwise().getVector();
            return new Vec3d(f.getX() * z - cw.getX() * x, y, f.getZ() * z - cw.getZ() * x);
        }

        @Override
        public void render(GasPumpBlockEntity be, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light, int overlay) {
            MinecraftClient mc = MinecraftClient.getInstance();
            Direction facing = be.getCachedState().get(GasPumpBlock.FACING);
            BlockPos bp = be.getPos();
            int full = LightmapTextureManager.MAX_LIGHT_COORDINATE;

            // ---- front: fuel window, screen, brand
            ms.push();
            ms.translate(0.5, 0.0, 0.5);
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-facing.asRotation()));
            float level = (float) be.level();
            boolean windowed = be.getCachedState().getBlock() instanceof GasPumpBlock gp && gp.windowed;
            if (windowed && level > 0.005f) {
                // a block of fuel sitting in the cavity behind the glass, its height following the tanks
                Gfx liquid = new Gfx(ms, vcp, CarRenderer.TEXTURE, light, overlay, 1, false, false);   // amber gasoline
                liquid.setSpec(1, 0, 0xFFFFFF);
                float y0 = 3f / 16f, top = (3f + 11f * level) / 16f;
                float x0 = 4.05f / 16f - 0.5f, x1 = 11.95f / 16f - 0.5f, z0 = 3.05f / 16f - 0.5f, z1 = 12.95f / 16f - 0.5f;
                liquid.box(x0, y0, z0, x1, top, z1, Gfx.PAINT);
                liquid.box(x0, top - 0.01f, z0, x1, top + 0.001f, z1, Gfx.PAINT_LIGHT);
                liquid.finish();
            }
            String big, small;
            int bigColor = 0xFFE8E8E8;
            if (be.getTanks().isEmpty()) {
                small = "No fuel line";
                big = "--";
            } else if (be.getCarId() >= 0) {
                small = be.isPumping() ? "Pumping" : "Done";
                big = Fuel.format(be.getPumped()) + "L";
                bigColor = be.isPumping() ? 0xFFE8E8E8 : 0xFF7CDC5A;
            } else {
                small = "Fuel";
                big = level <= 0.0005f ? "EMPTY" : Math.round(level * 100) + "%";
                if (level <= 0.0005f) {
                    bigColor = 0xFFFF6050;
                }
            }
            ms.push();
            ms.translate(0.0, 1.672, 0.3195);
            ms.scale(1f / 190f, -1f / 190f, 1f / 190f);
            text.draw(small, -text.getWidth(small) / 2f, 0, 0xFF7CDC5A, false, ms.peek().getPositionMatrix(), vcp,
                    TextRenderer.TextLayerType.POLYGON_OFFSET, 0, full);
            float fit = Math.min(1.5f, 82f / Math.max(1, text.getWidth(big)));   // stay inside the screen
            ms.scale(fit, fit, fit);
            text.draw(big, -text.getWidth(big) / 2f, 11f / fit, bigColor, false, ms.peek().getPositionMatrix(), vcp,
                    TextRenderer.TextLayerType.POLYGON_OFFSET, 0, full);
            ms.pop();
            ms.push();
            ms.translate(0.0, 1.872, 0.3135);
            ms.scale(1f / 140f, -1f / 140f, 1f / 140f);
            String brand = "MOTORWORKS";
            text.draw(brand, -text.getWidth(brand) / 2f, 0, 0xFFFFFFFF, false, ms.peek().getPositionMatrix(), vcp,
                    TextRenderer.TextLayerType.POLYGON_OFFSET, 0, light);
            ms.pop();
            ms.pop();

            // ---- the hose, from the pump's side to wherever the nozzle is
            Vec3d base = Vec3d.of(bp);
            Vec3d outlet = base.add(0.5, 0, 0.5).add(local(facing, 0.578, 1.594, -0.141));
            Vec3d out = local(facing, 1, 0, 0);
            Vec3d end;
            Vec3d endDir = null;
            if (be.getCarId() >= 0 && mc.world != null && mc.world.getEntityById(be.getCarId()) instanceof CarEntity car) {
                float yaw = MathHelper.lerp(tickDelta, car.prevYaw, car.getYaw());
                Vec3d filler = filler(car, yaw, tickDelta);
                double r = Math.toRadians(yaw);
                Vec3d left = new Vec3d(Math.cos(r), 0, Math.sin(r));
                endDir = left.multiply(-1);
                // the nozzle model's spout tip is 0.34 in front of and 0.12 below its centre (at this scale):
                // put the centre so the tip goes just inside the open filler
                Vec3d at = filler.subtract(left.multiply(0.31)).add(0, 0.118, 0);
                end = at.subtract(left.multiply(0.35)).add(0, -0.044, 0);
                ms.push();
                ms.translate(at.x - base.x, at.y - base.y, at.z - base.z);
                ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
                ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90));
                ms.scale(0.7f, 0.7f, 0.7f);
                drawNozzle(mc, ms, vcp, light, overlay);
                ms.pop();
            } else if (be.getHolder() != null && mc.world != null && mc.world.getPlayerByUuid(be.getHolder()) != null) {
                end = hand(mc, mc.world.getPlayerByUuid(be.getHolder()), tickDelta);
            } else if (be.getHolder() == null) {
                // hanging on the side mount, spout up in the hook
                ms.push();
                ms.translate(0.5, 0.0, 0.5);
                ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-facing.asRotation()));
                ms.translate(0.77, 1.0, 0.0375);
                ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90));
                ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
                ms.scale(0.8f, 0.8f, 0.8f);
                drawNozzle(mc, ms, vcp, light, overlay);
                ms.pop();
                end = base.add(0.5, 0, 0.5).add(local(facing, 0.72, 0.6, 0.0375));
                endDir = new Vec3d(0, -1, 0);
            } else {
                end = null;
            }
            if (end != null) {                               // (after the nozzle: drawing an item ends any batch already open)
                Gfx g = new Gfx(ms, vcp, CarRenderer.TEXTURE, light, overlay, 14, false, false);
                g.setSpec(1, 0, 0xFFFFFF);
                hose(g, base, outlet, out, end, endDir, bp.getY() + 0.04);
                g.finish();
            }
        }

        private static final net.minecraft.item.ItemStack NOZZLE = new net.minecraft.item.ItemStack(com.motorworks.Motorworks.FUEL_NOZZLE);

        /** The nozzle's own item model, centred on the current matrix. */
        private static void drawNozzle(MinecraftClient mc, MatrixStack ms, VertexConsumerProvider vcp, int light, int overlay) {
            mc.getItemRenderer().renderItem(NOZZLE, net.minecraft.client.render.model.json.ModelTransformationMode.NONE, light, overlay,
                    ms, vcp, mc.world, 0);
        }

        @Override
        public boolean rendersOutsideBoundingBox(GasPumpBlockEntity be) {
            return true;
        }

        @Override
        public int getRenderDistance() {
            return 96;
        }
    }

    /** Where a car's fuel filler is: the rear quarter on its right-hand side. */
    static Vec3d filler(CarEntity car, float yaw, float delta) {
        return car.getLerpedPos(delta).add(0, MathHelper.lerp(delta, car.prevStepOffset, car.stepOffset), 0).add(car.fuelCapOffset(yaw));
    }

    /** Roughly where a player's main hand is, holding something out in front. */
    static Vec3d hand(MinecraftClient mc, PlayerEntity p, float delta) {
        boolean left = p.getMainArm() == net.minecraft.util.Arm.LEFT;
        double side = left ? -1 : 1;
        if (p == mc.player && mc.options.getPerspective().isFirstPerson()) {
            Vec3d eye = p.getCameraPosVec(delta);
            Vec3d fwd = p.getRotationVec(delta);
            double yaw = Math.toRadians(MathHelper.lerp(delta, p.prevYaw, p.getYaw()));
            Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
            return eye.add(fwd.multiply(0.55)).add(right.multiply(0.32 * side)).add(0, -0.32, 0);
        }
        double yaw = Math.toRadians(MathHelper.lerp(delta, p.prevBodyYaw, p.bodyYaw));
        Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        return p.getLerpedPos(delta).add(0, p.isInSneakingPose() ? 0.55 : 0.72, 0)
                .add(right.multiply(0.36 * side)).add(fwd.multiply(0.32));
    }

    /**
     * The hose: a square rubber tube that leaves the pump's side, droops under its own weight (lying along the ground
     * when there's slack) and rises to the nozzle. Built from short straight sections, like everything else here.
     */
    static void hose(Gfx g, Vec3d origin, Vec3d a, Vec3d aDir, Vec3d b, Vec3d bDir, double ground) {
        double dist = a.distanceTo(b);
        double slack = MathHelper.clamp(1.0 - dist / GasPumpBlockEntity.HOSE_REACH, 0.0, 1.0);
        double k = 0.55 + 0.75 * slack;
        Vec3d p1 = a.add(aDir.multiply(0.3)).add(0, -(a.y - ground) * k, 0);
        Vec3d p2 = b.add(0, -(b.y - ground) * k, 0);
        if (bDir != null) {
            p2 = p2.add(bDir.multiply(0.25));
        }
        int n = 28;
        Vec3d[] pts = new Vec3d[n + 1];
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, u = 1 - t;
            Vec3d p = a.multiply(u * u * u).add(p1.multiply(3 * u * u * t)).add(p2.multiply(3 * u * t * t)).add(b.multiply(t * t * t));
            if (i > 0 && i < n) {
                p = new Vec3d(p.x, Math.max(p.y, ground + 0.045), p.z);   // it lies on the floor rather than sinking into it
            }
            pts[i] = p.subtract(origin);
        }
        final double r = 0.042;
        float[][] prev = null;
        for (int i = 0; i <= n; i++) {
            Vec3d t = pts[Math.min(n, i + 1)].subtract(pts[Math.max(0, i - 1)]);
            if (t.lengthSquared() < 1e-9) {
                t = new Vec3d(0, 1, 0);
            }
            t = t.normalize();
            Vec3d side = t.crossProduct(new Vec3d(0, 1, 0));
            if (side.lengthSquared() < 1e-6) {
                side = t.crossProduct(new Vec3d(1, 0, 0));
            }
            side = side.normalize().multiply(r);
            Vec3d up = side.crossProduct(t).normalize().multiply(r);
            Vec3d c = pts[i];
            float[][] ring = {
                    f(c.add(side).add(up)), f(c.subtract(side).add(up)), f(c.subtract(side).subtract(up)), f(c.add(side).subtract(up))};
            if (prev != null) {
                g.hull(new float[][]{prev[0], prev[1], prev[2], prev[3], ring[0], ring[1], ring[2], ring[3]}, Gfx.GLOSS_BLACK);
            }
            prev = ring;
        }
    }

    private static float[] f(Vec3d v) {
        return new float[]{(float) v.x, (float) v.y, (float) v.z};
    }
}
