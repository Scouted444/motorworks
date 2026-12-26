package com.motorworks.mixin.client;

import com.motorworks.client.RiderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
public abstract class EntityRenderStateMixin implements RiderState {
    @Unique
    private Entity motorworks$entity;
    @Unique
    private float motorworks$delta;

    @Override
    public Entity motorworks$entity() {
        return motorworks$entity;
    }

    @Override
    public float motorworks$delta() {
        return motorworks$delta;
    }

    @Override
    public void motorworks$set(Entity entity, float delta) {
        motorworks$entity = entity;
        motorworks$delta = delta;
    }
}
