package com.motorworks.client;

import com.motorworks.CarEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

/**
 * Arm poses for people sitting in a Motorworks car, applied after vanilla has posed the model (see the
 * BipedEntityModel mixin).
 *
 * The driver holds the wheel at a quarter to three. As the wheel turns the hands ride round the rim: one rises while
 * the other drops, and both slide towards the side the wheel is turning to. After every gear change the right hand
 * leaves the wheel, reaches down and in for the shifter on the centre console, then comes back. Passengers rest their
 * hands on their knees.
 */
@Environment(EnvType.CLIENT)
public final class DriverPose {
    /** Arm pitch that puts the hands on the rim at the height of the hub (negative = forward). */
    private static final float WHEEL_PITCH = -1.05f;
    /** How far each arm turns in towards the wheel (yaw). */
    private static final float WHEEL_IN = 0.30f;
    /** Rim radius over arm length: how much a hand's angle changes as it rides round the wheel. */
    private static final float RIM = 0.26f;

    private DriverPose() {
    }

    public static void apply(LivingEntity entity, ModelPart rightArm, ModelPart leftArm, float animationProgress) {
        if (!(entity.getVehicle() instanceof CarEntity car) || car.getCarType().isBike()) {
            return;
        }
        float partial = MathHelper.fractionalPart(animationProgress);
        if (car.getControllingPassenger() != entity) {
            // passenger: hands resting on the knees
            rightArm.pitch = -0.55f;
            leftArm.pitch = -0.55f;
            rightArm.yaw = -0.12f;
            leftArm.yaw = 0.12f;
            rightArm.roll = 0f;
            leftArm.roll = 0f;
            return;
        }

        // The model's steering wheel turns 4 degrees per degree of road-wheel steer; hands shuffle beyond ~100 degrees.
        float steer = MathHelper.lerp(partial, car.prevVisualSteer, car.visualSteer);
        float wheelDeg = MathHelper.clamp(steer * 4f, -100f, 100f);
        float a = wheelDeg * MathHelper.RADIANS_PER_DEGREE;
        float rise = MathHelper.sin(a) * RIM;            // turning left lifts the right hand and drops the left
        float slide = (1f - MathHelper.cos(a)) * RIM;    // both hands move round towards the top of the rim

        float rPitch = WHEEL_PITCH - rise - slide * 0.4f;
        float lPitch = WHEEL_PITCH + rise - slide * 0.4f;
        float rYaw = -WHEEL_IN + (a > 0 ? slide : -slide) * 0.5f;
        float lYaw = WHEEL_IN + (a > 0 ? slide : -slide) * 0.5f;

        // Gear change: the right hand drops to the shifter and comes back (a smooth arc over SHIFT_ANIM_TICKS).
        if (car.shiftAnim > 0) {
            float t = 1f - (car.shiftAnim - partial) / CarEntity.SHIFT_ANIM_TICKS;
            float reach = MathHelper.sin(MathHelper.clamp(t, 0f, 1f) * MathHelper.PI);
            rPitch = MathHelper.lerp(reach, rPitch, -0.55f);
            rYaw = MathHelper.lerp(reach, rYaw, -0.75f);
        }

        rightArm.pitch = rPitch;
        leftArm.pitch = lPitch;
        rightArm.yaw = rYaw;
        leftArm.yaw = lYaw;
        rightArm.roll = 0f;
        leftArm.roll = 0f;
    }
}
