package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.ModSounds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.MathHelper;

/** Engine loop that follows the car. Pitch follows the gearbox: it climbs through each gear and drops on every upshift. */
@Environment(EnvType.CLIENT)
public class CarEngineSound extends MovingSoundInstance {
    private final CarEntity car;

    public CarEngineSound(CarEntity car) {
        super(ModSounds.ENGINE, SoundCategory.NEUTRAL, SoundInstance.createRandom());
        this.car = car;
        this.repeat = true;
        this.repeatDelay = 0;
        this.volume = 0.55f;
        this.pitch = 0.6f;
        this.x = car.getX();
        this.y = car.getY();
        this.z = car.getZ();
    }

    @Override
    public void tick() {
        if (car.isRemoved() || !car.hasPassengers()) {
            setDone();
            return;
        }
        this.x = car.getX();
        this.y = car.getY();
        this.z = car.getZ();

        double speed = Math.abs(car.getMeasuredSpeed());
        float fraction = (float) Math.min(1.0, speed / car.getCarType().maxSpeed);
        float rpm = car.getRpm();
        int gear = Math.max(0, car.getGear());

        float targetPitch = 0.55f + rpm * 0.85f + gear * 0.03f;
        boolean seventies = com.motorworks.CarSpec.family(com.motorworks.CarSpec.era(car.getSpec())) == com.motorworks.CarSpec.SEVENTIES;
        if (seventies) {
            targetPitch *= 0.78f;                    // a big, slow-revving V8: deeper and louder
        }
        this.pitch = MathHelper.clamp(this.pitch + (targetPitch - this.pitch) * 0.45f, 0.42f, 2.0f);
        this.volume = (0.50f + 0.25f * rpm + 0.15f * fraction) * (seventies ? 1.25f : 1f);
    }
}
