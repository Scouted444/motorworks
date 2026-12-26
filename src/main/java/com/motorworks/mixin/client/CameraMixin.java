package com.motorworks.mixin.client;

import com.motorworks.client.SeatCamera;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person in a car: the eye sits on the tilted seat, so slopes can't push the camera out of the cabin. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void motorworks$seatEye(float tickDelta, CallbackInfo ci) {
        Camera self = (Camera) (Object) this;
        if (self.isDetached()) {
            return;
        }
        Vec3 eye = SeatCamera.eye(self.entity(), tickDelta);
        if (eye != null) {
            setPosition(eye.x, eye.y, eye.z);
        }
    }
}
