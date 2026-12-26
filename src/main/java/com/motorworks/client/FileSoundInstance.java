package com.motorworks.client;

import com.motorworks.mc.Ids;
import com.motorworks.Motorworks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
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
public class FileSoundInstance extends AbstractSoundInstance implements TickableSoundInstance {
    private final Path file;
    private final boolean positional;
    private Entity follow;
    private boolean done;

    public FileSoundInstance(Path file, boolean positional, double x, double y, double z) {
        // a registered streaming sound event, whose audio we replace with the file below
        super(Ids.of("cd_stream"), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.file = file;
        this.positional = positional;
        this.looping = false;
        this.volume = positional ? 4.0f : 1.0f;      // like a jukebox: heard ~64 blocks away
        this.relative = !positional;
        this.attenuation = positional ? Attenuation.LINEAR : Attenuation.NONE;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /** Heard from a moving entity (someone carrying a portable CD player), within ~16 blocks. */
    public FileSoundInstance(Path file, Entity follow) {
        this(file, true, follow.getX(), follow.getY(), follow.getZ());
        this.follow = follow;
        this.volume = 1.0f;
    }

    @Override
    public boolean isStopped() {
        return done;
    }

    @Override
    public void tick() {
        if (follow != null) {
            if (follow.isRemoved()) {
                done = true;
            } else {
                x = follow.getX();
                y = follow.getY() + 1.0;
                z = follow.getZ();
            }
        }
    }

    public static Path musicFolder() {
        Path dir = net.minecraft.client.Minecraft.getInstance().gameDirectory.toPath().resolve("motorworks_music");
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
        }
        return dir;
    }

    @Override
    public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary loader, Identifier id, boolean repeatInstantly) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                InputStream in = new BufferedInputStream(Files.newInputStream(file), 1 << 16);
                String name = file.getFileName().toString().toLowerCase();
                return name.endsWith(".ogg") ? new JOrbisAudioStream(in) : new Mp3AudioStream(in, positional);
            } catch (IOException e) {
                throw new CompletionException(e);
            }
        }, Util.backgroundExecutor());
    }
}
