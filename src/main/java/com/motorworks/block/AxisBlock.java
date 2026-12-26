package com.motorworks.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

/** Low things that lie across the road or along the ceiling: speed bumps, wheel stops, cat's eyes, workshop lights. */
public class AxisBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = Properties.HORIZONTAL_AXIS;
    private final VoxelShape x, z;
    /** Which way it needs something solid: down for the road, up for the ceiling. */
    private final Direction rests;

    public AxisBlock(Settings settings, VoxelShape alongX, Direction rests) {
        super(settings);
        this.x = alongX;
        this.z = Shapes.turns(alongX)[Direction.EAST.getHorizontalQuarterTurns()];
        this.rests = rests;
        setDefaultState(getStateManager().getDefaultState().with(AXIS, Direction.Axis.X));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        // lies across the way you're looking
        return getDefaultState().with(AXIS, ctx.getHorizontalPlayerFacing().rotateYClockwise().getAxis());
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        BlockPos p = pos.offset(rests);
        return !world.getBlockState(p).getCollisionShape(world, p).getFace(rests.getOpposite()).isEmpty();
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState getStateForNeighborUpdate(BlockState state, net.minecraft.world.WorldView world, net.minecraft.world.tick.ScheduledTickView ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, net.minecraft.util.math.random.Random random) {
        return direction == rests && !state.canPlaceAt(world, pos) ? Blocks.AIR.getDefaultState() : state;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(AXIS) == Direction.Axis.X ? x : z;
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return rotation == net.minecraft.util.BlockRotation.CLOCKWISE_90 || rotation == net.minecraft.util.BlockRotation.COUNTERCLOCKWISE_90
                ? state.with(AXIS, state.get(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
    }

    /** The workshop light: on unless a redstone signal says otherwise. */
    public static class Light extends AxisBlock {
        public static final BooleanProperty LIT = Properties.LIT;

        public Light(Settings settings, VoxelShape alongX) {
            super(settings, alongX, Direction.UP);
            setDefaultState(getDefaultState().with(LIT, true));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(LIT);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            return super.getPlacementState(ctx).with(LIT, !ctx.getWorld().isReceivingRedstonePower(ctx.getBlockPos()));
        }

        @Override
        @SuppressWarnings("deprecation")
        public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation from, boolean notify) {
            boolean lit = !world.isReceivingRedstonePower(pos);
            if (!world.isClient() && lit != state.get(LIT)) {
                world.setBlockState(pos, state.with(LIT, lit), Block.NOTIFY_LISTENERS);
            }
        }
    }
}
