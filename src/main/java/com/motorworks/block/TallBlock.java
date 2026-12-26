package com.motorworks.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Something several blocks long placed as one item: street lamps, signs and chargers stand up, the boom gate reaches
 * sideways. Part 0 is the foot; breaking any part takes the whole thing down (and only part 0 drops it).
 */
public abstract class TallBlock extends HorizontalFacingBlock {
    @Override
    protected com.mojang.serialization.MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return createCodec(s -> this);
    }

    protected TallBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(part(), 0));
    }

    /** The "part" property (a constant of the class: this is asked for before the constructor runs). */
    protected abstract IntProperty part();

    protected abstract int parts();

    /** Where the parts go from the foot. */
    protected Direction grows(BlockState state) {
        return Direction.UP;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, part());
    }

    public BlockPos foot(BlockPos pos, BlockState state) {
        return pos.offset(grows(state), -state.get(part()));
    }

    /** Which way it faces when placed by someone looking this way. */
    protected Direction facingFor(Direction player) {
        return player.getOpposite();
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState state = getDefaultState().with(FACING, facingFor(ctx.getHorizontalPlayerFacing()));
        for (int i = 1; i < parts(); i++) {
            BlockPos p = ctx.getBlockPos().offset(grows(state), i);
            if (!ctx.getWorld().isInBuildLimit(p) || !ctx.getWorld().getBlockState(p).canReplace(ctx)) {
                return null;
            }
        }
        return state;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        for (int i = 1; i < parts(); i++) {
            world.setBlockState(pos.offset(grows(state), i), state.with(part(), i), Block.NOTIFY_ALL);
        }
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        BlockPos foot = foot(pos, state);
        if (!world.isClient() && !foot.equals(pos) && world.getBlockState(foot).isOf(this)) {
            world.breakBlock(foot, !player.isCreative() && player.canHarvest(state), player);   // the foot has the drop
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        if (!world.getBlockState(pos).isOf(this)) {
            BlockPos foot = foot(pos, state);
            for (int i = 0; i < parts(); i++) {
                BlockPos p = foot.offset(grows(state), i);
                BlockState s = world.getBlockState(p);
                if (!p.equals(pos) && s.isOf(this) && s.get(part()) == i && s.get(FACING) == state.get(FACING)) {
                    world.removeBlock(p, false);
                }
            }
        }
        super.onStateReplaced(state, world, pos, moved);
    }

    /** Changes every part at once. */
    protected void setAll(World world, BlockPos pos, BlockState state, java.util.function.UnaryOperator<BlockState> change) {
        BlockPos foot = foot(pos, state);
        for (int i = 0; i < parts(); i++) {
            BlockPos p = foot.offset(grows(state), i);
            BlockState s = world.getBlockState(p);
            if (s.isOf(this) && s.get(part()) == i) {
                world.setBlockState(p, change.apply(s), Block.NOTIFY_LISTENERS);
            }
        }
    }
}
