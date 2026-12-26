package com.motorworks;

import com.motorworks.mc.Net;
import com.motorworks.mc.Ids;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * The two-way radio in police cars. Everyone sitting in a police car on the same channel (1-9) hears every call: typed
 * messages, quick codes ("10-4", "Need backup") and shared locations, which listeners can send straight to their GPS.
 */
public final class PoliceRadio {
    /** Client to server: kind (0 message, 1 my location), text. */
    public static final Identifier SEND = Ids.of("police_radio_send");
    /** Server to client: channel, sender name, text, has position, x, y, z. */
    public static final Identifier RECEIVE = Ids.of("police_radio_receive");
    public static final int MAX_LENGTH = 120;
    /** Client to server: the police laptop asks for its radar and units data. */
    public static final Identifier MDT_QUERY = Ids.of("mdt_query");
    /** Server to client: nearby vehicles, then police units. */
    public static final Identifier MDT_DATA = Ids.of("mdt_data");
    public static final double RADAR_RANGE = 96;

    private static final Map<UUID, Long> LAST = new HashMap<>();

    private PoliceRadio() {
    }

    public static void register() {
        Net.onServer(SEND, (server, player, buf) -> {
            int kind = buf.readVarInt();
            String text = buf.readUtf(MAX_LENGTH * 2);
            server.execute(() -> send(player, kind, text));
        });
        Net.onServer(MDT_QUERY, (server, player, buf) ->
                server.execute(() -> answer(player)));
    }

    private static void send(ServerPlayer player, int kind, String raw) {
        if (!(player.getVehicle() instanceof CarEntity car) || car.getCarType() != CarType.POLICE) {
            return;
        }
        long now = player.level().getServer().getTickCount();
        Long last = LAST.get(player.getUUID());
        if (last != null && now - last < 15) {
            return;                                     // a short cooldown, so the channel can't be flooded
        }
        LAST.put(player.getUUID(), now);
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
        for (ServerPlayer listener : player.level().getServer().getPlayerList().getPlayers()) {
            if (listener.level() != player.level()
                    || !(listener.getVehicle() instanceof CarEntity other)
                    || other.getCarType() != CarType.POLICE || other.getRadioChannel() != channel) {
                continue;
            }
            FriendlyByteBuf out = Net.buf();
            out.writeVarInt(channel);
            out.writeUtf(player.getName().getString());
            out.writeUtf(text);
            out.writeBoolean(location);
            out.writeInt(player.getBlockX());
            out.writeInt(player.getBlockY());
            out.writeInt(player.getBlockZ());
            Net.toClient(listener, RECEIVE, out);
        }
    }

    /** The police laptop's view of the world: vehicles within radar range of the car, and every police unit. */
    private static void answer(ServerPlayer player) {
        if (!(player.getVehicle() instanceof CarEntity car) || car.getCarType() != CarType.POLICE || car.getLaptop().isEmpty()) {
            return;
        }
        net.minecraft.server.level.ServerLevel world = player.level();
        java.util.List<CarEntity> near = world.getEntitiesOfClass(CarEntity.class,
                car.getBoundingBox().inflate(RADAR_RANGE), c -> c != car && c.distanceToSqr(car) < RADAR_RANGE * RADAR_RANGE);
        near.sort(java.util.Comparator.comparingDouble(c -> c.distanceToSqr(car)));
        if (near.size() > 24) {
            near = near.subList(0, 24);
        }
        FriendlyByteBuf out = Net.buf();
        out.writeVarInt(near.size());
        for (CarEntity c : near) {
            out.writeUtf(c.getCarType().id);
            out.writeVarInt(c.getCarType().year(CarSpec.era(c.getSpec())));
            out.writeVarInt(c.getColor());
            out.writeUtf(plate(c));
            out.writeUtf(ownerName(player.level().getServer(), c.getOwner()));
            out.writeUtf(c.getControllingPassenger() != null ? c.getControllingPassenger().getName().getString() : "");
            out.writeVarInt((int) Math.round(Math.abs(c.getMeasuredSpeed()) * 72));
            out.writeVarInt((int) Math.round(c.distanceTo(car)));
            out.writeBoolean(c.isLocked());
        }
        java.util.List<ServerPlayer> units = new java.util.ArrayList<>();
        for (ServerPlayer p : player.level().getServer().getPlayerList().getPlayers()) {
            if (p.level() == world && p.getVehicle() instanceof CarEntity pc && pc.getCarType() == CarType.POLICE) {
                units.add(p);
            }
        }
        out.writeVarInt(units.size());
        for (ServerPlayer p : units) {
            CarEntity pc = (CarEntity) p.getVehicle();
            out.writeUtf(p.getName().getString());
            out.writeVarInt(pc.getRadioChannel());
            out.writeVarInt(pc.getPoliceMode());
            out.writeInt(p.getBlockX());
            out.writeInt(p.getBlockZ());
            out.writeVarInt((int) Math.round(p.distanceTo(player)));
        }
        Net.toClient(player, MDT_DATA, out);
    }

    /** A licence plate made from the car's id: stable for that car, three letters and three digits. */
    public static String plate(CarEntity c) {
        return c.getPlate();
    }

    private static String ownerName(net.minecraft.server.MinecraftServer server, UUID owner) {
        if (owner == null) {
            return "Unregistered";
        }
        ServerPlayer online = server.getPlayerList().getPlayer(owner);
        if (online != null) {
            return online.getName().getString();
        }
        return server.services().nameToIdCache().get(owner).map(net.minecraft.server.players.NameAndId::name).orElse("Unknown");
    }
}
