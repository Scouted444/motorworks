package com.motorworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.motorworks.CarEntity;
import com.motorworks.block.BoomGateBlock;
import com.motorworks.block.CarLiftBlock;
import com.motorworks.block.EvChargerBlock;
import com.motorworks.block.TurntableBlock;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The parts of the garage blocks that move: lift platforms, the turntable, gate arms and charging cables. */
@Environment(EnvType.CLIENT)
final class GarageRenderers {
    private GarageRenderers() {
    }

    private static final int CABLE = 9;

    private static Gfx gfx(PoseStack ms, Layers vcp, int light, int overlay, int color) {
        Gfx g = new Gfx(ms, vcp, CarRenderer.TEXTURE, light, overlay, color, true, false);
        g.setSpec(1, 0, 0xFFFFFF);
        return g;
    }

    /** Drawn far wider than its own block: keep it on screen when the block itself isn't. */
    private abstract static class Wide<T extends net.minecraft.world.level.block.entity.BlockEntity> extends BlockDraw<T> {
        @Override
        public boolean shouldRenderOffScreen() {
            return true;
        }

        @Override
        public int getViewDistance() {
            return 96;
        }
    }

    static final class Lift extends Wide<CarLiftBlock.Entity> {
        Lift(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        void render(CarLiftBlock.Entity be, float tickDelta, PoseStack ms, Layers vcp, int light, int overlay) {
            float h = (float) Mth.lerp(tickDelta, be.prevLift, be.lift);
            if (be.getLevel() != null) {
                light = net.minecraft.util.LightCoordsUtil.getLightCoords(be.getLevel(), be.getBlockPos().above());
            }
            ms.pushPose();
            ms.translate(0.5, 0, 0.5);
            ms.rotate(Axis.YP.rotationDegrees(-be.yaw));
            BlockSkin g = new BlockSkin(ms, vcp, light, overlay);
            TextureAtlasSprite paint = BlockSkin.sprite("yellow"), plate = BlockSkin.sprite("diamond_plate"), steel = BlockSkin.sprite("steel"), dark = BlockSkin.sprite("steel_dark"), hazard = BlockSkin.sprite("hazard");
            float top = Math.max(0.20f, h), under = top - 0.125f;
            for (int s = -1; s <= 1; s += 2) {                      // two runways, one under each side's tyres
                float x0 = s < 0 ? -1.03125f : 0.53125f, x1 = x0 + 0.5f;
                g.box(x0, under, -1.9375f, x1, top, 1.9375f, paint, plate);
                for (int e = -1; e <= 1; e += 2) {                  // little ramps at the ends
                    float z = e * 1.9375f, y = under + 0.02f, len = (float) Math.hypot(0.3125f, top - y);
                    float[] out = {0, (y - top) / len, e * 0.3125f / len};
                    g.sheet(hazard, new float[]{e > 0 ? x0 : x1, top, z}, new float[]{e, 0, 0}, out, 0.5f, len, 0, 0);
                    g.sheet(dark, new float[]{e > 0 ? x0 : x1, under, z + e * 0.3125f}, new float[]{e, 0, 0}, new float[]{0, 0, -e}, 0.5f, 0.3125f, 0, 0);
                    for (int k = 0; k <= 1; k++) {
                        float x = k == 0 ? x0 : x1;
                        float[] hi = {x, top, z}, lo = {x, under, z}, far = {x, under, z + e * 0.3125f}, tip = {x, y, z + e * 0.3125f};
                        float[][] q = {hi, lo, far, tip}, t = {{0, 0}, {0, 2}, {5, 2}, {5, 1.7f}};
                        if ((k == 0) != (e > 0)) {
                            q = new float[][]{hi, tip, far, lo};
                            t = new float[][]{{0, 0}, {5, 1.7f}, {5, 2}, {0, 2}};
                        }
                        g.quad(paint, q, t);
                    }
                }
            }
            if (under > 0.18f) {
                float reach = 1.5f * (float) Math.sqrt(Math.max(0.15, 1 - (under / 1.9f) * (under / 1.9f) * 0.75f));
                g.box(-0.625f, 0.0f, -1.625f, -0.50f, 0.125f, 1.625f, dark);
                g.box(0.50f, 0.0f, -1.625f, 0.625f, 0.125f, 1.625f, dark);
                for (int s = -1; s <= 1; s += 2) {                  // the scissors
                    g.strut(s * 0.60f, 0.10f, -reach, under, reach, 0.0625f, 0.125f, paint);
                    g.strut(s * 0.51f, 0.10f, reach, under, -reach, 0.0625f, 0.125f, steel);
                }
                float mid = (0.10f + under) / 2;
                g.box(-0.6875f, mid - 0.0625f, -0.0625f, 0.6875f, mid + 0.0625f, 0.0625f, dark);     // pivot
                g.strut(0, 0.14f, -0.35f, mid, 0f, 0.125f, 0.125f, steel);                          // hydraulic ram
                g.box(-0.625f, under - 0.0625f, reach - 0.0625f, 0.625f, under, reach + 0.0625f, dark);
                g.box(-0.625f, under - 0.0625f, -reach - 0.0625f, 0.625f, under, -reach + 0.0625f, dark);
            }
            ms.popPose();
        }
    }

    static final class Turntable extends Wide<TurntableBlock.Entity> {
        private static final int N = 16;
        private static final float R = 2.45f, H = 0.125f;

