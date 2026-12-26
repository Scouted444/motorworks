package com.motorworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** A block entity renderer that draws straight from the block entity, through a {@link Batch}. */
@Environment(EnvType.CLIENT)
abstract class BlockDraw<T extends BlockEntity> implements BlockEntityRenderer<T, BlockDraw.State<T>> {
    static final class State<T extends BlockEntity> extends BlockEntityRenderState {
        T be;
        float delta;
    }

    static <T extends BlockEntity> void register(net.minecraft.world.level.block.entity.BlockEntityType<T> type, java.util.function.Function<BlockEntityRendererProvider.Context, ? extends BlockDraw<T>> made) {
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), (BlockEntityRendererProvider<T, State<T>>) made::apply);
    }

    abstract void render(T be, float tickDelta, PoseStack ms, Layers vcp, int light, int overlay);

    @Override
    public State<T> createRenderState() {
        return new State<>();
    }

    @Override
    public void extractRenderState(T be, State<T> state, float delta, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay cracks) {
        BlockEntityRenderer.super.extractRenderState(be, state, delta, camera, cracks);
        state.be = be;
        state.delta = delta;
    }

    @Override
    public void submit(State<T> s, PoseStack ms, SubmitNodeCollector queue, CameraRenderState camera) {
        Batch batch = new Batch(queue);
        render(s.be, s.delta, ms, batch, s.lightCoords, OverlayTexture.NO_OVERLAY);
        batch.send();
    }
}
