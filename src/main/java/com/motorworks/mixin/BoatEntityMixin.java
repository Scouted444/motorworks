package com.motorworks.mixin;

import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Boats stop dead when the driver gets out, instead of drifting or spinning away. */
@Mixin(AbstractBoat.class)
public abstract class BoatEntityMixin {
    @Shadow
    private float deltaRotation;

    @Unique
    private boolean motorworks$hadDriver;

    @Inject(method = "tick", at = @At("HEAD"))
    private void motorworks$parkOnExit(CallbackInfo ci) {
        AbstractBoat self = (AbstractBoat) (Object) this;
        boolean driver = self.getControllingPassenger() != null;
        if (motorworks$hadDriver && !driver) {
            self.setDeltaMovement(0.0, Math.min(0.0, self.getDeltaMovement().y), 0.0);
            deltaRotation = 0.0f;
        }
        motorworks$hadDriver = driver;
    }
}
