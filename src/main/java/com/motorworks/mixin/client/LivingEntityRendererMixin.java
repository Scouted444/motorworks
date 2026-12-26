package com.motorworks.mixin.client;

import com.motorworks.client.RiderTilt;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.motorworks.client.RiderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Riders lean with the car on slopes (see RiderTilt). */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("HEAD"))
    private void motorworks$tiltWithCar(LivingEntityRenderState state, PoseStack matrices, float bodyYaw, float scale, CallbackInfo ci) {
        if (((RiderState) state).motorworks$entity() instanceof LivingEntity entity) {
            RiderTilt.apply(entity, matrices, ((RiderState) state).motorworks$delta());
        }
    }
}
