package com.motorworks.block;

import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

/** Block shapes that turn with the block. Everything is drawn and measured facing north. */
final class Shapes {
    private Shapes() {
    }

    static VoxelShape box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return VoxelShapes.cuboid(x0 / 16, y0 / 16, z0 / 16, x1 / 16, y1 / 16, z1 / 16);
    }

    /** The four turns of a north-facing shape, indexed by Direction.getHorizontalQuarterTurns(). */
    static VoxelShape[] turns(VoxelShape north) {
        VoxelShape[] out = new VoxelShape[4];
        VoxelShape s = north;
        Direction d = Direction.NORTH;
        for (int i = 0; i < 4; i++) {
            out[d.getHorizontalQuarterTurns()] = s;
            VoxelShape[] next = {VoxelShapes.empty()};
            s.forEachBox((x0, y0, z0, x1, y1, z1) -> next[0] = VoxelShapes.union(next[0], VoxelShapes.cuboid(1 - z1, y0, x0, 1 - z0, y1, x1)));
            s = next[0];
            d = d.rotateYClockwise();
        }
        return out;
    }
}
