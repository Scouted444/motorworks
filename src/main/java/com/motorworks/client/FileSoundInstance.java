package com.motorworks.client;

import com.motorworks.Motorworks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.client.sound.AudioStream;
import net.minecraft.client.sound.OggAudioStream;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundLoader;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Plays a song file from your motorworks_music folder (MP3 or OGG) through Minecraft's sound engine, on the
 * Jukebox/Note Blocks volume slider. Either inside the car (not positional) or from a CD Player block (positional).
 */
@Environment(EnvType.CLIENT)
public class FileSoundInstance extends AbstractSoundInstance {
    private final Path file;
    private final boolean positional;

    public FileSoundInstance(Path file, boolean positional, double x, double y, double z) {
        // a registered streaming sound event, whose audio we replace with the file below
        super(new Identifier(Motorworks.MOD_ID, "cd_stream"), SoundCategory.RECORDS, SoundInstance.createRandom());
        this.file = file;
        this.positional = positional;
        this.repeat = false;
        this.volume = positional ? 4.0f : 1.0f;      // like a jukebox: heard ~64 blocks away
        this.relative = !positional;
        this.attenuationType = positional ? AttenuationType.LINEAR : AttenuationType.NONE;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static Path musicFolder() {
        Path dir = net.minecraft.client.MinecraftClient.getInstance().runDirectory.toPath().resolve("motorworks_music");
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
        }
        return dir;
    }

    @Override
    public CompletableFuture<AudioStream> getAudioStream(SoundLoader loader, Identifier id, boolean repeatInstantly) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                InputStream in = new BufferedInputStream(Files.newInputStream(file), 1 << 16);
                String name = file.getFileName().toString().toLowerCase();
                return name.endsWith(".ogg") ? new OggAudioStream(in) : new Mp3AudioStream(in, positional);
            } catch (IOException e) {
                throw new CompletionException(e);
            }
        }, Util.getMainWorkerExecutor());
    }
}
