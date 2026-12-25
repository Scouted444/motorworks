package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.block.BoomGateBlock;
import com.motorworks.block.CarLiftBlock;
import com.motorworks.block.EvChargerBlock;
import com.motorworks.block.TurntableBlock;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** The parts of the garage blocks that move: lift platforms, the turntable, gate arms and charging cables. */
@Environment(EnvType.CLIENT)
final class GarageRenderers {
    private GarageRenderers() {
    }

    private static final int RED = 14, YELLOW = 4, GREY = 7, LIGHT = 8;

    private static Gfx gfx(MatrixStack ms, VertexConsumerProvider vcp, int light, int overlay, int color) {
        Gfx g = new Gfx(ms, vcp, CarRenderer.TEXTURE, light, overlay, color, true, false);
        g.setSpec(1, 0, 0xFFFFFF);
        return g;
    }

    /** Drawn far wider than its own block: keep it on screen when the block itself isn't. */
    private abstract static class Wide<T extends net.minecraft.block.entity.BlockEntity> implements BlockEntityRenderer<T> {
        @Override
        public boolean rendersOutsideBoundingBox(T be) {
            return true;
        }

        @Override
        public int getRenderDistance() {
            return 96;
        }
    }

    static final class Lift extends Wide<CarLiftBlock.Entity> {
        Lift(BlockEntityRendererFactory.Context ctx) {
        }

