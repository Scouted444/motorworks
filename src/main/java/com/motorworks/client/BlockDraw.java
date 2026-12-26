package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

/** A block entity renderer that draws straight from the block entity, through a {@link Batch}. */
@Environment(EnvType.CLIENT)
abstract class BlockDraw<T extends BlockEntity> implements BlockEntityRenderer<T, BlockDraw.State<T>> {
    static final class State<T extends BlockEntity> extends BlockEntityRenderState {
        T be;
        float delta;
    }

    abstract void render(T be, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light, int overlay);

    @Override
    public State<T> createRenderState() {
        return new State<>();
    }

    @Override
    public void updateRenderState(T be, State<T> state, float delta, Vec3d camera, ModelCommandRenderer.CrumblingOverlayCommand cracks) {
        BlockEntityRenderer.super.updateRenderState(be, state, delta, camera, cracks);
        state.be = be;
        state.delta = delta;
    }

    @Override
    public void render(State<T> s, MatrixStack ms, OrderedRenderCommandQueue queue, CameraRenderState camera) {
        Batch batch = new Batch(queue);
        render(s.be, s.delta, ms, batch, s.lightmapCoordinates, OverlayTexture.DEFAULT_UV);
        batch.send();
    }
}
