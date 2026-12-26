package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.CarType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How people sit on motorcycles and the jet ski. The whole body leans forward from the hips by the bike's riding
 * position (tucked on the sport bike, upright on the cruiser), and leans with the machine into corners (RiderTilt).
 * Each limb is then aimed at a real point on the bike: hands on the grips (following the bars as they turn), feet on
 * the pegs or the cruiser's forward floorboards; stopped, the rider puts the left foot down. A pillion holds the
 * rider's waist with their feet on the passenger pegs.
 */
@Environment(EnvType.CLIENT)
public final class BikePose {
    private BikePose() {
    }

    private static final float P = 1f / 16f;
    /** Hip pivot above the feet, hip half-spacing; shoulder pivot height and half-spacing (blocks). */
    private static final float HIP_Y = 0.75f, HIP_X = 1.9f / 16f, LEG = 12f / 16f;

    /** Riding position for one bike: grips, pegs and torso lean for the rider (seat 0) and the pillion (seat 1). */
    public record Fit(float[] grip, float[] peg, float torso, float[] pillionPeg, float pillionTorso,
                      float[] pivot, float[] axis, float steerScale) {
    }

    public static Fit fit(CarType t) {
        if (t == CarType.CRUISER) {
            return new Fit(new float[]{7.7f, 15.7f, 5.7f}, new float[]{6f, 4.6f, 7.6f}, -0.10f,
                    new float[]{4.4f, 6.2f, -6.9f}, 0.0f, new float[]{0, 17.5f, 8}, new float[]{0, 12.86f, -7}, 1f);
        } else if (t == CarType.DIRT_BIKE) {
            return new Fit(new float[]{6.8f, 21.9f, 7.8f}, new float[]{4.2f, 6.8f, -3f}, 0.30f,
                    new float[]{4.2f, 6.8f, -3f}, 0.30f, new float[]{0, 20, 8}, new float[]{0, 15.04f, -4}, 1f);
        } else if (t == CarType.JET_SKI) {
            return new Fit(new float[]{6.5f, 16.7f, 6.8f}, new float[]{6.5f, 8.4f, -4f}, 0.35f,
                    new float[]{6.5f, 8.4f, -10f}, 0.25f, new float[]{0, 0, 5}, new float[]{0, 1, 0}, 0.8f);
        }
        return new Fit(new float[]{5.4f, 13.7f, 7.5f}, new float[]{4.4f, 6.2f, -6f}, 0.62f,
                new float[]{4.4f, 7.2f, -10f}, 0.35f, new float[]{0, 16, 8.5f}, new float[]{0, 11.68f, -3}, 1f);
    }

    /** Torso lean (radians forward) for whoever sits in this seat. */
    public static float torso(CarEntity car, Entity rider) {
        Fit f = fit(car.getCarType());
        return car.seatOf(rider) == 0 ? f.torso() : f.pillionTorso();
    }

    /** A grip (side +1 left, -1 right) in bike space (blocks), turned with the bars. */
    private static float[] grip(Fit f, int side, float steer) {
        Vector3f v = new Vector3f(side * f.grip()[0] * P - f.pivot()[0] * P, f.grip()[1] * P - f.pivot()[1] * P, f.grip()[2] * P - f.pivot()[2] * P);
        Vector3f ax = new Vector3f(f.axis()[0], f.axis()[1], f.axis()[2]).normalize();
        new Quaternionf().rotationAxis((float) Math.toRadians(steer * f.steerScale()), ax.x, ax.y, ax.z).transform(v);
        return new float[]{v.x + f.pivot()[0] * P, v.y + f.pivot()[1] * P, v.z + f.pivot()[2] * P};
    }

    /** Where the hands go, {right, left}, in bike space; for FirstPersonArms and the model pose. */
    public static float[][] handTargets(CarEntity car, Entity rider, float partial) {
        CarType t = car.getCarType();
        int seat = car.seatOf(rider);
        if (seat < 0 || seat >= t.seats.length) {
            return null;
        }
        Fit f = fit(t);
        float steer = MathHelper.lerp(partial, car.prevVisualSteer, car.visualSteer);
        if (seat == 0) {
            return new float[][]{grip(f, -1, steer), grip(f, 1, steer)};
        }
        // pillion: hands round the rider's waist
        double[] front = t.seats[0];
        float y = (float) front[2] + 0.92f, z = (float) front[1] - 0.02f;
        return new float[][]{{-0.20f, y, z}, {0.20f, y, z}};
    }