        @Override
        public void render(CarLiftBlock.Entity be, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light, int overlay) {
            float h = (float) MathHelper.lerp(tickDelta, be.prevLift, be.lift);
            if (be.getWorld() != null) {
                light = WorldRenderer.getLightmapCoordinates(be.getWorld(), be.getPos().up());
            }
            ms.push();
            ms.translate(0.5, 0, 0.5);
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-be.yaw));
            Gfx g = gfx(ms, vcp, light, overlay, YELLOW);
            float top = Math.max(0.20f, h), under = top - 0.10f;
            for (int s = -1; s <= 1; s += 2) {                      // two runways, one under each side's tyres
                float a = s * 0.52f, b = s * 1.02f, x0 = Math.min(a, b), x1 = Math.max(a, b);
                g.box(x0, under, -1.95f, x1, top - 0.02f, 1.95f, Gfx.PAINT);
                g.box(x0 + 0.05f, top - 0.02f, -1.90f, x1 - 0.05f, top, 1.90f, Gfx.MESH);
                g.hull(new float[][]{{x0, under, 1.95f}, {x1, under, 1.95f}, {x1, top - 0.02f, 1.95f}, {x0, top - 0.02f, 1.95f},       // little ramps at the ends
                        {x0, under, 2.25f}, {x1, under, 2.25f}, {x1, under + 0.02f, 2.25f}, {x0, under + 0.02f, 2.25f}}, Gfx.PAINT_DARK);
                g.hull(new float[][]{{x0, under, -2.25f}, {x1, under, -2.25f}, {x1, under + 0.02f, -2.25f}, {x0, under + 0.02f, -2.25f},
                        {x0, under, -1.95f}, {x1, under, -1.95f}, {x1, top - 0.02f, -1.95f}, {x0, top - 0.02f, -1.95f}}, Gfx.PAINT_DARK);
            }
            if (under > 0.18f) {
                float reach = 1.5f * (float) Math.sqrt(Math.max(0.15, 1 - (under / 1.9f) * (under / 1.9f) * 0.75f));
                g.box(-0.62f, 0.0f, -1.6f, -0.50f, 0.10f, 1.6f, Gfx.TRIM);
                g.box(0.50f, 0.0f, -1.6f, 0.62f, 0.10f, 1.6f, Gfx.TRIM);
                for (int s = -1; s <= 1; s += 2) {                  // the scissors
                    g.bar(s * 0.60f, 0.10f, -reach, s * 0.60f, under, reach, 0.07f, 0.12f, Gfx.PAINT_DARK);
                    g.bar(s * 0.51f, 0.10f, reach, s * 0.51f, under, -reach, 0.07f, 0.12f, Gfx.PAINT_LIGHT);
                }
                float mid = (0.10f + under) / 2;
                g.box(-0.66f, mid - 0.04f, -0.04f, 0.66f, mid + 0.04f, 0.04f, Gfx.CHROME);     // pivot
                g.bar(0, 0.14f, -0.35f, 0, mid, 0f, 0.12f, 0.12f, Gfx.CHROME);                 // hydraulic ram
                g.box(-0.60f, under - 0.05f, reach - 0.05f, 0.60f, under, reach + 0.05f, Gfx.PAINT_DARK);
                g.box(-0.60f, under - 0.05f, -reach - 0.05f, 0.60f, under, -reach + 0.05f, Gfx.PAINT_DARK);
            }
            g.finish();
            ms.pop();
        }
    }

    static final class Turntable extends Wide<TurntableBlock.Entity> {
        private static final int N = 16;
        private static final float R = 2.45f, H = 0.125f;

        Turntable(BlockEntityRendererFactory.Context ctx) {
        }

        @Override
        public void render(TurntableBlock.Entity be, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light, int overlay) {
            if (be.getWorld() != null) {
                light = WorldRenderer.getLightmapCoordinates(be.getWorld(), be.getPos().up());
            }
            ms.push();
            ms.translate(0.5, 0, 0.5);
            ring(gfx(ms, vcp, light, overlay, GREY), R + 0.10f, R, 0, 0.07f, Gfx.LED_LAMP);        // a ring of light round the edge
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-MathHelper.lerp(tickDelta, be.prevAngle, be.angle)));
            Gfx g = gfx(ms, vcp, light, overlay, LIGHT);
            ring(g, R, R - 0.22f, 0, H, Gfx.CHROME);
            ring(g, R - 0.22f, 0.02f, 0, H - 0.004f, Gfx.PAINT);
            for (int i = 0; i < 4; i++) {                           // joints between the plates
                double a = Math.PI / 4 * i;
                float c = (float) Math.cos(a), s = (float) Math.sin(a), w = 0.012f, l = R - 0.22f;
                g.hull(new float[][]{{-c * l - s * w, H - 0.004f, -s * l + c * w}, {-c * l + s * w, H - 0.004f, -s * l - c * w}, {-c * l + s * w, H, -s * l - c * w}, {-c * l - s * w, H, -s * l + c * w},
                        {c * l - s * w, H - 0.004f, s * l + c * w}, {c * l + s * w, H - 0.004f, s * l - c * w}, {c * l + s * w, H, s * l - c * w}, {c * l - s * w, H, s * l + c * w}}, Gfx.PAINT_DARK);
            }
            g.finish();
            ms.pop();
        }

        private static void ring(Gfx g, float out, float in, float y0, float y1, int mat) {
            for (int i = 0; i < N; i++) {
                double a = Math.PI * 2 * i / N, b = Math.PI * 2 * (i + 1) / N;
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a), cb = (float) Math.cos(b), sb = (float) Math.sin(b);
                g.hull(new float[][]{{ca * out, y0, sa * out}, {cb * out, y0, sb * out}, {cb * in, y0, sb * in}, {ca * in, y0, sa * in},
                        {ca * out, y1, sa * out}, {cb * out, y1, sb * out}, {cb * in, y1, sb * in}, {ca * in, y1, sa * in}}, mat);
            }
        }
    }

    static final class Gate extends Wide<BoomGateBlock.Entity> {
        Gate(BlockEntityRendererFactory.Context ctx) {
        }

        @Override
        public void render(BoomGateBlock.Entity be, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light, int overlay) {
            if (!(be.getCachedState().getBlock() instanceof BoomGateBlock)) {
                return;
            }
            Direction along = be.getCachedState().get(BoomGateBlock.FACING).rotateYCounterclockwise();
            float up = MathHelper.lerp(tickDelta, be.prevRaised, Math.max(0, be.raised));
            up = up * up * (3 - 2 * up);
            ms.push();
            ms.translate(0.5, 13.2 / 16, 0.5);
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) Math.toDegrees(Math.atan2(-along.getOffsetZ(), along.getOffsetX()))));
            ms.translate(0, 0, 3.0 / 16);
            ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(up * 84f));
            Gfx g = gfx(ms, vcp, light, overlay, RED);
            g.box(-0.42f, -0.10f, -0.05f, -0.10f, 0.10f, 0.05f, Gfx.TRIM);                      // counterweight
            int n = 14;
            float x0 = -0.10f, len = 4.35f / n;
            for (int i = 0; i < n; i++) {
                float t = 0.075f - 0.02f * i / n;
                g.box(x0 + i * len, -t, -0.03f, x0 + (i + 1) * len, t, 0.03f, i % 2 == 0 ? Gfx.PAINT : Gfx.WHITE);
            }
            g.box(4.10f, -0.04f, 0.03f, 4.18f, 0.04f, 0.05f, Gfx.AMBER_LIT);
            g.finish();
            ms.pop();
        }
    }

    static final class Charger extends Wide<EvChargerBlock.Entity> {
        Charger(BlockEntityRendererFactory.Context ctx) {
        }

        @Override
        public void render(EvChargerBlock.Entity be, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light, int overlay) {
            if (!(be.getCachedState().getBlock() instanceof EvChargerBlock)) {
                return;
            }
            Direction facing = be.getCachedState().get(EvChargerBlock.FACING), side = facing.rotateYClockwise();
            Vec3d base = Vec3d.of(be.getPos()), out = new Vec3d(side.getOffsetX(), 0, side.getOffsetZ());
            Vec3d outlet = base.add(0.5, 1.34, 0.5).add(out.multiply(0.36));
            Vec3d end, dir;
            MinecraftClient mc = MinecraftClient.getInstance();
            Gfx g = gfx(ms, vcp, light, overlay, 9);
            if (be.getCarId() >= 0 && mc.world != null && mc.world.getEntityById(be.getCarId()) instanceof CarEntity car) {
                float yaw = MathHelper.lerp(tickDelta, car.prevYaw, car.getYaw());
                double r = Math.toRadians(yaw);
                dir = new Vec3d(-Math.cos(r), 0, -Math.sin(r));
                Vec3d socket = FuelRenderers.filler(car, yaw, tickDelta);
                end = socket.add(dir.multiply(0.22));
                ms.push();                                          // the plug
                ms.translate(socket.x - base.x, socket.y - base.y, socket.z - base.z);
                ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
                g.box(-0.26f, -0.055f, -0.05f, -0.01f, 0.055f, 0.05f, Gfx.TRIM);
                g.box(-0.20f, 0.055f, -0.02f, -0.08f, 0.075f, 0.02f, Gfx.PAINT);
                ms.pop();
            } else {                                                // looped on its hook
                end = base.add(0.5, 1.10, 0.5).add(out.multiply(0.40)).add(new Vec3d(facing.getOffsetX(), 0, facing.getOffsetZ()).multiply(-0.16));
                dir = new Vec3d(0, -1, 0);
            }
            FuelRenderers.hose(g, base, outlet, out, end, dir, base.y + (be.getCarId() >= 0 ? 0.04 : 0.45));
            g.finish();
        }
    }
}
