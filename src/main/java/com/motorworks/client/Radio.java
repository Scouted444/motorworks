package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/** The car radio: plays the music discs as stations; switches off when you leave the car. */
@Environment(EnvType.CLIENT)
public final class Radio {
    public static final String[] NAMES = {"13 FM", "Cat Radio", "Blocks 99", "Chirp", "Far Out", "Mall Music", "Mellohi",
            "Stal Jazz", "Strad", "Ward", "Wait Up", "Pigstep", "Otherside", "Relic"};
    private static final SoundEvent[] SOUNDS = {SoundEvents.MUSIC_DISC_13, SoundEvents.MUSIC_DISC_CAT,
            SoundEvents.MUSIC_DISC_BLOCKS, SoundEvents.MUSIC_DISC_CHIRP, SoundEvents.MUSIC_DISC_FAR, SoundEvents.MUSIC_DISC_MALL,
            SoundEvents.MUSIC_DISC_MELLOHI, SoundEvents.MUSIC_DISC_STAL, SoundEvents.MUSIC_DISC_STRAD, SoundEvents.MUSIC_DISC_WARD,
            SoundEvents.MUSIC_DISC_WAIT, SoundEvents.MUSIC_DISC_PIGSTEP, SoundEvents.MUSIC_DISC_OTHERSIDE, SoundEvents.MUSIC_DISC_RELIC};
    private static PositionedSoundInstance playing;
    private static int station = -1;

    private Radio() {
    }

    public static int station() {
        return station;
    }

    public static void play(int index) {
        stop();
        playing = PositionedSoundInstance.music(SOUNDS[index]);
        MinecraftClient.getInstance().getSoundManager().play(playing);
        station = index;
    }

    public static void stop() {
        if (playing != null) {
            MinecraftClient.getInstance().getSoundManager().stop(playing);
        }
        playing = null;
        station = -1;
    }
}
