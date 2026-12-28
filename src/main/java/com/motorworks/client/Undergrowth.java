package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.TrailerEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.SugarCaneBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Grass and flowers under a car don't grow up through its floor. Plants inside a vehicle's footprint are taken out of
 * this player's view of the world while it stands over them, and put back when it moves off. The server never hears
 * about it, so nothing is really broken.
 */
public final class Undergrowth {
    private Undergrowth() {
    }

    /** Far enough that you can't see into the cabin any more. */
    private static final double RANGE = 48;
    /** How far from the middle of its block a tuft can lean, blocks. */
    private static final double REACH = 0.45;
    /** Tell the renderer, but don't let the neighbours react: the other half of a tall plant must not pop off. */
    private static final int QUIET = 2 | 16 | 32;

    private static final Map<BlockPos, BlockState> HIDDEN = new HashMap<>();
    private static ClientWorld world;

    public static void tick(MinecraftClient mc) {
        if (mc.world != world) {
            HIDDEN.clear();                                     // the old world is gone, and its plants with it
            world = mc.world;
        }
        if (world == null || mc.player == null) {
            return;
        }
        Set<BlockPos> covered = new HashSet<>();
        for (Entity e : world.getEntities()) {
            if (e.squaredDistanceTo(mc.player) > RANGE * RANGE) {
                continue;
            }
            if (e instanceof CarEntity car && !car.getCarType().isBike() && !car.getCarType().isBoat()) {
                cover(car, car.getCarType().extent(), covered);
            } else if (e instanceof TrailerEntity t) {
                cover(t, new float[]{t.type.halfWidth, t.type.rearZ, t.type.frontZ, t.type.height}, covered);
            }
        }
        for (Iterator<Map.Entry<BlockPos, BlockState>> it = HIDDEN.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, BlockState> h = it.next();
            if (!covered.contains(h.getKey())) {
                it.remove();
                if (world.getBlockState(h.getKey()) == bare(h.getValue())) {
                    world.setBlockState(h.getKey(), h.getValue(), QUIET);
                }
            }
        }
        for (BlockPos p : covered) {
            BlockState st = world.getBlockState(p);
            if (plant(st)) {
                HIDDEN.put(p, st);
                world.setBlockState(p, bare(st), QUIET);
            }
        }
    }

    /** The server says what's really here now, so there's nothing of ours to put back. */
    public static void serverSaid(BlockPos p) {
        if (!HIDDEN.isEmpty()) {
            HIDDEN.remove(p);
        }
    }

    private static boolean plant(BlockState st) {
        return st.getBlock() instanceof PlantBlock || st.getBlock() instanceof SugarCaneBlock;
    }

    /** What's left without the plant: air, or the water it stood in. */
    private static BlockState bare(BlockState plant) {
        return plant.getFluidState().getBlockState();
    }

    /** Adds the blocks a plant could poke through the body from, a little ahead of a car on the move. */
    private static void cover(Entity e, float[] ext, Set<BlockPos> out) {
        double r = Math.toRadians(e.getYaw()), c = Math.cos(r), s = Math.sin(r);
        Vec3d v = new Vec3d(e.getX() - e.lastX, 0, e.getZ() - e.lastZ);
        double ahead = (-v.x * s + v.z * c) * 2;
        double w = ext[0] + REACH, back = ext[1] - REACH + Math.min(0, ahead), front = ext[2] + REACH + Math.max(0, ahead);
        double far = Math.max(front, -back) + w;
        int y0 = MathHelper.floor(e.getY() + 0.1), y1 = MathHelper.floor(e.getY() + ext[3] - 0.1);
        for (int x = MathHelper.floor(e.getX() - far); x <= e.getX() + far; x++) {
            for (int z = MathHelper.floor(e.getZ() - far); z <= e.getZ() + far; z++) {
                double dx = x + 0.5 - e.getX(), dz = z + 0.5 - e.getZ(), lx = dx * c + dz * s, lz = -dx * s + dz * c;
                if (Math.abs(lx) > w || lz < back || lz > front) {
                    continue;
                }
                for (int y = y0; y <= y1; y++) {
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
    }
}
