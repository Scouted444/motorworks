package com.motorworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.motorworks.CarEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Leans anyone sitting in a car with the car's body as it follows slopes, stairs and kerbs. */
@Environment(EnvType.CLIENT)
public final class RiderTilt {
    private RiderTilt() {
    }

    /** Called at the start of LivingEntityRenderer.setupTransforms (the matrix origin is the rider's feet). */
    public static void apply(LivingEntity entity, PoseStack ms, float tickDelta) {
        if (!(entity.getVehicle() instanceof CarEntity car)) {
            return;
        }
        if (car.getCarType().straddle()) {
            straddle(entity, car, ms, tickDelta);
            return;
        }
        float pitch = Mth.lerp(tickDelta, car.prevGroundPitch, car.groundPitch);
        float roll = Mth.lerp(tickDelta, car.prevGroundRoll, car.groundRoll);
        if (Math.abs(pitch) < 0.01f && Math.abs(roll) < 0.01f) {
            return;
        }
        // the same tilt the car body gets in CarRenderer, applied in the car's heading
        float yaw = car.getViewYRot(tickDelta);
        ms.rotate(Axis.YP.rotationDegrees(-yaw));
        ms.rotate(Axis.XP.rotationDegrees(pitch));
        ms.rotate(Axis.ZP.rotationDegrees(roll));
        ms.rotate(Axis.YP.rotationDegrees(yaw));
    }

    /**
     * On a bike (or the jet ski) the rider banks with the machine about its ground line, rises with it in a wheelie
     * about the back tyre, and leans forward from the hips into the bike's riding position.
     */
    private static void straddle(LivingEntity entity, CarEntity car, PoseStack ms, float tickDelta) {
        com.motorworks.CarType t = car.getCarType();
        int seatIndex = car.seatOf(entity);
        if (seatIndex < 0 || seatIndex >= t.seats.length) {
            return;
        }
        double[] seat = t.seats[seatIndex];
        float fx = (float) -seat[0], fy = (float) seat[2], fz = (float) seat[1];
        float yaw = car.getViewYRot(tickDelta);
        float lean = Mth.lerp(tickDelta, car.prevBikeLean, car.bikeLean);
        float wheelie = Mth.lerp(tickDelta, car.prevWheelie, car.wheelie);
        float pivotZ = t.isBike() ? BikeModels.geo(t).rz() * CarModels.U : -0.9f;
        ms.rotate(Axis.YP.rotationDegrees(-yaw));
        ms.translate(-fx, -fy, -fz);                              // to the bike's origin on the ground
        ms.rotate(Axis.XP.rotationDegrees(Mth.lerp(tickDelta, car.prevGroundPitch, car.groundPitch)));
        ms.rotate(Axis.ZP.rotationDegrees(Mth.lerp(tickDelta, car.prevGroundRoll, car.groundRoll)));
        ms.rotate(Axis.ZP.rotationDegrees(-lean));
        ms.translate(0f, 0f, pivotZ);
        ms.rotate(Axis.XP.rotationDegrees(-wheelie));
        ms.translate(0f, 0f, -pivotZ);
        ms.translate(fx, fy, fz);
        ms.translate(0f, 0.75f, 0f);                              // lean forward from the hips
        ms.rotate(Axis.XP.rotation(BikePose.torso(car, entity)));
        ms.translate(0f, -0.75f, 0f);
        ms.rotate(Axis.YP.rotationDegrees(yaw));
    }
}
