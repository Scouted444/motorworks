package com.motorworks.mixin.client;

import com.motorworks.client.RearCamera;
import com.motorworks.client.SeatCamera;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person in a car: the eye sits on the tilted seat, so slopes can't push the camera out of the cabin. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPos(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void motorworks$seatEye(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView,
                                    float tickDelta, CallbackInfo ci) {
        Vec3d cam = RearCamera.eye(tickDelta);
        if (cam != null) {                          // the backup camera's own view
            setRotation(RearCamera.yaw(tickDelta), RearCamera.pitch());
            setPos(cam.x, cam.y, cam.z);
            return;
        }
        if (thirdPerson) {
            return;
        }
        Vec3d eye = SeatCamera.eye(focusedEntity, tickDelta);
        if (eye != null) {
            setPos(eye.x, eye.y, eye.z);
        }
    }
}
