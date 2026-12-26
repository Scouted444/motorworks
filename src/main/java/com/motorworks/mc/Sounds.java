package com.motorworks.mc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Block sounds that no longer have a name of their own in the game's code. */
public final class Sounds {
    public static final SoundEvent CHAIN_PLACE = sound("block.chain.place"), CHAIN_BREAK = sound("block.chain.break"), METAL_PLACE = sound("block.metal.place");

    private Sounds() {
    }

    private static SoundEvent sound(String id) {
        return BuiltInRegistries.SOUND_EVENT.getOptional(Ids.parse("minecraft:" + id)).orElseGet(() -> SoundEvent.createVariableRangeEvent(Ids.parse("minecraft:" + id)));
    }
}
