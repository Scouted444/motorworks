package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.Motorworks;
import com.motorworks.fuel.FuelLineToolItem;
import com.motorworks.fuel.GasPumpBlock;
import com.motorworks.fuel.GasPumpBlockEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;

/**
 * Fuel lines are not blocks: while you hold the Fuel Line Tool, every pump-to-tank connection shows as a glowing line
 * (and the tank or pump you've just clicked is outlined, with a line to your hand). While a pump is filling a car,
 * its hose is drawn from the pump to the car's filler, whatever you're holding.
 */
final class FuelLineRenderer {
    private FuelLineRenderer() {
    }

    static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || ctx.consumers() == null || GasPumpBlockEntity.CLIENT.isEmpty()) {
            return;
        }
        ItemStack tool = player.getMainHandStack().isOf(Motorworks.FUEL_LINE_TOOL) ? player.getMainHandStack()
                : player.getOffHandStack().isOf(Motorworks.FUEL_LINE_TOOL) ? player.getOffHandStack() : ItemStack.EMPTY;
        float delta = ctx.tickDelta();
        Vec3d cam = ctx.camera().getPos();
        MatrixStack ms = ctx.matrixStack();
        ms.push();
        ms.translate(-cam.x, -cam.y, -cam.z);
        VertexConsumer lines = ctx.consumers().getBuffer(RenderLayer.getLines());
        Matrix4f pos = ms.peek().getPositionMatrix();
        Matrix3f nrm = ms.peek().getNormalMatrix();
        float pulse = 0.75f + 0.25f * MathHelper.sin((mc.world.getTime() + delta) * 0.25f);

        for (GasPumpBlockEntity pump : new ArrayList<>(GasPumpBlockEntity.CLIENT)) {
            if (pump.isRemoved() || pump.getWorld() != mc.world) {
                continue;
            }
            BlockPos pp = pump.getPos();
            if (pp.getSquaredDistance(player.getBlockPos()) > 96 * 96) {
                continue;
            }
            Direction facing = pump.getCachedState().get(GasPumpBlock.FACING);
            if (!tool.isEmpty()) {
                Vec3d from = new Vec3d(pp.getX() + 0.5, pp.getY() + 0.6, pp.getZ() + 0.5);
                for (BlockPos t : pump.getTanks()) {
                    Vec3d to = new Vec3d(t.getX() + 1.0, t.getY() + 0.3, t.getZ() + 1.0);
                    sagLine(lines, pos, nrm, from, to, 1f, 0.66f * pulse, 0.15f);
                }
            }
            // the hose, while filling a car
            if (pump.isPumping() && mc.world.getEntityById(pump.getCarId()) instanceof CarEntity car) {
                Vec3d holster = new Vec3d(pp.getX() + 0.5, pp.getY() + 0.62, pp.getZ() + 0.5)
                        .add(Vec3d.of(facing.rotateYClockwise().getVector()).multiply(-0.47));
                hose(lines, pos, nrm, holster, filler(car, delta));
            }
        }

        if (!tool.isEmpty()) {
            Object[] sel = FuelLineToolItem.selection(tool);
            if (sel != null) {
                BlockPos p = (BlockPos) sel[0];
                boolean tank = (Boolean) sel[1];
                Box box = tank ? new Box(p.getX(), p.getY(), p.getZ(), p.getX() + 2, p.getY() + 2, p.getZ() + 2)
                        : new Box(p.getX() + 0.08, p.getY(), p.getZ() + 0.08, p.getX() + 0.92, p.getY() + 1.95, p.getZ() + 0.92);
                WorldRenderer.drawBox(ms, lines, box.expand(0.02), 1f, 0.8f * pulse, 0.2f, 1f);
                Vec3d hand = player.getLerpedPos(delta).add(0, player.getStandingEyeHeight() - 0.45, 0)
                        .add(player.getRotationVec(delta).multiply(0.6));
                sagLine(lines, pos, nrm, box.getCenter(), hand, 1f, 0.9f, 0.4f);
            }
        }
        ms.pop();
    }

    /** Where the fuel filler is: rear quarter on the car's right side, at about wheel-arch height. */
    private static Vec3d filler(CarEntity car, float delta) {
        float yaw = MathHelper.lerp(delta, car.prevYaw, car.getYaw());
        double r = Math.toRadians(yaw);
        double fx = -Math.sin(r), fz = Math.cos(r);           // forward
        double rx = -Math.cos(r), rz = -Math.sin(r);          // right
        double half = car.getWidth() / 2.0;
        Vec3d c = car.getLerpedPos(delta);
        return new Vec3d(c.x + rx * half - fx * car.getCarType().wheelbase * 0.38, c.y + 0.75, c.z + rz * half - fz * car.getCarType().wheelbase * 0.38);
    }

    /** A line that droops a little in the middle, like a slack hose. Fuel lines run along the ground so they sag less. */
    private static void sagLine(VertexConsumer lines, Matrix4f pos, Matrix3f nrm, Vec3d a, Vec3d b, float r, float g, float bl) {
        double len = a.distanceTo(b);
        double sag = Math.min(1.2, len * 0.06);
        int n = Math.max(4, Math.min(24, (int) (len * 1.5)));
        Vec3d prev = a;
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n;
            Vec3d p = a.lerp(b, t).add(0, -sag * 4 * t * (1 - t), 0);
            seg(lines, pos, nrm, prev, p, r, g, bl, 1f);
            prev = p;
        }
    }

    private static void hose(VertexConsumer lines, Matrix4f pos, Matrix3f nrm, Vec3d a, Vec3d b) {
        double len = a.distanceTo(b);
        double sag = Math.min(0.9, len * 0.18);
        int n = 16;
        Vec3d prev = a;
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n;
            Vec3d p = a.lerp(b, t).add(0, -sag * 4 * t * (1 - t), 0);
            // three lines side by side read as a thick black hose
            for (int k = -1; k <= 1; k++) {
                Vec3d o = new Vec3d(0, k * 0.02, 0);
                seg(lines, pos, nrm, prev.add(o), p.add(o), 0.08f, 0.08f, 0.09f, 1f);
            }
            prev = p;
        }
    }

    private static void seg(VertexConsumer lines, Matrix4f pos, Matrix3f nrm, Vec3d a, Vec3d b, float r, float g, float bl, float al) {
        float nx = (float) (b.x - a.x), ny = (float) (b.y - a.y), nz = (float) (b.z - a.z);
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-5f) {
            return;
        }
        nx /= len;
        ny /= len;
        nz /= len;
        lines.vertex(pos, (float) a.x, (float) a.y, (float) a.z).color(r, g, bl, al).normal(nrm, nx, ny, nz).next();
        lines.vertex(pos, (float) b.x, (float) b.y, (float) b.z).color(r, g, bl, al).normal(nrm, nx, ny, nz).next();
    }
}
