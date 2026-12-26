package com.motorworks.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Something several blocks long placed as one item: street lamps, signs and chargers stand up, the boom gate reaches
 * sideways. Part 0 is the foot; breaking any part takes the whole thing down (and only part 0 drops it).
 */
public abstract class TallBlock extends HorizontalDirectionalBlock {
    protected TallBlock(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(part(), 0));
    }

    /** The "part" property (a constant of the class: this is asked for before the constructor runs). */
    protected abstract IntegerProperty part();

    protected abstract int parts();

    /** Where the parts go from the foot. */
    protected Direction grows(BlockState state) {
        return Direction.UP;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, part());
    }

    public BlockPos foot(BlockPos pos, BlockState state) {
        return pos.relative(grows(state), -state.getValue(part()));
    }

    /** Which way it faces when placed by someone looking this way. */
    protected Direction facingFor(Direction player) {
        return player.getOpposite();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState state = defaultBlockState().setValue(FACING, facingFor(ctx.getHorizontalDirection()));
        for (int i = 1; i < parts(); i++) {
            BlockPos p = ctx.getClickedPos().relative(grows(state), i);
            if (!ctx.getLevel().isInWorldBounds(p) || !ctx.getLevel().getBlockState(p).canBeReplaced(ctx)) {
                return null;
            }
        }
        return state;
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        for (int i = 1; i < parts(); i++) {
            world.setBlock(pos.relative(grows(state), i), state.setValue(part(), i), Block.UPDATE_ALL);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        BlockPos foot = foot(pos, state);
        if (!world.isClientSide() && !foot.equals(pos) && world.getBlockState(foot).is(this)) {
            world.destroyBlock(foot, !player.isCreative() && player.hasCorrectToolForDrops(state), player);   // the foot has the drop
        }
        return super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        if (!world.getBlockState(pos).is(this)) {
            BlockPos foot = foot(pos, state);
            for (int i = 0; i < parts(); i++) {
                BlockPos p = foot.relative(grows(state), i);
                BlockState s = world.getBlockState(p);
                if (!p.equals(pos) && s.is(this) && s.getValue(part()) == i && s.getValue(FACING) == state.getValue(FACING)) {
                    world.removeBlock(p, false);
                }
            }
        }
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    /** Changes every part at once. */
    protected void setAll(Level world, BlockPos pos, BlockState state, java.util.function.UnaryOperator<BlockState> change) {
        BlockPos foot = foot(pos, state);
        for (int i = 0; i < parts(); i++) {
            BlockPos p = foot.relative(grows(state), i);
            BlockState s = world.getBlockState(p);
            if (s.is(this) && s.getValue(part()) == i) {
                world.setBlock(p, change.apply(s), Block.UPDATE_CLIENTS);
            }
        }
    }
}
