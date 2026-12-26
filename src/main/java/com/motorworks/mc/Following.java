package com.motorworks.mc;

import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.phys.Vec3;

/** How a vehicle on your screen catches up with where the server says it is. The easing itself is in the vehicle's own tick. */
public abstract class Following implements InterpolationHandler {
    @Override
    public void interpolate() {
    }

    @Override
    public void applyPredictedMovement(Vec3 moved) {
    }

    @Override
    public boolean hasActiveInterpolation() {
        return false;
    }

    @Override
    public void cancel() {
    }
}
