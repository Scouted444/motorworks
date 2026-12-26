package com.motorworks.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** A steel bollard that stops cars, and sinks into the ground while it has a redstone signal. */
public class BollardBlock extends Block {
    public static final BooleanProperty LOWERED = BooleanProperty.of("lowered");
    private static final VoxelShape UP = Shapes.box(4.6, 0, 4.6, 11.4, 14, 11.4), SOLID = Shapes.box(4.6, 0, 4.6, 11.4, 24, 11.4), DOWN = Shapes.box(4.6, 0, 4.6, 11.4, 1.2, 11.4);

    public BollardBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(LOWERED, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LOWERED);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(LOWERED, ctx.getWorld().isReceivingRedstonePower(ctx.getBlockPos()));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation from, boolean notify) {
        boolean down = world.isReceivingRedstonePower(pos);
        if (!world.isClient() && down != state.get(LOWERED)) {
            world.setBlockState(pos, state.with(LOWERED, down), Block.NOTIFY_ALL);
            world.playSound(null, pos, down ? SoundEvents.BLOCK_PISTON_CONTRACT : SoundEvents.BLOCK_PISTON_EXTEND, SoundCategory.BLOCKS, 0.4f, 1.3f);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(LOWERED) ? DOWN : UP;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(LOWERED) ? DOWN : SOLID;
    }
}
