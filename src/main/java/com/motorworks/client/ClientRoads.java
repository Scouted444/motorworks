package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The client's copy of the current dimension's road map (sent by the server whenever it changes). */
@Environment(EnvType.CLIENT)
public final class ClientRoads {
    public static final Map<Integer, BlockPos> NODES = new HashMap<>();
    public static final Map<Integer, List<Integer>> LINKS = new HashMap<>();
    public static final List<long[]> EDGES = new ArrayList<>();   // {a, b}
    public static int version;

    private ClientRoads() {
    }

    public static synchronized void apply(Map<Integer, BlockPos> nodes, List<long[]> edges) {
        NODES.clear();
        NODES.putAll(nodes);
        EDGES.clear();
        LINKS.clear();
        for (long[] edge : edges) {
            int a = (int) edge[0], b = (int) edge[1];
            if (NODES.containsKey(a) && NODES.containsKey(b)) {
                EDGES.add(edge);
                LINKS.computeIfAbsent(a, k -> new ArrayList<>()).add(b);
                LINKS.computeIfAbsent(b, k -> new ArrayList<>()).add(a);
            }
        }
        version++;
        Navigator.onRoadsChanged();
    }

    /** Nearest node to (x, z) within maxDist horizontally, or 0. */
    public static int nearest(double x, double z, double maxDist) {
        int best = 0;
        double bestD = maxDist * maxDist;
        for (Map.Entry<Integer, BlockPos> e : NODES.entrySet()) {
            double dx = e.getValue().getX() + 0.5 - x, dz = e.getValue().getZ() + 0.5 - z;
            double d = dx * dx + dz * dz;
            if (d < bestD) {
                bestD = d;
                best = e.getKey();
            }
        }
        return best;
    }
}
