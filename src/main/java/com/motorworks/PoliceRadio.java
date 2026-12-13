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
    /** Client to server: the police laptop asks for its radar and units data. */
    public static final Identifier MDT_QUERY = new Identifier(Motorworks.MOD_ID, "mdt_query");
    /** Server to client: nearby vehicles, then police units. */
    public static final Identifier MDT_DATA = new Identifier(Motorworks.MOD_ID, "mdt_data");
    public static final double RADAR_RANGE = 96;

    private static final Map<UUID, Long> LAST = new HashMap<>();

    private PoliceRadio() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SEND, (server, player, handler, buf, sender) -> {
            int kind = buf.readVarInt();
            String text = buf.readString(MAX_LENGTH * 2);
            server.execute(() -> send(player, kind, text));
        });
        ServerPlayNetworking.registerGlobalReceiver(MDT_QUERY, (server, player, handler, buf, sender) ->
                server.execute(() -> answer(player)));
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

    /** The police laptop's view of the world: vehicles within radar range of the car, and every police unit. */
    private static void answer(ServerPlayerEntity player) {
        if (!(player.getVehicle() instanceof CarEntity car) || car.getCarType() != CarType.POLICE || car.getLaptop().isEmpty()) {
            return;
        }
        net.minecraft.server.world.ServerWorld world = player.getServerWorld();
        java.util.List<CarEntity> near = world.getEntitiesByClass(CarEntity.class,
                car.getBoundingBox().expand(RADAR_RANGE), c -> c != car && c.squaredDistanceTo(car) < RADAR_RANGE * RADAR_RANGE);
        near.sort(java.util.Comparator.comparingDouble(c -> c.squaredDistanceTo(car)));
        if (near.size() > 24) {
            near = near.subList(0, 24);
        }
        PacketByteBuf out = PacketByteBufs.create();
        out.writeVarInt(near.size());
        for (CarEntity c : near) {
            out.writeString(c.getCarType().id);
            out.writeVarInt(c.getCarType().year(CarSpec.era(c.getSpec())));
            out.writeVarInt(c.getColor());
            out.writeString(plate(c));
            out.writeString(ownerName(player.getServer(), c.getOwner()));
            out.writeString(c.getControllingPassenger() != null ? c.getControllingPassenger().getName().getString() : "");
            out.writeVarInt((int) Math.round(Math.abs(c.getMeasuredSpeed()) * 72));
            out.writeVarInt((int) Math.round(c.distanceTo(car)));
            out.writeBoolean(c.isLocked());
        }
        java.util.List<ServerPlayerEntity> units = new java.util.ArrayList<>();
        for (ServerPlayerEntity p : player.getServer().getPlayerManager().getPlayerList()) {
            if (p.getWorld() == world && p.getVehicle() instanceof CarEntity pc && pc.getCarType() == CarType.POLICE) {
                units.add(p);
            }
        }
        out.writeVarInt(units.size());
        for (ServerPlayerEntity p : units) {
            CarEntity pc = (CarEntity) p.getVehicle();
            out.writeString(p.getName().getString());
            out.writeVarInt(pc.getRadioChannel());
            out.writeVarInt(pc.getPoliceMode());
            out.writeInt(p.getBlockX());
            out.writeInt(p.getBlockZ());
            out.writeVarInt((int) Math.round(p.distanceTo(player)));
        }
        ServerPlayNetworking.send(player, MDT_DATA, out);
    }

    /** A licence plate made from the car's id: stable for that car, three letters and three digits. */
    public static String plate(CarEntity c) {
        long h = c.getUuid().getLeastSignificantBits() ^ c.getUuid().getMostSignificantBits();
        h = Math.abs(h);
        String letters = "ABCDEFGHJKLMNPRSTUVWXYZ";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            sb.append(letters.charAt((int) (h % letters.length())));
            h /= letters.length();
        }
        return sb.append('-').append(String.format("%03d", h % 1000)).toString();
    }

    private static String ownerName(net.minecraft.server.MinecraftServer server, UUID owner) {
        if (owner == null) {
            return "Unregistered";
        }
        ServerPlayerEntity online = server.getPlayerManager().getPlayer(owner);
        if (online != null) {
            return online.getName().getString();
        }
        return server.getUserCache() != null ? server.getUserCache().getByUuid(owner).map(com.mojang.authlib.GameProfile::getName).orElse("Unknown") : "Unknown";
    }
}
