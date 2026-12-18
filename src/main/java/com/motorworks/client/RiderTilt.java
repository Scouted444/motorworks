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
        if (!(entity.getVehicle() instanceof CarEntity car)) {
            return;
        }
        if (car.getCarType().straddle()) {
            straddle(entity, car, ms, tickDelta);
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

    /**
     * On a bike (or the jet ski) the rider banks with the machine about its ground line, rises with it in a wheelie
     * about the back tyre, and leans forward from the hips into the bike's riding position.
     */
    private static void straddle(LivingEntity entity, CarEntity car, MatrixStack ms, float tickDelta) {
        com.motorworks.CarType t = car.getCarType();
        int seatIndex = car.seatOf(entity);
        if (seatIndex < 0 || seatIndex >= t.seats.length) {
            return;
        }
        double[] seat = t.seats[seatIndex];
        float fx = (float) -seat[0], fy = (float) seat[2], fz = (float) seat[1];
        float yaw = car.getYaw(tickDelta);
        float lean = MathHelper.lerp(tickDelta, car.prevBikeLean, car.bikeLean);
        float wheelie = MathHelper.lerp(tickDelta, car.prevWheelie, car.wheelie);
        float pivotZ = t.isBike() ? BikeModels.geo(t).rz() * CarModels.U : -0.9f;
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
        ms.translate(-fx, -fy, -fz);                              // to the bike's origin on the ground
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(MathHelper.lerp(tickDelta, car.prevGroundPitch, car.groundPitch)));
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.lerp(tickDelta, car.prevGroundRoll, car.groundRoll)));
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-lean));
        ms.translate(0f, 0f, pivotZ);
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-wheelie));
        ms.translate(0f, 0f, -pivotZ);
        ms.translate(fx, fy, fz);
        ms.translate(0f, 0.75f, 0f);                              // lean forward from the hips
        ms.multiply(RotationAxis.POSITIVE_X.rotationAngle(BikePose.torso(car, entity)));
        ms.translate(0f, -0.75f, 0f);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
    }
}
