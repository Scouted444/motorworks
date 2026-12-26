package com.motorworks.mixin.client;

import com.motorworks.client.RiderTilt;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Riders lean with the car on slopes (see RiderTilt). */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "setupTransforms(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/util/math/MatrixStack;FFFF)V", at = @At("HEAD"))
    private void motorworks$tiltWithCar(LivingEntity entity, MatrixStack matrices, float animationProgress, float bodyYaw,
                                        float tickDelta, float scale, CallbackInfo ci) {
        RiderTilt.apply(entity, matrices, tickDelta);
    }
}
