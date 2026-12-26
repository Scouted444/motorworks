package com.motorworks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.motorworks.client.FirstPersonArms;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In a car seat your real arms are drawn in the cabin, so vanilla's floating first-person hand is hidden. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class HeldItemRendererMixin {
    @Inject(method = "submitHandsWithItems",
            at = @At("HEAD"), cancellable = true)
    private void motorworks$hideHandsInCar(float tickDelta, PoseStack matrices, SubmitNodeCollector queue,
                                           PlayerRenderState player, FirstPersonHandsAndItemsRenderState hands, CallbackInfo ci) {
        if (FirstPersonArms.active() || com.motorworks.client.FirstPersonFuel.active()) {
            ci.cancel();
        }
    }
}
