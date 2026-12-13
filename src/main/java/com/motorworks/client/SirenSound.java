package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.ModSounds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundCategory;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** A police car's siren: loops while its siren is switched on, follows the car, and is heard from a long way off. */
@Environment(EnvType.CLIENT)
public final class SirenSound extends MovingSoundInstance {
    private static final Map<Integer, SirenSound> PLAYING = new HashMap<>();
    private final CarEntity car;

    private SirenSound(CarEntity car) {
        super(ModSounds.SIREN, SoundCategory.NEUTRAL, SoundInstance.createRandom());
        this.car = car;
        this.repeat = true;
        this.repeatDelay = 0;
        this.volume = 3.0f;                          // carries ~48 blocks
        this.attenuationType = AttenuationType.LINEAR;
        tick();
    }

    @Override
    public void tick() {
        if (car.isRemoved() || car.getPoliceMode() != 2) {
            setDone();
            return;
        }
        x = car.getX();
        y = car.getY() + 1.4;
        z = car.getZ();
    }

    /** Starts sirens that were switched on and forgets finished ones. */
    static void tickAll(MinecraftClient client) {
        if (client.world == null) {
            PLAYING.clear();
            return;
        }
        for (Iterator<Map.Entry<Integer, SirenSound>> it = PLAYING.entrySet().iterator(); it.hasNext(); ) {
            if (it.next().getValue().isDone()) {
                it.remove();
            }
        }
        if (client.player == null || client.world.getTime() % 5 != 0) {
            return;
        }
        for (Entity e : client.world.getEntities()) {
            if (e instanceof CarEntity car && car.getPoliceMode() == 2 && !PLAYING.containsKey(car.getId())
                    && car.squaredDistanceTo(client.player) < 96 * 96) {
                SirenSound s = new SirenSound(car);
                PLAYING.put(car.getId(), s);
                client.getSoundManager().play(s);
            }
        }
    }
}
