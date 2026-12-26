package com.motorworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

/** Where a model's corners go, one stream for each kind of surface. */
public interface Layers {
    VertexConsumer getBuffer(RenderType layer);

    /** Letters lying on a surface. */
    void text(String text, float x, float y, int color, PoseStack at, int light);
}
