package com.motorworks.client;

import com.motorworks.ModSounds;
import com.motorworks.PoliceRadio;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** The police radio on your side: sends calls, shows incoming ones in chat and on the Police tab, remembers locations. */
@Environment(EnvType.CLIENT)
public final class PoliceRadioClient {
    public static final String[] CODES = {"10-4", "En route", "On scene", "Need backup!", "In pursuit!", "All clear"};
    /** Recent calls, newest last: "[ch] Name: text". */
    public static final List<String> LOG = new ArrayList<>();
    private static BlockPos lastLocation;
    private static String lastLocationFrom;

    private PoliceRadioClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(PoliceRadio.RECEIVE, (client, handler, buf, sender) -> {
            int channel = buf.readVarInt();
            String name = buf.readString();
            String text = buf.readString();
            boolean hasPos = buf.readBoolean();
            BlockPos pos = new BlockPos(buf.readInt(), buf.readInt(), buf.readInt());
            client.execute(() -> receive(client, channel, name, text, hasPos ? pos : null));
        });
    }

    private static void receive(MinecraftClient client, int channel, String name, String text, BlockPos pos) {
        LOG.add("[" + channel + "] " + name + ": " + text);
        while (LOG.size() > 6) {
            LOG.remove(0);
        }
        if (pos != null) {
            lastLocation = pos;
            lastLocationFrom = name;
        }
        if (client.player != null) {
            client.player.sendMessage(Text.literal("[Police ch." + channel + "] ").formatted(Formatting.BLUE)
                    .append(Text.literal(name + ": ").formatted(Formatting.AQUA))
                    .append(Text.literal(text).formatted(Formatting.WHITE))
                    .append(Text.literal(pos != null ? "  (N > Police > Go there)" : "").formatted(Formatting.GRAY)), false);
        }
        client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.RADIO_CHIRP, 1.0f, 0.8f));
    }

    public static void send(String text) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(0);
        buf.writeString(text);
        ClientPlayNetworking.send(PoliceRadio.SEND, buf);
    }

    public static void shareLocation() {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(1);
        buf.writeString("");
        ClientPlayNetworking.send(PoliceRadio.SEND, buf);
    }

    public static BlockPos lastLocation() {
        return lastLocation;
    }

    public static String lastLocationFrom() {
        return lastLocationFrom;
    }
}
