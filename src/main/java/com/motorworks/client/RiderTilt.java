package com.motorworks.client;

import com.motorworks.CarEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Leans anyone sitting in a car with the car's body as it follows slopes, stairs and kerbs. */
@Environment(EnvType.CLIENT)
public final class RiderTilt {
    private RiderTilt() {
    }

    /** Called at the start of LivingEntityRenderer.setupTransforms (the matrix origin is the rider's feet). */
    public static void apply(LivingEntity entity, MatrixStack ms, float tickDelta) {
        if (!(entity.getVehicle() instanceof CarEntity car) || car.getCarType().isBike()) {
            return;
        }
        float pitch = MathHelper.lerp(tickDelta, car.prevGroundPitch, car.groundPitch);
        float roll = MathHelper.lerp(tickDelta, car.prevGroundRoll, car.groundRoll);
        if (Math.abs(pitch) < 0.01f && Math.abs(roll) < 0.01f) {
            return;
        }
        // the same tilt the car body gets in CarRenderer, applied in the car's heading
        float yaw = car.getYaw(tickDelta);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
    }
}
