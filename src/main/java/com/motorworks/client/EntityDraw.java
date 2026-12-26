package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;

/** An entity renderer that draws straight from the entity, through a {@link Batch}. */
@Environment(EnvType.CLIENT)
abstract class EntityDraw<T extends Entity> extends EntityRenderer<T, EntityDraw.State<T>> {
    static final class State<T extends Entity> extends EntityRenderState {
        T entity;
        float yaw, delta;
    }

    EntityDraw(EntityRendererFactory.Context context) {
        super(context);
    }

    abstract void render(T entity, float yaw, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light);

    @Override
    public State<T> createRenderState() {
        return new State<>();
    }

    @Override
    public void updateRenderState(T entity, State<T> state, float delta) {
        super.updateRenderState(entity, state, delta);
        state.entity = entity;
        state.delta = delta;
        state.yaw = entity.getLerpedYaw(delta);
    }

    @Override
    public void render(State<T> s, MatrixStack ms, OrderedRenderCommandQueue queue, CameraRenderState camera) {
        Batch batch = new Batch(queue);
        render(s.entity, s.yaw, s.delta, ms, batch, s.light);
        batch.send();
        super.render(s, ms, queue, camera);
    }
}
