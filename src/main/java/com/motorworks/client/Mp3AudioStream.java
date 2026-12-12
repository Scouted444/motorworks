package com.motorworks.client;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.BitstreamException;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.JavaLayerException;
import javazoom.jl.decoder.SampleBuffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.sound.AudioStream;
import org.lwjgl.BufferUtils;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;

/**
 * Streams an MP3 file into Minecraft's sound engine (decoded with JLayer to 16-bit PCM). Positional playback (a CD
 * Player block) is mixed down to mono, because OpenAL only places mono sounds in the world.
 */
@Environment(EnvType.CLIENT)
public final class Mp3AudioStream implements AudioStream {
    private final InputStream in;
    private final Bitstream bitstream;
    private final Decoder decoder = new Decoder();
    private final boolean mono;
    private final AudioFormat format;
    private short[] pending = new short[0];
    private int pendingPos, pendingLen;

    public Mp3AudioStream(InputStream in, boolean forceMono) throws IOException {
        this.in = in;
        this.bitstream = new Bitstream(in);
        if (!decodeNext(false)) {
            throw new IOException("Not a playable MP3 file");
        }
        int channels = decoder.getOutputChannels();
        this.mono = forceMono && channels == 2;
        if (mono) {
            downmix();
        }
        this.format = new AudioFormat(decoder.getOutputFrequency(), 16, mono ? 1 : channels, true, false);
    }

    private boolean decodeNext(boolean mix) throws IOException {
        try {
            Header header = bitstream.readFrame();
            if (header == null) {
                return false;
            }
            SampleBuffer out = (SampleBuffer) decoder.decodeFrame(header, bitstream);
            bitstream.closeFrame();
            short[] buf = out.getBuffer();
            pendingLen = out.getBufferLength();
            if (pending.length < pendingLen) {
                pending = new short[pendingLen];
            }
            System.arraycopy(buf, 0, pending, 0, pendingLen);
            pendingPos = 0;
            if (mix) {
                downmix();
            }
            return true;
        } catch (JavaLayerException e) {
            throw new IOException(e);
        }
    }

    private void downmix() {
        int frames = pendingLen / 2;
        for (int i = 0; i < frames; i++) {
            pending[i] = (short) ((pending[2 * i] + pending[2 * i + 1]) / 2);
        }
        pendingLen = frames;
    }

    @Override
    public AudioFormat getFormat() {
        return format;
    }

    @Override
    public ByteBuffer getBuffer(int size) throws IOException {
        ByteBuffer out = BufferUtils.createByteBuffer(size);
        while (out.remaining() >= 2) {
            if (pendingPos >= pendingLen && !decodeNext(mono)) {
                break;
            }
            short s = pending[pendingPos++];
            out.put((byte) (s & 0xFF));
            out.put((byte) ((s >> 8) & 0xFF));
        }
        out.flip();
        return out;
    }

    @Override
    public void close() throws IOException {
        try {
            bitstream.close();
        } catch (BitstreamException ignored) {
        }
        in.close();
    }
}
