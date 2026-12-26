package com.motorworks.client;

import net.minecraft.client.render.RenderLayers;
import com.motorworks.CarEntity;
import com.motorworks.Motorworks;
import com.motorworks.fuel.FuelLineToolItem;
import com.motorworks.fuel.GasPumpBlock;
import com.motorworks.fuel.GasPumpBlockEntity;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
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
        float delta = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(true);
        Vec3d cam = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
        MatrixStack ms = ctx.matrices();
        ms.push();
        ms.translate(-cam.x, -cam.y, -cam.z);
        VertexConsumer lines = ctx.consumers().getBuffer(RenderLayers.lines());
        Matrix4f pos = ms.peek().getPositionMatrix();
        MatrixStack.Entry nrm = ms.peek();
        float pulse = 0.75f + 0.25f * MathHelper.sin((mc.world.getTime() + delta) * 0.25f);

        for (GasPumpBlockEntity pump : new ArrayList<>(GasPumpBlockEntity.CLIENT)) {
            if (pump.isRemoved() || pump.getWorld() != mc.world) {
                continue;
            }
            BlockPos pp = pump.getPos();
            if (pp.getSquaredDistance(player.getBlockPos()) > 96 * 96) {
                continue;
            }
            if (!tool.isEmpty()) {
                Vec3d from = new Vec3d(pp.getX() + 0.5, pp.getY() + 0.6, pp.getZ() + 0.5);
                for (BlockPos t : pump.getTanks()) {
                    Vec3d to = new Vec3d(t.getX() + 1.0, t.getY() + 0.3, t.getZ() + 1.0);
                    sagLine(lines, pos, nrm, from, to, 1f, 0.66f * pulse, 0.15f);
                }
            }
        }

        if (!tool.isEmpty()) {
            Object[] sel = FuelLineToolItem.selection(tool);
            if (sel != null) {
                BlockPos p = (BlockPos) sel[0];
                boolean tank = (Boolean) sel[1];
                Box box = tank ? new Box(p.getX(), p.getY(), p.getZ(), p.getX() + 2, p.getY() + 2, p.getZ() + 2)
                        : new Box(p.getX() + 0.08, p.getY(), p.getZ() + 0.08, p.getX() + 0.92, p.getY() + 1.95, p.getZ() + 0.92);
                Lines.box(ms, lines, box.expand(0.02), 1f, 0.8f * pulse, 0.2f, 1f);
                Vec3d hand = player.getLerpedPos(delta).add(0, player.getStandingEyeHeight() - 0.45, 0)
                        .add(player.getRotationVec(delta).multiply(0.6));
                sagLine(lines, pos, nrm, box.getCenter(), hand, 1f, 0.9f, 0.4f);
            }
        }
        ms.pop();
    }

    /** A line that droops a little in the middle, like a slack hose. Fuel lines run along the ground so they sag less. */
    private static void sagLine(VertexConsumer lines, Matrix4f pos, MatrixStack.Entry nrm, Vec3d a, Vec3d b, float r, float g, float bl) {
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

    private static void hose(VertexConsumer lines, Matrix4f pos, MatrixStack.Entry nrm, Vec3d a, Vec3d b) {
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

    private static void seg(VertexConsumer lines, Matrix4f pos, MatrixStack.Entry nrm, Vec3d a, Vec3d b, float r, float g, float bl, float al) {
        float nx = (float) (b.x - a.x), ny = (float) (b.y - a.y), nz = (float) (b.z - a.z);
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-5f) {
            return;
        }
        nx /= len;
        ny /= len;
        nz /= len;
        lines.vertex(pos, (float) a.x, (float) a.y, (float) a.z).color(r, g, bl, al).normal(nrm, nx, ny, nz).lineWidth(Lines.WIDTH);
        lines.vertex(pos, (float) b.x, (float) b.y, (float) b.z).color(r, g, bl, al).normal(nrm, nx, ny, nz).lineWidth(Lines.WIDTH);
    }
}
