package com.motorworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.motorworks.CarEntity;
import com.motorworks.fuel.Fuel;
import com.motorworks.fuel.FuelTankBlockEntity;
import com.motorworks.fuel.GasPumpBlock;
import com.motorworks.fuel.GasPumpBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Block entity renderers for the Fuel Tank (2x2x2) and the Gas Pump. */
final class FuelRenderers {
    private FuelRenderers() {
    }

    /** Fuel tank model, centred on x = z = 0, standing on y = 0, 2 blocks across and tall. {@code level} is 0..1. */
    private static void tank(PoseStack ms, Layers vcp, int light, int overlay, float level) {
        BlockSkin g = new BlockSkin(ms, vcp, light, overlay);
        TextureAtlasSprite white = BlockSkin.sprite("white_metal"), steel = BlockSkin.sprite("steel"), dark = BlockSkin.sprite("steel_dark"), black = BlockSkin.sprite("black_metal"), red = BlockSkin.sprite("chest_red");
        final float a = 0.9375f, c = 0.3125f, px = 0.0625f;
        for (int s = -1; s <= 1; s += 2) {                                      // skids
            float z = s < 0 ? -0.6875f : 0.4375f;
            g.box(-a, 0f, z, a, 2 * px, z + 0.25f, dark);
        }
        // body: an octagonal drum with two bands round it and a stepped top
        float[][] body = BlockSkin.octagon(a - px / 2, c), band = BlockSkin.octagon(a, c), cap = BlockSkin.octagon(a - 0.125f, c - px);
        g.walls(white, body, 2 * px, 1.8125f);
        g.floor(white, body, 1.8125f);
        g.floor(dark, body, 2 * px, true);
        for (float y = 0.375f; y < 1.5f; y += 1.0f) {
            g.walls(red, band, y, y + 2 * px);
            g.floor(red, band, y + 2 * px);
            g.floor(red, band, y, true);
        }
        g.walls(steel, cap, 1.8125f, 1.875f);
        g.floor(BlockSkin.sprite("diamond_plate"), cap, 1.875f);
        g.box(-0.1875f, 1.875f, -0.1875f, 0.1875f, 1.9375f, 0.1875f, dark);     // the fill hatch
        g.box(-0.125f, 1.9375f, -0.125f, 0.125f, 2.0f, 0.125f, steel);
        // sight gauge on the front (+z), showing the level
        float z = a - px / 2, y0 = 0.625f, y1 = 1.25f, at = y0 + (y1 - y0) * Math.max(0f, Math.min(1f, level));
        g.box(-0.125f, y0 - px, z, 0.125f, y1 + px, z + px, dark);
        g.box(-px, y0, z + px, px, y1, z + px + 0.004f, black);
        if (at > y0 + 0.005f) {
            new BlockSkin(ms, vcp, net.minecraft.util.LightCoordsUtil.FULL_BRIGHT, overlay).box(-px, y0, z + px, px, at, z + px + 0.010f, BlockSkin.sprite("reflector"));
        }
        g.box(-0.25f, 1.5625f, z, 0.25f, 1.75f, z + px / 2, BlockSkin.sprite("hazard"));
        g.box(0.3125f, 0.1875f, z, 0.5f, 0.3125f, z + 2 * px, dark);            // outlet valve
        g.box(0.375f, 0.3125f, z + px / 2, 0.4375f, 0.375f, z + 1.5f * px, red);
        for (int s = -1; s <= 1; s += 2) {                                      // ladder up the right side (+x)
            float lz = s < 0 ? -0.25f : 0.1875f;
            g.box(z, 2 * px, lz, z + 1.5f * px, 1.875f, lz + px, steel);
        }
        for (float y = 0.25f; y < 1.8f; y += 0.25f) {
            g.box(z + 0.02f, y, -0.1875f, z + 1.3f * px, y + px, 0.1875f, dark);
        }
    }

    static final class Tank extends BlockDraw<FuelTankBlockEntity> {
        Tank(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        void render(FuelTankBlockEntity be, float tickDelta, PoseStack ms, Layers vcp, int light, int overlay) {
            ms.pushPose();
            ms.translate(1.0, 0.0, 1.0);
            tank(ms, vcp, light, overlay, (float) (be.getFuel() / FuelTankBlockEntity.CAPACITY));
            ms.popPose();
        }

        @Override
        public boolean shouldRenderOffScreen() {
            return true;
        }

        @Override
        public int getViewDistance() {
            return 96;
        }
    }

    static final class Pump extends BlockDraw<GasPumpBlockEntity> {
        private final Font text;

