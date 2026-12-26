package com.motorworks;

import com.motorworks.mc.Net;
import com.motorworks.mc.Ids;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The road map for one dimension: points (nodes) people have marked along their roads with the Road Surveyor, and
 * the links between them. Saved with the world and sent to every player in the dimension so car navigation can
 * route along it.
 */
public class RoadNetwork extends SavedData {
    public static final Identifier SYNC_PACKET = Ids.of("roads");
    private static final String KEY = "motorworks_roads";

    public final Map<Integer, BlockPos> nodes = new HashMap<>();
    public final Set<Long> edges = new HashSet<>();
    private int nextId = 1;

    public static long edgeKey(int a, int b) {
        int lo = Math.min(a, b), hi = Math.max(a, b);
        return ((long) lo << 32) | (hi & 0xffffffffL);
    }

    public static int edgeA(long key) {
        return (int) (key >> 32);
    }

    public static int edgeB(long key) {
        return (int) key;
    }

    private static final net.minecraft.world.level.saveddata.SavedDataType<RoadNetwork> TYPE = new net.minecraft.world.level.saveddata.SavedDataType<>(com.motorworks.mc.Ids.of("roads"), RoadNetwork::new,
            CompoundTag.CODEC.xmap(RoadNetwork::fromNbt, RoadNetwork::toNbt), null);

    public static RoadNetwork get(ServerLevel world) {
        return world.getDataStorage().computeIfAbsent(TYPE);
    }

    /** The node nearest to pos within maxDist blocks, or 0. */
    public int nearest(BlockPos pos, double maxDist) {
        int best = 0;
        double bestD = maxDist * maxDist;
        for (Map.Entry<Integer, BlockPos> e : nodes.entrySet()) {
            double d = e.getValue().distSqr(pos);
            if (d <= bestD) {
                bestD = d;
                best = e.getKey();
            }
        }
        return best;
    }

    public int add(BlockPos pos) {
        int id = nextId++;
        nodes.put(id, pos.immutable());
        setDirty();
        return id;
    }

    public void link(int a, int b) {
        if (a != b && nodes.containsKey(a) && nodes.containsKey(b)) {
            edges.add(edgeKey(a, b));
            setDirty();
        }
    }

    public void remove(int id) {
        nodes.remove(id);
        edges.removeIf(k -> edgeA(k) == id || edgeB(k) == id);
        setDirty();
    }

    // ------------------------------------------------------------------ save / load

    public static RoadNetwork fromNbt(CompoundTag nbt) {
        RoadNetwork net = new RoadNetwork();
        net.nextId = Math.max(1, nbt.getIntOr("NextId", 0));
        ListTag list = nbt.getListOrEmpty("Nodes");
        for (int i = 0; i < list.size(); i++) {
            CompoundTag n = list.getCompoundOrEmpty(i);
            int id = n.getIntOr("Id", 0);
            net.nodes.put(id, new BlockPos(n.getIntOr("X", 0), n.getIntOr("Y", 0), n.getIntOr("Z", 0)));
            net.nextId = Math.max(net.nextId, id + 1);
        }
        for (long k : nbt.getLongArray("Edges").orElse(new long[0])) {
            if (net.nodes.containsKey(edgeA(k)) && net.nodes.containsKey(edgeB(k))) {
                net.edges.add(k);
            }
        }
        return net;
    }

    private CompoundTag toNbt() {
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("NextId", nextId);
        ListTag list = new ListTag();
        for (Map.Entry<Integer, BlockPos> e : nodes.entrySet()) {
            CompoundTag n = new CompoundTag();
            n.putInt("Id", e.getKey());
            n.putInt("X", e.getValue().getX());
            n.putInt("Y", e.getValue().getY());
            n.putInt("Z", e.getValue().getZ());
            list.add(n);
        }
        nbt.put("Nodes", list);
        nbt.putLongArray("Edges", edges.stream().mapToLong(Long::longValue).toArray());
        return nbt;
    }

    // ------------------------------------------------------------------ sync

    private FriendlyByteBuf encode() {
        FriendlyByteBuf buf = Net.buf();
        buf.writeVarInt(nodes.size());
        for (Map.Entry<Integer, BlockPos> e : nodes.entrySet()) {
            buf.writeVarInt(e.getKey());
            buf.writeBlockPos(e.getValue());
        }
        buf.writeVarInt(edges.size());
        for (long k : edges) {
            buf.writeLong(k);
        }
        return buf;
    }

    public void sendTo(ServerPlayer player) {
        Net.toClient(player, SYNC_PACKET, encode());
    }

    /** Sends this dimension's road map to everyone in it. */
    public void syncAll(ServerLevel world) {
        for (ServerPlayer player : world.players()) {
            sendTo(player);
        }
    }

    public static void syncTo(ServerPlayer player) {
        get(player.level()).sendTo(player);
    }
}
