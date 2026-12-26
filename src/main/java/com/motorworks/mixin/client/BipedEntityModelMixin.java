package com.motorworks.mixin.client;

import com.motorworks.client.DriverPose;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import com.motorworks.client.RiderState;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses the arms of anyone sitting in a car: hands on the wheel (and on the shifter at gear changes) for the driver. */
@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin {
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V", at = @At("TAIL"))
    private void motorworks$poseArms(BipedEntityRenderState state, CallbackInfo ci) {
        if (((RiderState) state).motorworks$entity() instanceof LivingEntity entity) {
            BipedEntityModel<?> self = (BipedEntityModel<?>) (Object) this;
            DriverPose.apply(entity, self.rightArm, self.leftArm, state.age);
            com.motorworks.client.BikePose.apply(entity, self, state.age);
        }
    }
}
