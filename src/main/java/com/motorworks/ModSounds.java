package com.motorworks;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class ModSounds {
    public static SoundEvent HORN;
    public static SoundEvent ENGINE;

    private ModSounds() {
    }

    public static void register() {
        HORN = register("car_horn");
        ENGINE = register("car_engine");
    }

    private static SoundEvent register(String name) {
        Identifier id = new Identifier(Motorworks.MOD_ID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }
}
