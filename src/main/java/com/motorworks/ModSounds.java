package com.motorworks;

import com.motorworks.mc.Ids;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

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
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }
}
