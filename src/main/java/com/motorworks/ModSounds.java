package com.motorworks;

import com.motorworks.mc.Ids;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class ModSounds {
    public static SoundEvent HORN;
    public static SoundEvent ENGINE;
    public static SoundEvent SIREN;
    public static SoundEvent RADIO_CHIRP;
    public static SoundEvent CRASH, SKID, GRAVEL, RATCHET;

    private ModSounds() {
    }

    public static void register() {
        HORN = register("car_horn");
        ENGINE = register("car_engine");
        SIREN = register("siren");
        RADIO_CHIRP = register("radio_chirp");
        CRASH = register("car_crash");
        SKID = register("tyre_skid");
        GRAVEL = register("loose_ground");
        RATCHET = register("ratchet");
    }

    private static SoundEvent register(String name) {
        Identifier id = Ids.of(name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }
}
