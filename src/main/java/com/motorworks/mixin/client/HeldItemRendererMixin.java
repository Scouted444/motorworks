package com.motorworks.mixin.client;

import com.motorworks.client.FirstPersonArms;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In a car seat your real arms are drawn in the cabin, so vanilla's floating first-person hand is hidden. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @Inject(method = "renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/network/ClientPlayerEntity;I)V",
            at = @At("HEAD"), cancellable = true)
    private void motorworks$hideHandsInCar(float tickDelta, MatrixStack matrices, OrderedRenderCommandQueue queue,
                                           ClientPlayerEntity player, int light, CallbackInfo ci) {
        if (FirstPersonArms.active() || com.motorworks.client.FirstPersonFuel.active()) {
            ci.cancel();
        }
    }
}
