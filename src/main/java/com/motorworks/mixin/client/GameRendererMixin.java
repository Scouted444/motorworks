package com.motorworks.mixin.client;

import com.motorworks.client.RearCamera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Before each frame, the backup camera draws its own view of the world (only while reversing a modern car). */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "update", at = @At("HEAD"))
    private void motorworks$rearCamera(DeltaTracker clock, CallbackInfo ci) {
        RearCamera.beforeFrame(clock.getGameTimeDeltaPartialTick(true));
    }
}
