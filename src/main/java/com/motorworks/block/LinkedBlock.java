package com.motorworks.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Barriers and guard rails: they join up with their neighbours, and a lone or end piece stays a straight length. */
public class LinkedBlock extends Block {
    public static final BooleanProperty NORTH = PipeBlock.NORTH, EAST = PipeBlock.EAST, SOUTH = PipeBlock.SOUTH, WEST = PipeBlock.WEST;
    private final VoxelShape[] outline = new VoxelShape[16], solid = new VoxelShape[16];

    public LinkedBlock(Properties settings, double halfWidth, double height) {
        super(settings);
        VoxelShape[] arm = Boxes.turns(Boxes.box(8 - halfWidth, 0, 0, 8 + halfWidth, height, 8));
        VoxelShape[] tall = Boxes.turns(Boxes.box(8 - halfWidth, 0, 0, 8 + halfWidth, 24, 8));     // like a fence: nothing drives (or jumps) over it
        for (int i = 0; i < 16; i++) {
            VoxelShape a = Boxes.box(8 - halfWidth, 0, 8 - halfWidth, 8 + halfWidth, height, 8 + halfWidth);
            VoxelShape b = Boxes.box(8 - halfWidth, 0, 8 - halfWidth, 8 + halfWidth, 24, 8 + halfWidth);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if ((i & 1 << d.get2DDataValue()) != 0) {
                    a = Shapes.or(a, arm[d.get2DDataValue()]);
                    b = Shapes.or(b, tall[d.get2DDataValue()]);
                }
            }
            outline[i] = a;
            solid[i] = b;
        }
        registerDefaultState(getStateDefinition().any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false));
    }

    static BooleanProperty side(Direction d) {
        return PipeBlock.PROPERTY_BY_DIRECTION.get(d);
    }

    private static int bits(BlockState s) {
        int b = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            b |= s.getValue(side(d)) ? 1 << d.get2DDataValue() : 0;
        }
        return b;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST);
    }

    private BlockState link(BlockState state, BlockGetter world, BlockPos pos, Direction along) {
        int n = 0;
        Direction only = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            boolean on = world.getBlockState(pos.relative(d)).is(this);
            state = state.setValue(side(d), on);
            if (on) {
                n++;
                only = d;
            }
        }
        if (n <= 1) {                                           // a straight length
            Direction d = n == 1 ? only : along;
            state = state.setValue(side(d), true).setValue(side(d.getOpposite()), true);
        }
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return link(defaultBlockState(), ctx.getLevel(), ctx.getClickedPos(), ctx.getHorizontalDirection().getClockWise());
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader world, net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, net.minecraft.util.RandomSource random) {
        return direction.getAxis().isHorizontal() ? link(state, world, pos, state.getValue(NORTH) || state.getValue(SOUTH) ? Direction.NORTH : Direction.EAST) : state;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return outline[bits(state)];
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return solid[bits(state)];
    }
}
