package com.motorworks.client;

import net.minecraft.client.render.RenderLayers;
import com.motorworks.Motorworks;
import com.motorworks.RoadSurveyorItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.Map;

/** While you hold the Road Surveyor, the mapped roads are drawn in the world: yellow links, white points. */
@Environment(EnvType.CLIENT)
public final class RoadRenderer {
    private RoadRenderer() {
    }

    static void render(WorldRenderContext ctx) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null || ctx.consumers() == null) {
            return;
        }
        ItemStack held = player.getMainHandStack().isOf(Motorworks.ROAD_SURVEYOR) ? player.getMainHandStack()
                : player.getOffHandStack().isOf(Motorworks.ROAD_SURVEYOR) ? player.getOffHandStack() : ItemStack.EMPTY;
        if (held.isEmpty()) {
            return;
        }
        int current = RoadSurveyorItem.current(held);
        Vec3d cam = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
        MatrixStack ms = ctx.matrices();
        ms.push();
        ms.translate(-cam.x, -cam.y, -cam.z);
        VertexConsumer lines = ctx.consumers().getBuffer(RenderLayers.lines());
        Matrix4f pos = ms.peek().getPositionMatrix();
        MatrixStack.Entry nrm = ms.peek();
        double range = 160 * 160;
        for (long[] edge : ClientRoads.EDGES) {
            BlockPos a = ClientRoads.NODES.get((int) edge[0]), b = ClientRoads.NODES.get((int) edge[1]);
            if (a == null || b == null || a.getSquaredDistance(player.getBlockPos()) > range) {
                continue;
            }
            float ax = a.getX() + 0.5f, ay = a.getY() + 0.1f, az = a.getZ() + 0.5f;
            float bx = b.getX() + 0.5f, by = b.getY() + 0.1f, bz = b.getZ() + 0.5f;
            float nx = bx - ax, ny = by - ay, nz = bz - az;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 1e-4f) {
                continue;
            }
            nx /= len;
            ny /= len;
            nz /= len;
            lines.vertex(pos, ax, ay, az).color(1f, 0.82f, 0.2f, 1f).normal(nrm, nx, ny, nz).lineWidth(Lines.WIDTH);
            lines.vertex(pos, bx, by, bz).color(1f, 0.82f, 0.2f, 1f).normal(nrm, nx, ny, nz).lineWidth(Lines.WIDTH);
        }
        for (Map.Entry<Integer, BlockPos> e : ClientRoads.NODES.entrySet()) {
            BlockPos p = e.getValue();
            if (p.getSquaredDistance(player.getBlockPos()) > range) {
                continue;
            }
            boolean cur = e.getKey() == current;
            Box box = new Box(p.getX() + 0.3, p.getY(), p.getZ() + 0.3, p.getX() + 0.7, p.getY() + 0.4, p.getZ() + 0.7);
            Lines.box(ms, lines, box, cur ? 0.2f : 1f, 1f, cur ? 0.3f : 1f, 1f);
        }
        ms.pop();
    }
}
