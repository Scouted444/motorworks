package com.motorworks.mixin;

import net.minecraft.entity.vehicle.AbstractBoatEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Boats stop dead when the driver gets out, instead of drifting or spinning away. */
@Mixin(AbstractBoatEntity.class)
public abstract class BoatEntityMixin {
    @Shadow
    private float yawVelocity;

    @Unique
    private boolean motorworks$hadDriver;

    @Inject(method = "tick", at = @At("HEAD"))
    private void motorworks$parkOnExit(CallbackInfo ci) {
        AbstractBoatEntity self = (AbstractBoatEntity) (Object) this;
        boolean driver = self.getControllingPassenger() != null;
        if (motorworks$hadDriver && !driver) {
            self.setVelocity(0.0, Math.min(0.0, self.getVelocity().y), 0.0);
            yawVelocity = 0.0f;
        }
        motorworks$hadDriver = driver;
    }
}
