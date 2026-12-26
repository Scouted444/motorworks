package com.motorworks.client;

import com.motorworks.mc.Net;
import com.motorworks.ModSounds;
import com.motorworks.PoliceRadio;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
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
        NetClient.onClient(PoliceRadio.RECEIVE, (client, buf) -> {
            int channel = buf.readVarInt();
            String name = buf.readUtf();
            String text = buf.readUtf();
            boolean hasPos = buf.readBoolean();
            BlockPos pos = new BlockPos(buf.readInt(), buf.readInt(), buf.readInt());
            client.execute(() -> receive(client, channel, name, text, hasPos ? pos : null));
        });
    }

    private static void receive(Minecraft client, int channel, String name, String text, BlockPos pos) {
        LOG.add("[" + channel + "] " + name + ": " + text);
        while (LOG.size() > 6) {
            LOG.remove(0);
        }
        if (pos != null) {
            lastLocation = pos;
            lastLocationFrom = name;
        }
        if (client.player != null) {
            client.player.sendSystemMessage(Component.literal("[Police ch." + channel + "] ").withStyle(ChatFormatting.BLUE)
                    .append(Component.literal(name + ": ").withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(text).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(pos != null ? "  (N > Police > Go there)" : "").withStyle(ChatFormatting.GRAY)));
        }
        client.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(ModSounds.RADIO_CHIRP), 1.0f, 0.8f));
    }

    public static void send(String text) {
        FriendlyByteBuf buf = Net.buf();
        buf.writeVarInt(0);
        buf.writeUtf(text);
        NetClient.toServer(PoliceRadio.SEND, buf);
    }

    public static void shareLocation() {
        FriendlyByteBuf buf = Net.buf();
        buf.writeVarInt(1);
        buf.writeUtf("");
        NetClient.toServer(PoliceRadio.SEND, buf);
    }

    public static BlockPos lastLocation() {
        return lastLocation;
    }

    public static String lastLocationFrom() {
        return lastLocationFrom;
    }
}
