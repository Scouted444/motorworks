package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.CarType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

/**
 * Arm poses for people sitting in a Motorworks car. Each arm is aimed from the shoulder at a real point on the car:
 *
 * - The driver's hands sit on the steering-wheel rim at a quarter to three and ride round it as the wheel turns, so
 *   they stay on the rim through the whole turn (they let go and re-grip past ~100 degrees).
 * - After a gear change the right hand leaves the wheel, travels to the shifter knob and comes back.
 * - Passengers rest their hands on their knees.
 *
 * The same solution drives the third-person player model (via the BipedEntityModel mixin) and the first-person arms
 * that {@link FirstPersonArms} draws inside the car.
 */
@Environment(EnvType.CLIENT)
public final class DriverPose {
    /** Steering-wheel rim radius (matches Gfx.steeringWheel). */
    private static final float RIM = 0.15f;
    /** Shoulder pivots relative to the rider's feet, in the body frame (x = the rider's left). */
    static final float SHOULDER_X = 5f / 16f, SHOULDER_Y = 1.501f - 2f / 16f;
    /** Distance from the shoulder pivot to the end of the hand (the arm cuboid ends 10 px below its pivot). */
    static final float HAND = 10f / 16f;

    /** One arm: rotation for the model part, plus how much to stretch it so the hand ends exactly on its target. */
    public record Arm(float pitch, float yaw, float stretch) {
    }

    private DriverPose() {
    }

    /**
     * Solves both arms for {@code rider} in {@code car}. {@code bodyYawOffset} is (rider body yaw - car yaw) in
     * degrees: 0 when drawing in the car's own frame. Returns {right, left}, or null if the rider isn't in a car seat.
     */
    public static Arm[] solve(CarEntity car, Entity rider, float partial, float bodyYawOffset) {
        float[][] t = targets(car, rider, partial);
        if (t == null) {
            return null;
        }
        double[] seat = car.getCarType().seats[car.seatOf(rider)];
        float fx = (float) -seat[0], fy = (float) seat[2], fz = (float) seat[1];
        float yaw = bodyYawOffset * MathHelper.RADIANS_PER_DEGREE;
        return new Arm[]{aim(t[0], fx, fy, fz, -SHOULDER_X, yaw), aim(t[1], fx, fy, fz, SHOULDER_X, yaw)};
    }

    /**
     * Where the rider's right and left hands should be, in the car's model space (x = the car's left): on the wheel
     * rim (or the shifter knob mid-shift) for the driver, on the knees for passengers. Null if not in a seat.
     */
    public static float[][] targets(CarEntity car, Entity rider, float partial) {
        CarType type = car.getCarType();
        if (type.straddle()) {
            return BikePose.handTargets(car, rider, partial);
        }
        int seatIndex = car.seatOf(rider);
        if (seatIndex < 0 || seatIndex >= type.seats.length) {
            return null;
        }
        double[] seat = type.seats[seatIndex];
        float fx = (float) -seat[0], fy = (float) seat[2], fz = (float) seat[1];
        float lift = type == CarType.OFFROAD ? CarModels.LIFT : 0f;
        if (car.getControllingPassenger() != rider) {
            return new float[][]{{fx - 0.14f, fy + 0.70f, fz + 0.34f}, {fx + 0.14f, fy + 0.70f, fz + 0.34f}};
        }
        float[] c = CarModels.controls(type);
        float steer = MathHelper.lerp(partial, car.prevVisualSteer, car.visualSteer);
        float a = MathHelper.clamp(steer * 4f, -100f, 100f) * MathHelper.RADIANS_PER_DEGREE;
        float tilt = c[3] * MathHelper.RADIANS_PER_DEGREE;
        // grip points on the rim (wheel plane faces the driver, tilted back by the column angle)
        float[] right = rim(c, -RIM * MathHelper.cos(a), RIM * MathHelper.sin(a), tilt, lift);
        float[] left = rim(c, RIM * MathHelper.cos(a), -RIM * MathHelper.sin(a), tilt, lift);
        if (car.shiftAnim > 0) {
            float t = 1f - (car.shiftAnim - partial) / CarEntity.SHIFT_ANIM_TICKS;
            float reach = MathHelper.sin(MathHelper.clamp(t, 0f, 1f) * MathHelper.PI);
            float[] knob = {0f, c[4] + 0.03f + lift, c[5]};
            right = new float[]{MathHelper.lerp(reach, right[0], knob[0]), MathHelper.lerp(reach, right[1], knob[1]),
                    MathHelper.lerp(reach, right[2], knob[2])};
        }
        return new float[][]{right, left};
    }

    private static float[] rim(float[] c, float x, float y, float tilt, float lift) {
        return new float[]{c[0] + x, c[1] + lift + y * MathHelper.cos(tilt), c[2] - y * MathHelper.sin(tilt)};
    }

    /** Aims one arm from its shoulder at a target (car space), returning model-part angles. */
    private static Arm aim(float[] target, float fx, float fy, float fz, float shoulderX, float bodyYaw) {
        // target relative to the feet, turned into the rider's body frame
        float tx = target[0] - fx, ty = target[1] - fy, tz = target[2] - fz;
        float cs = MathHelper.cos(bodyYaw), sn = MathHelper.sin(bodyYaw);
        float bx = tx * cs + tz * sn, bz = -tx * sn + tz * cs;
        float dx = bx - shoulderX, dy = ty - SHOULDER_Y, dz = bz;
        float len = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4f) {
            return new Arm(0f, 0f, 1f);
        }
        // model space: x the same, y points down, z points backwards
        float mx = dx / len, my = -dy / len, mz = -dz / len;
        float pitch = -(float) Math.acos(MathHelper.clamp(my, -1f, 1f));
        float yaw = (float) Math.atan2(-mx, -mz);
        return new Arm(pitch, yaw, len / HAND);
    }

    /** Third person: poses the vanilla model's arms (called from the BipedEntityModel mixin). */
    public static void apply(LivingEntity entity, ModelPart rightArm, ModelPart leftArm, float animationProgress) {
        if (!(entity.getVehicle() instanceof CarEntity car) || car.getCarType().straddle()) {
            return;
        }
        float partial = MathHelper.fractionalPart(animationProgress);
        float carYaw = car.getYaw(partial);
        float bodyYaw = MathHelper.lerpAngleDegrees(partial, entity.prevBodyYaw, entity.bodyYaw);
        Arm[] arms = solve(car, entity, partial, MathHelper.wrapDegrees(bodyYaw - carYaw));
        if (arms == null) {
            return;
        }
        set(rightArm, arms[0]);
        set(leftArm, arms[1]);
    }

    private static void set(ModelPart part, Arm arm) {
        part.pitch = arm.pitch();
        part.yaw = arm.yaw();
        part.roll = 0f;
    }
}
