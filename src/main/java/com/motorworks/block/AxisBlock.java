package com.motorworks.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Low things that lie across the road or along the ceiling: speed bumps, wheel stops, cat's eyes, workshop lights. */
public class AxisBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private final VoxelShape x, z;
    /** Which way it needs something solid: down for the road, up for the ceiling. */
    private final Direction rests;

    public AxisBlock(Properties settings, VoxelShape alongX, Direction rests) {
        super(settings);
        this.x = alongX;
        this.z = Boxes.turns(alongX)[Direction.EAST.get2DDataValue()];
        this.rests = rests;
        registerDefaultState(getStateDefinition().any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        // lies across the way you're looking
        return defaultBlockState().setValue(AXIS, ctx.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        BlockPos p = pos.relative(rests);
        return !world.getBlockState(p).getCollisionShape(world, p).getFaceShape(rests.getOpposite()).isEmpty();
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader world, net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, net.minecraft.util.RandomSource random) {
        return direction == rests && !state.canSurvive(world, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? x : z;
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return rotation == net.minecraft.world.level.block.Rotation.CLOCKWISE_90 || rotation == net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90
                ? state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
    }

    /** The workshop light: on unless a redstone signal says otherwise. */
    public static class Light extends AxisBlock {
        public static final BooleanProperty LIT = BlockStateProperties.LIT;

        public Light(Properties settings, VoxelShape alongX) {
            super(settings, alongX, Direction.UP);
            registerDefaultState(defaultBlockState().setValue(LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(LIT);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return super.getStateForPlacement(ctx).setValue(LIT, !ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
        }

        @Override
        @SuppressWarnings("deprecation")
        public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation from, boolean notify) {
            boolean lit = !world.hasNeighborSignal(pos);
            if (!world.isClientSide() && lit != state.getValue(LIT)) {
                world.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
            }
        }
    }
}
