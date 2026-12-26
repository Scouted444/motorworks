package com.motorworks.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A steel bollard that stops cars, and sinks into the ground while it has a redstone signal. */
public class BollardBlock extends Block {
    public static final BooleanProperty LOWERED = BooleanProperty.create("lowered");
    private static final VoxelShape UP = Boxes.box(4.6, 0, 4.6, 11.4, 14, 11.4), SOLID = Boxes.box(4.6, 0, 4.6, 11.4, 24, 11.4), DOWN = Boxes.box(4.6, 0, 4.6, 11.4, 1.2, 11.4);

    public BollardBlock(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(LOWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(LOWERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation from, boolean notify) {
        boolean down = world.hasNeighborSignal(pos);
        if (!world.isClientSide() && down != state.getValue(LOWERED)) {
            world.setBlock(pos, state.setValue(LOWERED, down), Block.UPDATE_ALL);
            world.playSound(null, pos, down ? SoundEvents.PISTON_CONTRACT : SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.4f, 1.3f);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return state.getValue(LOWERED) ? DOWN : UP;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return state.getValue(LOWERED) ? DOWN : SOLID;
    }
}
