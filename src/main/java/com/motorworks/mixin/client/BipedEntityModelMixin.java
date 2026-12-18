package com.motorworks.mixin.client;

import com.motorworks.client.DriverPose;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses the arms of anyone sitting in a car: hands on the wheel (and on the shifter at gear changes) for the driver. */
@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin {
    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void motorworks$poseArms(LivingEntity entity, float limbAngle, float limbDistance, float animationProgress,
                                     float headYaw, float headPitch, CallbackInfo ci) {
        BipedEntityModel<?> self = (BipedEntityModel<?>) (Object) this;
        DriverPose.apply(entity, self.rightArm, self.leftArm, animationProgress);
        com.motorworks.client.BikePose.apply(entity, self, animationProgress);
    }
}
