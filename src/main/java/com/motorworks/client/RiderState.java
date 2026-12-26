package com.motorworks.client;

import net.minecraft.world.entity.Entity;

/** Lets a render state remember whose it is, so riders can be posed to fit what they sit in. */
public interface RiderState {
    Entity motorworks$entity();

    float motorworks$delta();

    void motorworks$set(Entity entity, float delta);
}
