package com.motorworks.client;

import com.motorworks.CarEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Car GPS. You set a destination on the touchscreen; it routes along the roads mapped with the Road Surveyor (A* over
 * the road graph, from the road point nearest you to the one nearest the destination), drops points as you pass them,
 * re-routes when you leave the route, and shows the next instruction on the HUD. With no mapped roads nearby it
 * simply points straight at the destination.
 */
@Environment(EnvType.CLIENT)
public final class Navigator {
    private static Vec3d destination;
    private static final List<Integer> route = new ArrayList<>();
    private static int rerouteCooldown;
    private static Vec3d home;

    private Navigator() {
    }

    public static boolean active() {
        return destination != null;
    }

    public static Vec3d destination() {
        return destination;
    }

    public static List<Integer> route() {
        return route;
    }

    public static Vec3d home() {
        return home;
    }

    public static void setHome(Vec3d pos) {
        home = pos;
    }

    public static void navigateTo(double x, double z) {
        destination = new Vec3d(x, 0, z);
        reroute();
    }

    public static void clear() {
        destination = null;
        route.clear();
    }

    static void onRoadsChanged() {
        if (destination != null) {
            reroute();
        }
    }

    private static void reroute() {
        route.clear();
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null || destination == null) {
            return;
        }
        int start = ClientRoads.nearest(p.getX(), p.getZ(), 48);
        int goal = ClientRoads.nearest(destination.x, destination.z, 64);
        if (start == 0 || goal == 0) {
            return;                                  // no roads: straight-line guidance
        }
        route.addAll(astar(start, goal));
        rerouteCooldown = 40;
    }

    private static double dist(int a, int b) {
        BlockPos pa = ClientRoads.NODES.get(a), pb = ClientRoads.NODES.get(b);
        return Math.sqrt(pa.getSquaredDistance(pb));
    }

    private static List<Integer> astar(int start, int goal) {
        Map<Integer, Double> g = new HashMap<>();
        Map<Integer, Integer> from = new HashMap<>();
        PriorityQueue<double[]> open = new PriorityQueue<>((x, y) -> Double.compare(x[0], y[0]));
        g.put(start, 0.0);
        open.add(new double[]{dist(start, goal), start});
        while (!open.isEmpty()) {
            int cur = (int) open.poll()[1];
            if (cur == goal) {
                List<Integer> path = new ArrayList<>();
                for (Integer n = goal; n != null; n = from.get(n)) {
                    path.add(n);
                }
                Collections.reverse(path);
                return path;
            }
            for (int next : ClientRoads.LINKS.getOrDefault(cur, List.of())) {
                double ng = g.get(cur) + dist(cur, next);
                if (ng < g.getOrDefault(next, Double.MAX_VALUE)) {
                    g.put(next, ng);
                    from.put(next, cur);
                    open.add(new double[]{ng + dist(next, goal), next});
                }
            }
        }
        return List.of();                              // goal not reachable by road
    }

    /** Called every client tick. */
    static void tick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        if (destination == null || p == null) {
            return;
        }
        if (rerouteCooldown > 0) {
            rerouteCooldown--;
        }
        double dx = destination.x - p.getX(), dz = destination.z - p.getZ();
        if (dx * dx + dz * dz < 8 * 8) {
            p.sendMessage(Text.literal("You have arrived"), true);
            clear();
            return;
        }
        // pass route points as you reach them (or overtake them)
        while (!route.isEmpty()) {
            BlockPos n = ClientRoads.NODES.get(route.get(0));
            if (n == null) {
                route.clear();
                break;
            }
            double ndx = n.getX() + 0.5 - p.getX(), ndz = n.getZ() + 0.5 - p.getZ();
            boolean reached = ndx * ndx + ndz * ndz < 6 * 6;
            boolean passed = false;
            if (!reached && route.size() > 1) {
                BlockPos n1 = ClientRoads.NODES.get(route.get(1));
                if (n1 != null) {
                    double sx = n1.getX() - n.getX(), sz = n1.getZ() - n.getZ();
                    passed = (-ndx) * sx + (-ndz) * sz > 0 && ndx * ndx + ndz * ndz < 20 * 20;
                }
            }
            if (reached || passed) {
                route.remove(0);
            } else {
                break;
            }
        }
        // off the route: find a new one
        if (!route.isEmpty() && rerouteCooldown == 0) {
            BlockPos n = ClientRoads.NODES.get(route.get(0));
            if (n != null && n.getSquaredDistance(p.getBlockPos()) > 40 * 40) {
                reroute();
            }
        }
        if (route.isEmpty() && rerouteCooldown == 0 && ClientRoads.nearest(p.getX(), p.getZ(), 24) != 0) {
            reroute();
        }
    }

    /** Compact instruction for the dash display (pixel font): {"<" / ">" / "^", distance}. */
    static String[] shortInstruction() {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null || destination == null) {
            return new String[]{"", ""};
        }
        String[] full = instruction(p);
        String a = full[0].equals("\u2190") ? "<" : full[0].equals("\u2192") ? ">" : full[0].equals("\u2193") ? "V" : "^";
        String t = full[1];
        int dot = t.indexOf(" \u00b7");
        String head = dot > 0 ? t.substring(0, dot) : t;
        String dist = head.replaceAll("^[^0-9]*", "");
        return new String[]{a, dist.isEmpty() ? "GO" : dist};
    }

    /** Next instruction: {arrow, text}. */
    private static String[] instruction(ClientPlayerEntity p) {
        double total = 0;
        Vec3d at = p.getEntityPos();
        for (int id : route) {
            BlockPos n = ClientRoads.NODES.get(id);
            if (n == null) {
                continue;
            }
            Vec3d v = Vec3d.ofBottomCenter(n);
            total += Math.hypot(v.x - at.x, v.z - at.z);
            at = v;
        }
        total += Math.hypot(destination.x - at.x, destination.z - at.z);
        String left = distance(total) + " to go";

        if (route.isEmpty()) {
            float bearing = bearing(p, destination.x, destination.z);
            return new String[]{arrow(bearing), "Head to destination \u00b7 " + left};
        }
        BlockPos n0 = ClientRoads.NODES.get(route.get(0));
        double d0 = Math.hypot(n0.getX() + 0.5 - p.getX(), n0.getZ() + 0.5 - p.getZ());
        if (route.size() >= 2) {
            BlockPos n1 = ClientRoads.NODES.get(route.get(1));
            double inX = n0.getX() - p.getX(), inZ = n0.getZ() - p.getZ();
            double outX = n1.getX() - n0.getX(), outZ = n1.getZ() - n0.getZ();
            double turn = Math.toDegrees(Math.atan2(inX * outZ - inZ * outX, inX * outX + inZ * outZ));
            // Minecraft's x/z are mirrored compared with maths axes: positive turn here is a right turn
            if (turn > 35) {
                return new String[]{"\u2192", "Turn right in " + distance(d0) + " \u00b7 " + left};
            } else if (turn < -35) {
                return new String[]{"\u2190", "Turn left in " + distance(d0) + " \u00b7 " + left};
            }
        }
        return new String[]{arrow(bearing(p, n0.getX() + 0.5, n0.getZ() + 0.5)), "Continue " + distance(d0) + " \u00b7 " + left};
    }

    private static float bearing(ClientPlayerEntity p, double x, double z) {
        Vec3d look = p.getVehicle() != null ? Vec3d.fromPolar(0, p.getVehicle().getYaw()) : p.getRotationVector();
        double want = Math.toDegrees(Math.atan2(-(x - p.getX()), z - p.getZ()));
        double have = Math.toDegrees(Math.atan2(-look.x, look.z));
        return MathHelper.wrapDegrees((float) (want - have));
    }

    private static String arrow(float bearing) {
        if (Math.abs(bearing) < 25) return "\u2191";
        if (Math.abs(bearing) > 135) return "\u2193";
        return bearing > 0 ? "\u2192" : "\u2190";   // yaw grows clockwise: positive = to your right
    }

    static String distance(double blocks) {
        return blocks >= 1000 ? String.format("%.1f km", blocks / 1000.0) : Math.round(blocks) + " m";
    }

    /** Turn-by-turn panel at the top of the screen while you drive a car with a route set. */
    static void renderHud(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity p = client.player;
        if (destination == null || p == null || !(p.getVehicle() instanceof CarEntity)) {
            return;
        }
        String[] ins = instruction(p);
        int w = Math.max(160, client.textRenderer.getWidth(ins[1]) + 40);
        int x = (ctx.getScaledWindowWidth() - w) / 2, y = 6;
        ctx.fill(x, y, x + w, y + 26, 0xC0101820);
        ctx.fill(x, y, x + 26, y + 26, 0xFF2A7FFF);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x + 7, y + 5);
        ctx.getMatrices().scale(2f, 2f);
        ctx.drawText(client.textRenderer, ins[0], 0, 0, 0xFFFFFFFF, false);
        ctx.getMatrices().popMatrix();
        ctx.drawText(client.textRenderer, ins[1], x + 32, y + 9, 0xFFFFFFFF, false);
    }
}
