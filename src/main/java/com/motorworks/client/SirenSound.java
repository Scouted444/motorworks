package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.ModSounds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** A police car's siren: loops while its siren is switched on, follows the car, and is heard from a long way off. */
@Environment(EnvType.CLIENT)
public final class SirenSound extends AbstractTickableSoundInstance {
    private static final Map<Integer, SirenSound> PLAYING = new HashMap<>();
    private final CarEntity car;

    private SirenSound(CarEntity car) {
        super(ModSounds.SIREN, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.car = car;
        this.looping = true;
        this.delay = 0;
        this.volume = 3.0f;                          // carries ~48 blocks
        this.attenuation = Attenuation.LINEAR;
        tick();
    }

    @Override
    public void tick() {
        if (car.isRemoved() || car.getPoliceMode() != 2) {
            stop();
            return;
        }
        x = car.getX();
        y = car.getY() + 1.4;
        z = car.getZ();
    }

    /** Starts sirens that were switched on and forgets finished ones. */
    static void tickAll(Minecraft client) {
        if (client.level == null) {
            PLAYING.clear();
            return;
        }
        for (Iterator<Map.Entry<Integer, SirenSound>> it = PLAYING.entrySet().iterator(); it.hasNext(); ) {
            if (it.next().getValue().isStopped()) {
                it.remove();
            }
        }
        if (client.player == null || client.level.getGameTime() % 5 != 0) {
            return;
        }
        for (Entity e : client.level.entitiesForRendering()) {
            if (e instanceof CarEntity car && car.getPoliceMode() == 2 && !PLAYING.containsKey(car.getId())
                    && car.distanceToSqr(client.player) < 96 * 96) {
                SirenSound s = new SirenSound(car);
                PLAYING.put(car.getId(), s);
                client.getSoundManager().play(s);
            }
        }
    }
}
