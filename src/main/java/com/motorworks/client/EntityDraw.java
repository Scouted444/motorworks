package com.motorworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;

/** An entity renderer that draws straight from the entity, through a {@link Batch}. */
@Environment(EnvType.CLIENT)
abstract class EntityDraw<T extends Entity> extends EntityRenderer<T, EntityDraw.State<T>> {
    static final class State<T extends Entity> extends EntityRenderState {
        T entity;
        float yaw, delta;
    }

    EntityDraw(EntityRendererProvider.Context context) {
        super(context);
    }

    static <T extends Entity> void register(net.minecraft.world.entity.EntityType<T> type, EntityRendererProvider<T> made) {
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type), (EntityRendererProvider<T>) ctx -> made.create(ctx));        // (each needs an object of its own)
    }

    abstract void render(T entity, float yaw, float tickDelta, PoseStack ms, Layers vcp, int light);

    @Override
    public State<T> createRenderState() {
        return new State<>();
    }

    @Override
    public void extractRenderState(T entity, State<T> state, float delta) {
        super.extractRenderState(entity, state, delta);
        state.entity = entity;
        state.delta = delta;
        state.yaw = entity.getYRot(delta);
    }

    @Override
    public void submit(State<T> s, PoseStack ms, SubmitNodeCollector queue, CameraRenderState camera) {
        Batch batch = new Batch(queue);
        render(s.entity, s.yaw, s.delta, ms, batch, s.lightCoords);
        batch.send();
        super.submit(s, ms, queue, camera);
    }
}
