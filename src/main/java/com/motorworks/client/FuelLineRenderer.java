package com.motorworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.motorworks.CarEntity;
import com.motorworks.Motorworks;
import com.motorworks.fuel.FuelLineToolItem;
import com.motorworks.fuel.GasPumpBlock;
import com.motorworks.fuel.GasPumpBlockEntity;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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

    static void render(LevelSubmitContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || GasPumpBlockEntity.CLIENT.isEmpty()) {
            return;
        }
        ItemStack tool = player.getMainHandItem().is(Motorworks.FUEL_LINE_TOOL) ? player.getMainHandItem()
                : player.getOffhandItem().is(Motorworks.FUEL_LINE_TOOL) ? player.getOffhandItem() : ItemStack.EMPTY;
        float delta = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
        Batch batch = new Batch(ctx.submitNodeCollector());
        PoseStack ms = ctx.poseStack();
        ms.pushPose();
        ms.translate(-cam.x, -cam.y, -cam.z);
        VertexConsumer lines = batch.getBuffer(RenderTypes.lines());
        Matrix4f pos = ms.last().pose();
        PoseStack.Pose nrm = ms.last();
        float pulse = 0.75f + 0.25f * Mth.sin((mc.level.getGameTime() + delta) * 0.25f);

        for (GasPumpBlockEntity pump : new ArrayList<>(GasPumpBlockEntity.CLIENT)) {
            if (pump.isRemoved() || pump.getLevel() != mc.level) {
                continue;
            }
            BlockPos pp = pump.getBlockPos();
            if (pp.distSqr(player.blockPosition()) > 96 * 96) {
                continue;
            }
            if (!tool.isEmpty()) {
                Vec3 from = new Vec3(pp.getX() + 0.5, pp.getY() + 0.6, pp.getZ() + 0.5);
                for (BlockPos t : pump.getTanks()) {
                    Vec3 to = new Vec3(t.getX() + 1.0, t.getY() + 0.3, t.getZ() + 1.0);
                    sagLine(lines, pos, nrm, from, to, 1f, 0.66f * pulse, 0.15f);
                }
            }
        }

        if (!tool.isEmpty()) {
            Object[] sel = FuelLineToolItem.selection(tool);
            if (sel != null) {
                BlockPos p = (BlockPos) sel[0];
                boolean tank = (Boolean) sel[1];
                AABB box = tank ? new AABB(p.getX(), p.getY(), p.getZ(), p.getX() + 2, p.getY() + 2, p.getZ() + 2)
                        : new AABB(p.getX() + 0.08, p.getY(), p.getZ() + 0.08, p.getX() + 0.92, p.getY() + 1.95, p.getZ() + 0.92);
                Lines.box(ms, lines, box.inflate(0.02), 1f, 0.8f * pulse, 0.2f, 1f);
                Vec3 hand = player.getPosition(delta).add(0, player.getEyeHeight() - 0.45, 0)
                        .add(player.getViewVector(delta).scale(0.6));
                sagLine(lines, pos, nrm, box.getCenter(), hand, 1f, 0.9f, 0.4f);
            }
        }
        ms.popPose();
        batch.send();
    }

    /** A line that droops a little in the middle, like a slack hose. Fuel lines run along the ground so they sag less. */
    private static void sagLine(VertexConsumer lines, Matrix4f pos, PoseStack.Pose nrm, Vec3 a, Vec3 b, float r, float g, float bl) {
        double len = a.distanceTo(b);
        double sag = Math.min(1.2, len * 0.06);
        int n = Math.max(4, Math.min(24, (int) (len * 1.5)));
        Vec3 prev = a;
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n;
            Vec3 p = a.lerp(b, t).add(0, -sag * 4 * t * (1 - t), 0);
            seg(lines, pos, nrm, prev, p, r, g, bl, 1f);
            prev = p;
        }
    }

    private static void hose(VertexConsumer lines, Matrix4f pos, PoseStack.Pose nrm, Vec3 a, Vec3 b) {
        double len = a.distanceTo(b);
        double sag = Math.min(0.9, len * 0.18);
        int n = 16;
        Vec3 prev = a;
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n;
            Vec3 p = a.lerp(b, t).add(0, -sag * 4 * t * (1 - t), 0);
            // three lines side by side read as a thick black hose
            for (int k = -1; k <= 1; k++) {
                Vec3 o = new Vec3(0, k * 0.02, 0);
                seg(lines, pos, nrm, prev.add(o), p.add(o), 0.08f, 0.08f, 0.09f, 1f);
            }
            prev = p;
        }
    }

    private static void seg(VertexConsumer lines, Matrix4f pos, PoseStack.Pose nrm, Vec3 a, Vec3 b, float r, float g, float bl, float al) {
        float nx = (float) (b.x - a.x), ny = (float) (b.y - a.y), nz = (float) (b.z - a.z);
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-5f) {
            return;
        }
        nx /= len;
        ny /= len;
        nz /= len;
        lines.addVertex(pos, (float) a.x, (float) a.y, (float) a.z).setColor(r, g, bl, al).setNormal(nrm, nx, ny, nz).setLineWidth(Lines.WIDTH);
        lines.addVertex(pos, (float) b.x, (float) b.y, (float) b.z).setColor(r, g, bl, al).setNormal(nrm, nx, ny, nz).setLineWidth(Lines.WIDTH);
    }
}