        Turntable(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        void render(TurntableBlock.Entity be, float tickDelta, PoseStack ms, Layers vcp, int light, int overlay) {
            if (be.getLevel() != null) {
                light = net.minecraft.util.LightCoordsUtil.getLightCoords(be.getLevel(), be.getBlockPos().above());
            }
            ms.pushPose();
            ms.translate(0.5, 0, 0.5);
BlockSkin glow = new BlockSkin(ms, vcp, net.minecraft.util.LightCoordsUtil.FULL_BRIGHT, overlay);       // a ring of light round the edge
            glow.walls(BlockSkin.sprite("lamp_on"), BlockSkin.ngon(N, R + 0.0625f), 0, 0.0625f);
            glow.floor(BlockSkin.sprite("lamp_on"), BlockSkin.ngon(N, R + 0.0625f), 0.0625f);
            ms.rotate(Axis.YP.rotationDegrees(-Mth.lerp(tickDelta, be.prevAngle, be.angle)));
            BlockSkin g = new BlockSkin(ms, vcp, light, overlay);
            TextureAtlasSprite steel = BlockSkin.sprite("steel");
            g.walls(steel, BlockSkin.ngon(N, R), 0, H);
            g.floor(steel, BlockSkin.ngon(N, R), H - 0.004f);
            g.floor(BlockSkin.sprite("diamond_plate"), BlockSkin.ngon(N, R - 0.1875f), H);
            ms.popPose();
        }
    }

    static final class Gate extends Wide<BoomGateBlock.Entity> {
        Gate(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        void render(BoomGateBlock.Entity be, float tickDelta, PoseStack ms, Layers vcp, int light, int overlay) {
            if (!(be.getBlockState().getBlock() instanceof BoomGateBlock)) {
                return;
            }
            Direction along = be.getBlockState().getValue(BoomGateBlock.FACING).getCounterClockWise();
            float up = Mth.lerp(tickDelta, be.prevRaised, Math.max(0, be.raised));
            up = up * up * (3 - 2 * up);
            ms.pushPose();
            ms.translate(0.5, 13.2 / 16, 0.5);
            ms.rotate(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(-along.getStepZ(), along.getStepX()))));
            ms.translate(0, 0, 3.0 / 16);
            ms.rotate(Axis.ZP.rotationDegrees(up * 84f));
            BlockSkin g = new BlockSkin(ms, vcp, light, overlay);
            g.box(-0.4375f, -0.125f, -0.0625f, -0.125f, 0.125f, 0.0625f, BlockSkin.sprite("black_metal"));          // counterweight
            g.box(-0.125f, -0.0625f, -0.03125f, 4.25f, 0.0625f, 0.03125f, BlockSkin.sprite("gate_stripes"));
            new BlockSkin(ms, vcp, net.minecraft.util.LightCoordsUtil.FULL_BRIGHT, overlay).box(4.0625f, -0.0625f, 0.03125f, 4.1875f, 0.0625f, 0.0625f, BlockSkin.sprite("reflector"));
            ms.popPose();
        }
    }

    static final class Charger extends Wide<EvChargerBlock.Entity> {
        Charger(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        void render(EvChargerBlock.Entity be, float tickDelta, PoseStack ms, Layers vcp, int light, int overlay) {
            if (!(be.getBlockState().getBlock() instanceof EvChargerBlock)) {
                return;
            }
            Direction facing = be.getBlockState().getValue(EvChargerBlock.FACING), side = facing.getClockWise();
            Vec3 base = Vec3.atLowerCornerOf(be.getBlockPos()), out = new Vec3(side.getStepX(), 0, side.getStepZ());
            Vec3 outlet = base.add(0.5, 1.34, 0.5).add(out.scale(0.36));
            Vec3 end, dir;
            Minecraft mc = Minecraft.getInstance();
            Gfx g = gfx(ms, vcp, light, overlay, CABLE);
            if (be.getCarId() >= 0 && mc.level != null && mc.level.getEntity(be.getCarId()) instanceof CarEntity car) {
                float yaw = Mth.lerp(tickDelta, car.yRotO, car.getYRot());
                double r = Math.toRadians(yaw);
                dir = new Vec3(-Math.cos(r), 0, -Math.sin(r));
                Vec3 socket = FuelRenderers.filler(car, yaw, tickDelta);
                end = socket.add(dir.scale(0.22));
                ms.pushPose();                                          // the plug
                ms.translate(socket.x - base.x, socket.y - base.y, socket.z - base.z);
                ms.rotate(Axis.YP.rotationDegrees(-yaw));
                g.box(-0.26f, -0.055f, -0.05f, -0.01f, 0.055f, 0.05f, Gfx.TRIM);
                g.box(-0.20f, 0.055f, -0.02f, -0.08f, 0.075f, 0.02f, Gfx.PAINT);
                ms.popPose();
            } else {                                                // looped on its hook
                end = base.add(0.5, 1.10, 0.5).add(out.scale(0.40)).add(new Vec3(facing.getStepX(), 0, facing.getStepZ()).scale(-0.16));
                dir = new Vec3(0, -1, 0);
            }
            FuelRenderers.hose(g, base, outlet, out, end, dir, base.y + (be.getCarId() >= 0 ? 0.04 : 0.45));
            g.finish();
        }
    }
}
