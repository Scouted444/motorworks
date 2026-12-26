package com.motorworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.motorworks.CarEntity;
import com.motorworks.CarType;
import com.motorworks.ModSounds;
import com.motorworks.Surface;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/** What tyres leave behind: black marks and smoke on hard ground, dust and flying dirt on soft, and the noise of both. */
@Environment(EnvType.CLIENT)
public final class TyreMarks {
    /** One short piece of a tyre mark: its two ends (left and right edges), and when it was laid. */
    private record Mark(float x0, float z0, float x1, float z1, float x2, float z2, float x3, float z3, float y, long born, float dark) {
    }

    private static final int LIFE = 20 * 25, MOST = 2400;
    private static final ArrayDeque<Mark> MARKS = new ArrayDeque<>();
    /** Per car, per wheel: where its mark had got to {x, y, z}, or null if that wheel isn't marking. */
    private static final Map<CarEntity, double[][]> LAST = new WeakHashMap<>();
    private static final Map<CarEntity, Loop[]> SOUNDS = new WeakHashMap<>();
    private static Object world;

    private TyreMarks() {
    }

    public static void tick(Minecraft mc) {
        if (mc.level != world) {
            world = mc.level;
            MARKS.clear();
            LAST.clear();
            SOUNDS.clear();
        }
        if (mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        long now = mc.level.getGameTime();
        while (!MARKS.isEmpty() && (now - MARKS.peekFirst().born > LIFE || MARKS.size() > MOST)) {
            MARKS.pollFirst();
        }
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof CarEntity car && !car.getCarType().isBoat() && car.distanceToSqr(mc.player) < 96 * 96) {
                tickCar(mc, car, now);
            }
        }
    }

    private static void tickCar(Minecraft mc, CarEntity car, long now) {
        BlockState ground = car.groundState;
        Surface surface = car.surface;
        double v = Math.abs(car.getMeasuredSpeed());
        CarType t = car.getCarType();
        float rear = car.rearSkid, front = car.frontSkid, spin = car.wheelspin;
        double fwdDrive = car.driveFront();
        float rearAll = Math.max(rear, (float) (spin * (fwdDrive < 0.95 ? 1 : 0))), frontAll = Math.max(front, (float) (spin * (fwdDrive > 0.05 ? 1 : 0)));
        smoking(car);
        sounds(mc, car, surface, ground, v, Math.max(rearAll, frontAll));
        if (ground == null || v < 0.02 && spin < 0.1) {
            LAST.remove(car);
            return;
        }
        double yaw = Math.toRadians(car.getYRot()), fx = -Math.sin(yaw), fz = Math.cos(yaw), lx = Math.cos(yaw), lz = Math.sin(yaw);
        double half = t.wheelbase / 2, track = t.isBike() ? 0 : t.width * 0.40;
        double[][] last = LAST.computeIfAbsent(car, c -> new double[4][]);
        for (int w = 0; w < 4; w++) {
            boolean back = w >= 2;
            int side = w % 2 == 0 ? 1 : -1;
            if (t.isBike() && side < 0) {
                continue;
            }
            float slip = back ? rearAll : frontAll;
            double x = car.getX() + fx * (back ? -half : half) + lx * side * track, z = car.getZ() + fz * (back ? -half : half) + lz * side * track;
            double y = car.getY();
            if (surface.loose) {
                last[w] = null;
                if (!ClientPrefs.Pref.DUST.on()) {
                    continue;
                }
                // it always kicks up a bit; more the faster it goes and the more it slides
                double chance = (v - 0.18) * 0.7 + slip * 0.9;
                if (back && mc.level.getRandom().nextDouble() < chance && ground.getRenderShape() != RenderShape.INVISIBLE) {
                    mc.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, y + 0.12, z,
                            -fx * v * 0.8 + (mc.level.getRandom().nextDouble() - 0.5) * 0.2, 0.12 + 0.2 * v, -fz * v * 0.8 + (mc.level.getRandom().nextDouble() - 0.5) * 0.2);
                }
                if (back && surface != Surface.MUD && surface != Surface.SNOW && !mc.level.isRainingAt(car.blockPosition().above()) && mc.level.getRandom().nextDouble() < chance * 0.35) {
                    mc.level.addParticle(ParticleTypes.POOF, x, y + 0.15, z, -fx * v * 0.15, 0.02, -fz * v * 0.15);
                }
                continue;
            }
            if (slip < 0.25 || surface == Surface.ICE) {
                last[w] = null;
                continue;
            }
            if (ClientPrefs.Pref.DUST.on() && mc.level.getRandom().nextFloat() < slip * 0.55f) {
                mc.level.addParticle(ParticleTypes.POOF, x, y + 0.1, z, (mc.level.getRandom().nextDouble() - 0.5) * 0.04, 0.025, (mc.level.getRandom().nextDouble() - 0.5) * 0.04);
            }
            double[] was = last[w];
            last[w] = new double[]{x, y, z};
            if (was == null || Math.abs(was[1] - y) > 0.05) {
                continue;
            }
            double dx = x - was[0], dz = z - was[2], len = Math.hypot(dx, dz);
            if (len < 0.02 || len > 4) {
                last[w] = len > 4 ? null : was;
                continue;
            }
            double hw = (t.isBike() ? 0.07 : 0.11), nx = -dz / len * hw, nz = dx / len * hw;
            if (!ClientPrefs.Pref.MARKS.on()) {
                continue;
            }
            MARKS.addLast(new Mark((float) (was[0] + nx), (float) (was[2] + nz), (float) (x + nx), (float) (z + nz),
                    (float) (x - nx), (float) (z - nz), (float) (was[0] - nx), (float) (was[2] - nz), (float) y, now, 0.25f + 0.35f * slip));
        }
    }

    /** A battered engine smokes: grey first, then black; a broken one pours it out. */
    private static void smoking(CarEntity car) {
        float c = car.getCondition();
        if (c >= 50f || !car.isVehicle() && c > 0f) {
            return;
        }
        var random = car.level().getRandom();
        if (random.nextFloat() > (c <= 0 ? 0.35f : c < 25f ? 0.5f : 0.2f)) {
            return;
        }
        float[] ext = car.getCarType().extent();
        double yaw = Math.toRadians(car.getYRot()), fx = -Math.sin(yaw), fz = Math.cos(yaw), lx = Math.cos(yaw), lz = Math.sin(yaw);
        boolean behind = car.getCarType().design != null && car.getCarType().design.rear == com.motorworks.Design.Rear.MID || car.getCarType() == CarType.APEX;
        double z = behind ? ext[1] + 0.7 : ext[2] - 0.7, x = (random.nextDouble() - 0.5) * 0.9;
        car.level().addParticle(c < 25f ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, car.getX() + fx * z + lx * x,
                car.getY() + Math.min(1.1, ext[3] * 0.62), car.getZ() + fz * z + lz * x, 0, 0.05, 0);
    }

    // ------------------------------------------------------------------ noise

    private static void sounds(Minecraft mc, CarEntity car, Surface surface, BlockState ground, double v, float slip) {
        Loop[] loops = SOUNDS.computeIfAbsent(car, c -> new Loop[2]);
        boolean hard = ground != null && !surface.loose && surface != Surface.ICE;
        float squeal = hard && slip > 0.3f && !mc.level.isRainingAt(car.blockPosition().above()) ? (slip - 0.2f) * 0.6f : 0f;
        float crunch = ground != null && surface.loose && surface != Surface.SNOW ? (float) Math.clamp((v - 0.05) * 0.55 + slip * 0.35, 0, 0.7) : 0f;
        if (surface == Surface.DIRT || surface == Surface.MUD) {
            crunch *= 0.45f;
        }
        play(mc, car, loops, 0, ModSounds.SKID, squeal, 0.85f + (float) Math.min(0.35, v * 0.25));
        play(mc, car, loops, 1, ModSounds.GRAVEL, crunch, 0.75f + (float) Math.min(0.5, v * 0.4));
    }

    private static void play(Minecraft mc, CarEntity car, Loop[] loops, int i, SoundEvent event, float volume, float pitch) {
        Loop l = loops[i];
        if (l != null && l.isStopped()) {
            l = loops[i] = null;
        }
        if (l == null) {
            if (volume < 0.03f) {
                return;
            }
            l = loops[i] = new Loop(car, event);
            mc.getSoundManager().play(l);
        }
        l.want = volume;
        l.wantPitch = pitch;
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final CarEntity car;
        float want, wantPitch = 1f;
        private int quiet;

        Loop(CarEntity car, SoundEvent event) {
            super(event, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.car = car;
            this.looping = true;
            this.volume = 0.02f;
            this.x = car.getX();
            this.y = car.getY();
            this.z = car.getZ();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            quiet = want < 0.03f ? quiet + 1 : 0;
            if (car.isRemoved() || quiet > 12) {
                stop();
                return;
            }
            x = car.getX();
            y = car.getY();
            z = car.getZ();
            volume += (want - volume) * 0.35f;
            pitch += (wantPitch - pitch) * 0.3f;
        }
    }

    // ------------------------------------------------------------------ drawing the marks

    static void render(LevelSubmitContext ctx) {
        if (MARKS.isEmpty() || Minecraft.getInstance().level == null) {
            return;
        }
        long now = Minecraft.getInstance().level.getGameTime();
        Vec3 cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
        Batch batch = new Batch(ctx.submitNodeCollector());
        PoseStack ms = ctx.poseStack();
        Matrix4f m = ms.last().pose();
        VertexConsumer vc = batch.getBuffer(RenderTypes.debugQuads());
        int i = 0;
        for (Iterator<Mark> it = MARKS.iterator(); it.hasNext(); i++) {
            Mark k = it.next();
            float dx = (float) (k.x0 - cam.x), dz = (float) (k.z0 - cam.z);
            float d2 = dx * dx + dz * dz;
            if (d2 > 80 * 80) {
                continue;
            }
            float age = (now - k.born) / (float) LIFE;
            float a = k.dark * Math.min(1f, (1f - age) * 2.5f);
            if (a <= 0.02f) {
                continue;
            }
            // lifted a hair off the road, a touch more the further away it is, so it never flickers
            float y = (float) (k.y - cam.y) + 0.008f + (float) Math.sqrt(d2) * 0.0009f + (i & 7) * 0.0002f;
            vc.addVertex(m, dx, y, dz).setColor(0.04f, 0.04f, 0.045f, a);
            vc.addVertex(m, (float) (k.x1 - cam.x), y, (float) (k.z1 - cam.z)).setColor(0.04f, 0.04f, 0.045f, a);
            vc.addVertex(m, (float) (k.x2 - cam.x), y, (float) (k.z2 - cam.z)).setColor(0.04f, 0.04f, 0.045f, a);
            vc.addVertex(m, (float) (k.x3 - cam.x), y, (float) (k.z3 - cam.z)).setColor(0.04f, 0.04f, 0.045f, a);
        }
        batch.send();
    }
}
