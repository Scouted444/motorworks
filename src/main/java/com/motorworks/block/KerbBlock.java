package com.motorworks.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Half-height paving with a kerbstone along every side that doesn't carry on as pavement (or meet a wall). */
public class KerbBlock extends Block {
    private static final VoxelShape SHAPE = Boxes.box(0, 0, 0, 16, 8, 16);

    public KerbBlock(Properties settings) {
        super(settings);
        BlockState s = getStateDefinition().any();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            s = s.setValue(LinkedBlock.side(d), false);
        }
        registerDefaultState(s);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LinkedBlock.NORTH, LinkedBlock.EAST, LinkedBlock.SOUTH, LinkedBlock.WEST);
    }

    private boolean edge(BlockGetter world, BlockPos pos, Direction d) {
        BlockState n = world.getBlockState(pos.relative(d));
        return !(n.is(this) || n.is(ModBlocks.PAVING_SLAB) || n.isFaceSturdy(world, pos.relative(d), d.getOpposite()));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            s = s.setValue(LinkedBlock.side(d), edge(ctx.getLevel(), ctx.getClickedPos(), d));
        }
        return s;
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader world, net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, net.minecraft.util.RandomSource random) {
        return direction.getAxis().isHorizontal() ? state.setValue(LinkedBlock.side(direction), edge(world, pos, direction)) : state;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }
}
