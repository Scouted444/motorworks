package com.motorworks.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** Tyres, stacked up to four high. Good to land on, and good to crash into. */
public class TyreStackBlock extends Block {
    public static final IntProperty TYRES = IntProperty.of("tyres", 1, 4);
    private static final VoxelShape[] SHAPES = new VoxelShape[5];

    static {
        for (int i = 1; i <= 4; i++) {
            SHAPES[i] = Shapes.box(1, 0, 1, 15, i * 4, 15);
        }
    }

    public TyreStackBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(TYRES, 1));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(TYRES);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState there = ctx.getWorld().getBlockState(ctx.getBlockPos());
        return there.isOf(this) ? there.with(TYRES, Math.min(4, there.get(TYRES) + 1)) : getDefaultState();
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canReplace(BlockState state, ItemPlacementContext ctx) {
        return !ctx.shouldCancelInteraction() && ctx.getStack().isOf(asItem()) && state.get(TYRES) < 4 || super.canReplace(state, ctx);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES[state.get(TYRES)];
    }

    @Override
    public void onLandedUpon(World world, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        super.onLandedUpon(world, state, pos, entity, fallDistance * 0.4);
    }
}
