package com.motorworks.mixin.client;

import com.motorworks.client.RiderTilt;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import com.motorworks.client.RiderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Riders lean with the car on slopes (see RiderTilt). */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "setupTransforms(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;FF)V", at = @At("HEAD"))
    private void motorworks$tiltWithCar(LivingEntityRenderState state, MatrixStack matrices, float bodyYaw, float scale, CallbackInfo ci) {
        if (((RiderState) state).motorworks$entity() instanceof LivingEntity entity) {
            RiderTilt.apply(entity, matrices, ((RiderState) state).motorworks$delta());
        }
    }
}
