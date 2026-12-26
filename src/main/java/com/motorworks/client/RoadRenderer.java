package com.motorworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.motorworks.Motorworks;
import com.motorworks.RoadSurveyorItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Map;

/** While you hold the Road Surveyor, the mapped roads are drawn in the world: yellow links, white points. */
@Environment(EnvType.CLIENT)
public final class RoadRenderer {
    private RoadRenderer() {
    }

    static void render(LevelSubmitContext ctx) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ItemStack held = player.getMainHandItem().is(Motorworks.ROAD_SURVEYOR) ? player.getMainHandItem()
                : player.getOffhandItem().is(Motorworks.ROAD_SURVEYOR) ? player.getOffhandItem() : ItemStack.EMPTY;
        if (held.isEmpty()) {
            return;
        }
        int current = RoadSurveyorItem.current(held);
        Vec3 cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
        Batch batch = new Batch(ctx.submitNodeCollector());
        PoseStack ms = ctx.poseStack();
        ms.pushPose();
        ms.translate(-cam.x, -cam.y, -cam.z);
        VertexConsumer lines = batch.getBuffer(RenderTypes.lines());
        Matrix4f pos = ms.last().pose();
        PoseStack.Pose nrm = ms.last();
        double range = 160 * 160;
        for (long[] edge : ClientRoads.EDGES) {
            BlockPos a = ClientRoads.NODES.get((int) edge[0]), b = ClientRoads.NODES.get((int) edge[1]);
            if (a == null || b == null || a.distSqr(player.blockPosition()) > range) {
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
            lines.addVertex(pos, ax, ay, az).setColor(1f, 0.82f, 0.2f, 1f).setNormal(nrm, nx, ny, nz).setLineWidth(Lines.WIDTH);
            lines.addVertex(pos, bx, by, bz).setColor(1f, 0.82f, 0.2f, 1f).setNormal(nrm, nx, ny, nz).setLineWidth(Lines.WIDTH);
        }
        for (Map.Entry<Integer, BlockPos> e : ClientRoads.NODES.entrySet()) {
            BlockPos p = e.getValue();
            if (p.distSqr(player.blockPosition()) > range) {
                continue;
            }
            boolean cur = e.getKey() == current;
            AABB box = new AABB(p.getX() + 0.3, p.getY(), p.getZ() + 0.3, p.getX() + 0.7, p.getY() + 0.4, p.getZ() + 0.7);
            Lines.box(ms, lines, box, cur ? 0.2f : 1f, 1f, cur ? 0.3f : 1f, 1f);
        }
        ms.popPose();
        batch.send();
    }
}
