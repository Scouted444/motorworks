package com.motorworks.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Tyres, stacked up to four high. Good to land on, and good to crash into. */
public class TyreStackBlock extends Block {
    public static final IntegerProperty TYRES = IntegerProperty.create("tyres", 1, 4);
    private static final VoxelShape[] SHAPES = new VoxelShape[5];

    static {
        for (int i = 1; i <= 4; i++) {
            SHAPES[i] = Boxes.box(1, 0, 1, 15, i * 4, 15);
        }
    }

    public TyreStackBlock(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(TYRES, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TYRES);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState there = ctx.getLevel().getBlockState(ctx.getClickedPos());
        return there.is(this) ? there.setValue(TYRES, Math.min(4, there.getValue(TYRES) + 1)) : defaultBlockState();
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canBeReplaced(BlockState state, BlockPlaceContext ctx) {
        return !ctx.isSecondaryUseActive() && ctx.getItemInHand().is(asItem()) && state.getValue(TYRES) < 4 || super.canBeReplaced(state, ctx);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(TYRES)];
    }

    @Override
    public void fallOn(Level world, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        super.fallOn(world, state, pos, entity, fallDistance * 0.4);
    }
}
