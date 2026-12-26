package com.motorworks.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/** Half-height paving with a kerbstone along every side that doesn't carry on as pavement (or meet a wall). */
public class KerbBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.box(0, 0, 0, 16, 8, 16);

    public KerbBlock(Settings settings) {
        super(settings);
        BlockState s = getStateManager().getDefaultState();
        for (Direction d : Direction.Type.HORIZONTAL) {
            s = s.with(LinkedBlock.side(d), false);
        }
        setDefaultState(s);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LinkedBlock.NORTH, LinkedBlock.EAST, LinkedBlock.SOUTH, LinkedBlock.WEST);
    }

    private boolean edge(BlockView world, BlockPos pos, Direction d) {
        BlockState n = world.getBlockState(pos.offset(d));
        return !(n.isOf(this) || n.isOf(ModBlocks.PAVING_SLAB) || n.isSideSolidFullSquare(world, pos.offset(d), d.getOpposite()));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState s = getDefaultState();
        for (Direction d : Direction.Type.HORIZONTAL) {
            s = s.with(LinkedBlock.side(d), edge(ctx.getWorld(), ctx.getBlockPos(), d));
        }
        return s;
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState getStateForNeighborUpdate(BlockState state, net.minecraft.world.WorldView world, net.minecraft.world.tick.ScheduledTickView ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, net.minecraft.util.math.random.Random random) {
        return direction.getAxis().isHorizontal() ? state.with(LinkedBlock.side(direction), edge(world, pos, direction)) : state;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public boolean hasSidedTransparency(BlockState state) {
        return true;
    }
}
