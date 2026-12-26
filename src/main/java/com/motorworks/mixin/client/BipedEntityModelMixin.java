package com.motorworks.mixin.client;

import com.motorworks.client.DriverPose;
import com.motorworks.client.RiderState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses the arms of anyone sitting in a car: hands on the wheel (and on the shifter at gear changes) for the driver. */
@Mixin(HumanoidModel.class)
public abstract class BipedEntityModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void motorworks$poseArms(HumanoidRenderState state, CallbackInfo ci) {
        if (((RiderState) state).motorworks$entity() instanceof LivingEntity entity) {
            HumanoidModel<?> self = (HumanoidModel<?>) (Object) this;
            DriverPose.apply(entity, self.rightArm, self.leftArm, state.ageInTicks);
            com.motorworks.client.BikePose.apply(entity, self, state.ageInTicks);
        }
    }
}
