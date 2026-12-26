package com.motorworks.mixin.client;

import com.motorworks.client.RearCamera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Before each frame, the backup camera draws its own view of the world (only while reversing a modern car). */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void motorworks$rearCamera(net.minecraft.client.render.RenderTickCounter clock, boolean tick, CallbackInfo ci) {
        RearCamera.beforeFrame(clock.getTickProgress(true));
    }

    /** Long vehicles can be clicked anywhere along their body, not just inside their square hitbox. */
    @Inject(method = "updateCrosshairTarget", at = @At("TAIL"))
    private void motorworks$longVehicles(float tickDelta, CallbackInfo ci) {
        com.motorworks.client.CarTargeting.update(tickDelta);
    }
}
