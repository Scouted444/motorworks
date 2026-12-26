package com.motorworks.mixin.client;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Long vehicles can be clicked anywhere along their body, not just inside their square hitbox. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "pick(F)V", at = @At("TAIL"))
    private void motorworks$longVehicles(float tickDelta, CallbackInfo ci) {
        com.motorworks.client.CarTargeting.update(tickDelta);
    }
}
