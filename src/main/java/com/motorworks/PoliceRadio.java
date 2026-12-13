package com.motorworks;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The two-way radio in police cars. Everyone sitting in a police car on the same channel (1-9) hears every call: typed
 * messages, quick codes ("10-4", "Need backup") and shared locations, which listeners can send straight to their GPS.
 */
public final class PoliceRadio {
    /** Client to server: kind (0 message, 1 my location), text. */
    public static final Identifier SEND = new Identifier(Motorworks.MOD_ID, "police_radio_send");
    /** Server to client: channel, sender name, text, has position, x, y, z. */
    public static final Identifier RECEIVE = new Identifier(Motorworks.MOD_ID, "police_radio_receive");
    public static final int MAX_LENGTH = 120;

    private static final Map<UUID, Long> LAST = new HashMap<>();

    private PoliceRadio() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SEND, (server, player, handler, buf, sender) -> {
            int kind = buf.readVarInt();
            String text = buf.readString(MAX_LENGTH * 2);
            server.execute(() -> send(player, kind, text));
        });
    }

    private static void send(ServerPlayerEntity player, int kind, String raw) {
        if (!(player.getVehicle() instanceof CarEntity car) || car.getCarType() != CarType.POLICE) {
            return;
        }
        long now = player.getServer().getTicks();
        Long last = LAST.get(player.getUuid());
        if (last != null && now - last < 15) {
            return;                                     // a short cooldown, so the channel can't be flooded
        }
        LAST.put(player.getUuid(), now);
        String text = raw.replaceAll("[\\p{Cntrl}]", "").trim();
        if (text.length() > MAX_LENGTH) {
            text = text.substring(0, MAX_LENGTH);
        }
        boolean location = kind == 1;
        if (location) {
            text = "My location: " + player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ();
        }
        if (text.isEmpty()) {
            return;
        }
        int channel = car.getRadioChannel();
        for (ServerPlayerEntity listener : player.getServer().getPlayerManager().getPlayerList()) {
            if (listener.getWorld() != player.getWorld()
                    || !(listener.getVehicle() instanceof CarEntity other)
                    || other.getCarType() != CarType.POLICE || other.getRadioChannel() != channel) {
                continue;
            }
            PacketByteBuf out = PacketByteBufs.create();
            out.writeVarInt(channel);
            out.writeString(player.getName().getString());
            out.writeString(text);
            out.writeBoolean(location);
            out.writeInt(player.getBlockX());
            out.writeInt(player.getBlockY());
            out.writeInt(player.getBlockZ());
            ServerPlayNetworking.send(listener, RECEIVE, out);
        }
    }
}
