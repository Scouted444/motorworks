package com.motorworks.client;

import com.motorworks.CarEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Where a seated rider's eye is: the seat point plus eye height measured along the car's own (tilted) up axis, so on
 * a hill the camera leans back with the seat instead of staying world-upright and drifting out of the cabin.
 */
@Environment(EnvType.CLIENT)
public final class SeatCamera {
    private SeatCamera() {
    }

    public static Vec3d eye(Entity rider, float tickDelta) {
        if (!(rider.getVehicle() instanceof CarEntity car) || car.getCarType().isBike()) {
            return null;
        }
        int index = car.getPassengerList().indexOf(rider);
        if (index < 0 || index >= car.getCarType().seats.length) {
            return null;
        }
        double[] seat = car.getCarType().seats[index];
        float pitch = MathHelper.lerp(tickDelta, car.prevGroundPitch, car.groundPitch);
        float roll = MathHelper.lerp(tickDelta, car.prevGroundRoll, car.groundRoll);
        float step = MathHelper.lerp(tickDelta, car.prevStepOffset, car.stepOffset);
        Vec3d local = new Vec3d(-seat[0], seat[2] + car.rideOffset() + rider.getStandingEyeHeight(), seat[1]);
        Vec3d turned = CarEntity.toWorldOffset(local, car.getYaw(tickDelta), pitch, roll);
        return car.getLerpedPos(tickDelta).add(turned.x, turned.y + step, turned.z);
    }
}
