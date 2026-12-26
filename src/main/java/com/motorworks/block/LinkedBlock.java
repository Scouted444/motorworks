package com.motorworks.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ConnectingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/** Barriers and guard rails: they join up with their neighbours, and a lone or end piece stays a straight length. */
public class LinkedBlock extends Block {
    public static final BooleanProperty NORTH = ConnectingBlock.NORTH, EAST = ConnectingBlock.EAST, SOUTH = ConnectingBlock.SOUTH, WEST = ConnectingBlock.WEST;
    private final VoxelShape[] outline = new VoxelShape[16], solid = new VoxelShape[16];

    public LinkedBlock(Settings settings, double halfWidth, double height) {
        super(settings);
        VoxelShape[] arm = Shapes.turns(Shapes.box(8 - halfWidth, 0, 0, 8 + halfWidth, height, 8));
        VoxelShape[] tall = Shapes.turns(Shapes.box(8 - halfWidth, 0, 0, 8 + halfWidth, 24, 8));     // like a fence: nothing drives (or jumps) over it
        for (int i = 0; i < 16; i++) {
            VoxelShape a = Shapes.box(8 - halfWidth, 0, 8 - halfWidth, 8 + halfWidth, height, 8 + halfWidth);
            VoxelShape b = Shapes.box(8 - halfWidth, 0, 8 - halfWidth, 8 + halfWidth, 24, 8 + halfWidth);
            for (Direction d : Direction.Type.HORIZONTAL) {
                if ((i & 1 << d.getHorizontalQuarterTurns()) != 0) {
                    a = VoxelShapes.union(a, arm[d.getHorizontalQuarterTurns()]);
                    b = VoxelShapes.union(b, tall[d.getHorizontalQuarterTurns()]);
                }
            }
            outline[i] = a;
            solid[i] = b;
        }
        setDefaultState(getStateManager().getDefaultState().with(NORTH, false).with(EAST, false).with(SOUTH, false).with(WEST, false));
    }

    static BooleanProperty side(Direction d) {
        return ConnectingBlock.FACING_PROPERTIES.get(d);
    }

    private static int bits(BlockState s) {
        int b = 0;
        for (Direction d : Direction.Type.HORIZONTAL) {
            b |= s.get(side(d)) ? 1 << d.getHorizontalQuarterTurns() : 0;
        }
        return b;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST);
    }

    private BlockState link(BlockState state, BlockView world, BlockPos pos, Direction along) {
        int n = 0;
        Direction only = null;
        for (Direction d : Direction.Type.HORIZONTAL) {
            boolean on = world.getBlockState(pos.offset(d)).isOf(this);
            state = state.with(side(d), on);
            if (on) {
                n++;
                only = d;
            }
        }
        if (n <= 1) {                                           // a straight length
            Direction d = n == 1 ? only : along;
            state = state.with(side(d), true).with(side(d.getOpposite()), true);
        }
        return state;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return link(getDefaultState(), ctx.getWorld(), ctx.getBlockPos(), ctx.getHorizontalPlayerFacing().rotateYClockwise());
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState getStateForNeighborUpdate(BlockState state, net.minecraft.world.WorldView world, net.minecraft.world.tick.ScheduledTickView ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, net.minecraft.util.math.random.Random random) {
        return direction.getAxis().isHorizontal() ? link(state, world, pos, state.get(NORTH) || state.get(SOUTH) ? Direction.NORTH : Direction.EAST) : state;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return outline[bits(state)];
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return solid[bits(state)];
    }
}
