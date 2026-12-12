package com.motorworks;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The road map for one dimension: points (nodes) people have marked along their roads with the Road Surveyor, and
 * the links between them. Saved with the world and sent to every player in the dimension so car navigation can
 * route along it.
 */
public class RoadNetwork extends PersistentState {
    public static final Identifier SYNC_PACKET = new Identifier(Motorworks.MOD_ID, "roads");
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

    public static RoadNetwork get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(RoadNetwork::fromNbt, RoadNetwork::new, KEY);
    }

    /** The node nearest to pos within maxDist blocks, or 0. */
    public int nearest(BlockPos pos, double maxDist) {
        int best = 0;
        double bestD = maxDist * maxDist;
        for (Map.Entry<Integer, BlockPos> e : nodes.entrySet()) {
            double d = e.getValue().getSquaredDistance(pos);
            if (d <= bestD) {
                bestD = d;
                best = e.getKey();
            }
        }
        return best;
    }

    public int add(BlockPos pos) {
        int id = nextId++;
        nodes.put(id, pos.toImmutable());
        markDirty();
        return id;
    }

    public void link(int a, int b) {
        if (a != b && nodes.containsKey(a) && nodes.containsKey(b)) {
            edges.add(edgeKey(a, b));
            markDirty();
        }
    }

    public void remove(int id) {
        nodes.remove(id);
        edges.removeIf(k -> edgeA(k) == id || edgeB(k) == id);
        markDirty();
    }

    // ------------------------------------------------------------------ save / load

    public static RoadNetwork fromNbt(NbtCompound nbt) {
        RoadNetwork net = new RoadNetwork();
        net.nextId = Math.max(1, nbt.getInt("NextId"));
        NbtList list = nbt.getList("Nodes", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound n = list.getCompound(i);
            int id = n.getInt("Id");
            net.nodes.put(id, new BlockPos(n.getInt("X"), n.getInt("Y"), n.getInt("Z")));
            net.nextId = Math.max(net.nextId, id + 1);
        }
        for (long k : nbt.getLongArray("Edges")) {
            if (net.nodes.containsKey(edgeA(k)) && net.nodes.containsKey(edgeB(k))) {
                net.edges.add(k);
            }
        }
        return net;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        nbt.putInt("NextId", nextId);
        NbtList list = new NbtList();
        for (Map.Entry<Integer, BlockPos> e : nodes.entrySet()) {
            NbtCompound n = new NbtCompound();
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

    private PacketByteBuf encode() {
        PacketByteBuf buf = PacketByteBufs.create();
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

    public void sendTo(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player, SYNC_PACKET, encode());
    }

    /** Sends this dimension's road map to everyone in it. */
    public void syncAll(ServerWorld world) {
        for (ServerPlayerEntity player : world.getPlayers()) {
            sendTo(player);
        }
    }

    public static void syncTo(ServerPlayerEntity player) {
        get(player.getServerWorld()).sendTo(player);
    }
}