        Pump(BlockEntityRendererProvider.Context ctx) {
            this.text = ctx.font();
        }

        /** World direction of the pump's local +x (its right-hand side, where the nozzle hangs) and +z (front). */
        private static Vec3 local(Direction facing, double x, double y, double z) {
            Vec3i f = facing.getUnitVec3i(), cw = facing.getClockWise().getUnitVec3i();
            return new Vec3(f.getX() * z - cw.getX() * x, y, f.getZ() * z - cw.getZ() * x);
        }

        @Override
        void render(GasPumpBlockEntity be, float tickDelta, PoseStack ms, Layers vcp, int light, int overlay) {
            Minecraft mc = Minecraft.getInstance();
            Direction facing = be.getBlockState().getValue(GasPumpBlock.FACING);
            BlockPos bp = be.getBlockPos();
            int full = net.minecraft.util.LightCoordsUtil.FULL_BRIGHT;

            // ---- front: fuel window, screen, brand
            ms.pushPose();
            ms.translate(0.5, 0.0, 0.5);
            ms.rotate(Axis.YP.rotationDegrees(-facing.toYRot()));
            float level = (float) be.level();
            boolean windowed = be.getBlockState().getBlock() instanceof GasPumpBlock gp && gp.windowed;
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
            ms.pushPose();
            ms.translate(0.0, 1.672, 0.3195);
            ms.scale(1f / 190f, -1f / 190f, 1f / 190f);
            vcp.text(small, -text.width(small) / 2f, 0, 0xFF7CDC5A, ms, full);
            float fit = Math.min(1.5f, 82f / Math.max(1, text.width(big)));   // stay inside the screen
            ms.scale(fit, fit, fit);
            vcp.text(big, -text.width(big) / 2f, 11f / fit, bigColor, ms, full);
            ms.popPose();
            ms.pushPose();
            ms.translate(0.0, 1.872, 0.3135);
            ms.scale(1f / 140f, -1f / 140f, 1f / 140f);
            String brand = "MOTORWORKS";
            vcp.text(brand, -text.width(brand) / 2f, 0, 0xFFFFFFFF, ms, light);
            ms.popPose();
            ms.popPose();

            // ---- the hose, from the pump's side to wherever the nozzle is
            Vec3 base = Vec3.atLowerCornerOf(bp);
            Vec3 outlet = base.add(0.5, 0, 0.5).add(local(facing, 0.578, 1.594, -0.141));
            Vec3 out = local(facing, 1, 0, 0);
            Vec3 end;
            Vec3 endDir = null;
            if (be.getCarId() >= 0 && mc.level != null && mc.level.getEntity(be.getCarId()) instanceof CarEntity car) {
                float yaw = Mth.lerp(tickDelta, car.yRotO, car.getYRot());
                Vec3 filler = filler(car, yaw, tickDelta);
                double r = Math.toRadians(yaw);
                Vec3 left = new Vec3(Math.cos(r), 0, Math.sin(r));
                endDir = left.scale(-1);
                // the nozzle model's spout tip is 0.34 in front of and 0.12 below its centre (at this scale):
                // put the centre so the tip goes just inside the open filler
                Vec3 at = filler.subtract(left.scale(0.31)).add(0, 0.118, 0);
                end = at.subtract(left.scale(0.35)).add(0, -0.044, 0);
                ms.pushPose();
                ms.translate(at.x - base.x, at.y - base.y, at.z - base.z);
                ms.rotate(Axis.YP.rotationDegrees(-yaw));
                ms.rotate(Axis.YP.rotationDegrees(-90));
                ms.scale(0.7f, 0.7f, 0.7f);
                drawNozzle(mc, ms, vcp, light, overlay);
                ms.popPose();
            } else if (be.getHolder() != null && mc.level != null && mc.level.getPlayerByUUID(be.getHolder()) != null) {
                end = hand(mc, mc.level.getPlayerByUUID(be.getHolder()), tickDelta);
            } else if (be.getHolder() == null) {
                // hanging on the side mount, spout up in the hook
                ms.pushPose();
                ms.translate(0.5, 0.0, 0.5);
                ms.rotate(Axis.YP.rotationDegrees(-facing.toYRot()));
                ms.translate(0.77, 1.0, 0.0375);
                ms.rotate(Axis.YP.rotationDegrees(90));
                ms.rotate(Axis.XP.rotationDegrees(90));
                ms.scale(0.8f, 0.8f, 0.8f);
                drawNozzle(mc, ms, vcp, light, overlay);
                ms.popPose();
                end = base.add(0.5, 0, 0.5).add(local(facing, 0.72, 0.6, 0.0375));
                endDir = new Vec3(0, -1, 0);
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

        /** The nozzle's own item model, centred on the current matrix. */
        private static void drawNozzle(Minecraft mc, PoseStack ms, Layers vcp, int light, int overlay) {
            ((Batch) vcp).item(new net.minecraft.world.item.ItemStack(com.motorworks.Motorworks.FUEL_NOZZLE), ms, light);
        }

        @Override
        public boolean shouldRenderOffScreen() {
            return true;
        }

        @Override
        public int getViewDistance() {
            return 96;
        }
    }

    /** Where a car's fuel filler is: the rear quarter on its right-hand side. */
    static Vec3 filler(CarEntity car, float yaw, float delta) {
        return car.getPosition(delta).add(0, Mth.lerp(delta, car.prevStepOffset, car.stepOffset), 0).add(car.fuelCapOffset(yaw));
    }

    /** Roughly where a player's main hand is, holding something out in front. */
    static Vec3 hand(Minecraft mc, Player p, float delta) {
        boolean left = p.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT;
        double side = left ? -1 : 1;
        if (p == mc.player && mc.options.getCameraType().isFirstPerson()) {
            Vec3 eye = p.getEyePosition(delta);
            Vec3 fwd = p.getViewVector(delta);
            double yaw = Math.toRadians(Mth.lerp(delta, p.yRotO, p.getYRot()));
            Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
            return eye.add(fwd.scale(0.55)).add(right.scale(0.32 * side)).add(0, -0.32, 0);
        }
        double yaw = Math.toRadians(Mth.lerp(delta, p.yBodyRotO, p.yBodyRot));
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        return p.getPosition(delta).add(0, p.isCrouching() ? 0.55 : 0.72, 0)
                .add(right.scale(0.36 * side)).add(fwd.scale(0.32));
    }

    /**
     * The hose: a square rubber tube that leaves the pump's side, droops under its own weight (lying along the ground
     * when there's slack) and rises to the nozzle. Built from short straight sections, like everything else here.
     */
    static void hose(Gfx g, Vec3 origin, Vec3 a, Vec3 aDir, Vec3 b, Vec3 bDir, double ground) {
        double dist = a.distanceTo(b);
        double slack = Math.clamp(1.0 - dist / GasPumpBlockEntity.HOSE_REACH, 0.0, 1.0);
        double k = 0.55 + 0.75 * slack;
        Vec3 p1 = a.add(aDir.scale(0.3)).add(0, -(a.y - ground) * k, 0);
        Vec3 p2 = b.add(0, -(b.y - ground) * k, 0);
        if (bDir != null) {
            p2 = p2.add(bDir.scale(0.25));
        }
        int n = 28;
        Vec3[] pts = new Vec3[n + 1];
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, u = 1 - t;
            Vec3 p = a.scale(u * u * u).add(p1.scale(3 * u * u * t)).add(p2.scale(3 * u * t * t)).add(b.scale(t * t * t));
            if (i > 0 && i < n) {
                p = new Vec3(p.x, Math.max(p.y, ground + 0.045), p.z);   // it lies on the floor rather than sinking into it
            }
            pts[i] = p.subtract(origin);
        }
        final double r = 0.042;
        float[][] prev = null;
        for (int i = 0; i <= n; i++) {
            Vec3 t = pts[Math.min(n, i + 1)].subtract(pts[Math.max(0, i - 1)]);
            if (t.lengthSqr() < 1e-9) {
                t = new Vec3(0, 1, 0);
            }
            t = t.normalize();
            Vec3 side = t.cross(new Vec3(0, 1, 0));
            if (side.lengthSqr() < 1e-6) {
                side = t.cross(new Vec3(1, 0, 0));
            }
            side = side.normalize().scale(r);
            Vec3 up = side.cross(t).normalize().scale(r);
            Vec3 c = pts[i];
            float[][] ring = {
                    f(c.add(side).add(up)), f(c.subtract(side).add(up)), f(c.subtract(side).subtract(up)), f(c.add(side).subtract(up))};
            if (prev != null) {
                g.hull(new float[][]{prev[0], prev[1], prev[2], prev[3], ring[0], ring[1], ring[2], ring[3]}, Gfx.GLOSS_BLACK);
            }
            prev = ring;
        }
    }

    private static float[] f(Vec3 v) {
        return new float[]{(float) v.x, (float) v.y, (float) v.z};
    }
}
