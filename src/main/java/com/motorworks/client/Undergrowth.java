package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.TrailerEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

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
    private static ClientLevel world;

    public static void tick(Minecraft mc) {
        if (mc.level != world) {
            HIDDEN.clear();                                     // the old world is gone, and its plants with it
            world = mc.level;
        }
        if (world == null || mc.player == null) {
            return;
        }
        Set<BlockPos> covered = new HashSet<>();
        for (Entity e : world.entitiesForRendering()) {
            if (e.distanceToSqr(mc.player) > RANGE * RANGE) {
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
                    world.setBlock(h.getKey(), h.getValue(), QUIET);
                }
            }
        }
        for (BlockPos p : covered) {
            BlockState st = world.getBlockState(p);
            if (plant(st)) {
                HIDDEN.put(p, st);
                world.setBlock(p, bare(st), QUIET);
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
        return st.getBlock() instanceof VegetationBlock || st.getBlock() instanceof SugarCaneBlock;
    }

    /** What's left without the plant: air, or the water it stood in. */
    private static BlockState bare(BlockState plant) {
        return plant.getFluidState().createLegacyBlock();
    }

    /** Adds the blocks a plant could poke through the body from, a little ahead of a car on the move. */
    private static void cover(Entity e, float[] ext, Set<BlockPos> out) {
        double r = Math.toRadians(e.getYRot()), c = Math.cos(r), s = Math.sin(r);
        Vec3 v = new Vec3(e.getX() - e.xo, 0, e.getZ() - e.zo);
        double ahead = (-v.x * s + v.z * c) * 2;
        double w = ext[0] + REACH, back = ext[1] - REACH + Math.min(0, ahead), front = ext[2] + REACH + Math.max(0, ahead);
        double far = Math.max(front, -back) + w;
        int y0 = Mth.floor(e.getY() + 0.1), y1 = Mth.floor(e.getY() + ext[3] - 0.1);
        for (int x = Mth.floor(e.getX() - far); x <= e.getX() + far; x++) {
            for (int z = Mth.floor(e.getZ() - far); z <= e.getZ() + far; z++) {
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
