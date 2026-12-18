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
        if (!(rider.getVehicle() instanceof CarEntity car)) {
            return null;
        }
        int index = car.seatOf(rider);
        if (index < 0 || index >= car.getCarType().seats.length) {
            return null;
        }
        double[] seat = car.getCarType().seats[index];
        float pitch = MathHelper.lerp(tickDelta, car.prevGroundPitch, car.groundPitch);
        float roll = MathHelper.lerp(tickDelta, car.prevGroundRoll, car.groundRoll);
        if (car.getCarType().straddle()) {
            // the head goes where the body leans: forward over the tank, into the corner, up in a wheelie
            float torso = BikePose.torso(car, rider);
            double up = rider.getStandingEyeHeight() - 0.75;
            double y = seat[2] + 0.75 + up * Math.cos(torso), z = seat[1] + up * Math.sin(torso);
            float w = (float) Math.toRadians(MathHelper.lerp(tickDelta, car.prevWheelie, car.wheelie));
            double pz = car.getCarType().isBike() ? BikeModels.geo(car.getCarType()).rz() * CarModels.U : -0.9;
            double wy = y * Math.cos(w) + (z - pz) * Math.sin(w), wz = pz - y * Math.sin(w) + (z - pz) * Math.cos(w);
            float lean = MathHelper.lerp(tickDelta, car.prevBikeLean, car.bikeLean);
            Vec3d turned = CarEntity.toWorldOffset(new Vec3d(-seat[0], wy + car.rideOffset(), wz), car.getYaw(tickDelta), pitch, roll - lean);
            return car.getLerpedPos(tickDelta).add(turned);
        }
        float step = MathHelper.lerp(tickDelta, car.prevStepOffset, car.stepOffset);
        Vec3d local = new Vec3d(-seat[0], seat[2] + car.rideOffset() + rider.getStandingEyeHeight(), seat[1]);
        Vec3d turned = CarEntity.toWorldOffset(local, car.getYaw(tickDelta), pitch, roll);
        return car.getLerpedPos(tickDelta).add(turned.x, turned.y + step, turned.z);
    }
}