    /** Called from the BipedEntityModel mixin after vanilla's riding pose. */
    public static void apply(LivingEntity entity, BipedEntityModel<?> model, float animationProgress) {
        if (!(entity.getVehicle() instanceof CarEntity car) || !car.getCarType().straddle()) {
            return;
        }
        CarType t = car.getCarType();
        int seatIndex = car.seatOf(entity);
        if (seatIndex < 0 || seatIndex >= t.seats.length) {
            return;
        }
        float partial = MathHelper.fractionalPart(animationProgress);
        double[] seat = t.seats[seatIndex];
        float[] feet = {(float) -seat[0], (float) seat[2], (float) seat[1]};
        Fit f = fit(t);
        float torso = seatIndex == 0 ? f.torso() : f.pillionTorso();
        float bodyYaw = MathHelper.lerpAngleDegrees(partial, entity.lastBodyYaw, entity.bodyYaw);
        float yawOff = MathHelper.wrapDegrees(bodyYaw - car.getYaw(partial)) * MathHelper.RADIANS_PER_DEGREE;

        float[][] hands = handTargets(car, entity, partial);
        if (hands != null) {
            set(model.rightArm, aim(hands[0], feet, torso, -DriverPose.SHOULDER_X, DriverPose.SHOULDER_Y, yawOff));
            set(model.leftArm, aim(hands[1], feet, torso, DriverPose.SHOULDER_X, DriverPose.SHOULDER_Y, yawOff));
        }
        float[] peg = seatIndex == 0 ? f.peg() : f.pillionPeg();
        float[] rightFoot = {-peg[0] * P, peg[1] * P, peg[2] * P}, leftFoot = {peg[0] * P, peg[1] * P, peg[2] * P};
        if (seatIndex == 0) {
            // stopped: the left foot comes off the peg and down to the ground beside the bike
            float down = MathHelper.lerp(partial, car.prevFootDown, car.footDown);
            float[] ground = {0.40f, 0.02f, feet[2] + 0.12f};
            for (int i = 0; i < 3; i++) {
                leftFoot[i] = MathHelper.lerp(down, leftFoot[i], ground[i]);
            }
        }
        set(model.rightLeg, aim(rightFoot, feet, torso, -HIP_X, HIP_Y, yawOff));
        set(model.leftLeg, aim(leftFoot, feet, torso, HIP_X, HIP_Y, yawOff));
        model.head.pitch -= torso;                       // keep looking ahead while the body leans over
        model.hat.setTransform(model.head.getTransform());
    }

    private static void set(ModelPart part, float[] a) {
        part.pitch = a[0];
        part.yaw = a[1];
        part.roll = 0f;
    }

    /**
     * Aims a limb hanging from a pivot (x, y above the feet) at a target in bike space. The torso has been turned
     * forward about the hips by {@code torso}, so the target is first brought back into the unturned body frame.
     */
    private static float[] aim(float[] target, float[] feet, float torso, float pivotX, float pivotY, float bodyYaw) {
        float tx = target[0] - feet[0], ty = target[1] - feet[1], tz = target[2] - feet[2];
        float cs = MathHelper.cos(bodyYaw), sn = MathHelper.sin(bodyYaw);
        float bx = tx * cs + tz * sn, bz = -tx * sn + tz * cs;
        // undo the lean about the hips: y' = y cos + z sin, z' = -y sin + z cos (relative to the hip)
        float hy = ty - HIP_Y;
        float c = MathHelper.cos(torso), s = MathHelper.sin(torso);
        float uy = hy * c + bz * s + HIP_Y, uz = -hy * s + bz * c;
        float dx = bx - pivotX, dy = uy - pivotY, dz = uz;
        float len = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4f) {
            return new float[]{0f, 0f};
        }
        float mx = dx / len, my = -dy / len, mz = -dz / len;
        float pitch = -(float) Math.acos(MathHelper.clamp(my, -1f, 1f));
        float yaw = (float) Math.atan2(-mx, -mz);
        return new float[]{pitch, yaw};
    }
}
