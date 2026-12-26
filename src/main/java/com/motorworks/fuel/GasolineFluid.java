package com.motorworks.fuel;

import com.motorworks.Motorworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/** Gasoline: refined fuel as a liquid. It flows a little slower than water and doesn't make infinite pools. */
public class GasolineFluid extends FlowingFluid {
    public GasolineFluid() {
        super(Properties.of().bucketItem(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, com.motorworks.mc.Ids.of("gasoline_bucket")))
                .soundEvent(net.minecraft.sounds.SoundEvents.BUCKET_FILL).explosionResistance(100f));
    }

    @Override
    protected boolean canConvertToSource(net.minecraft.server.level.ServerLevel world) {
        return false;
    }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor world, BlockPos pos, BlockState state) {
        BlockEntity be = state.hasBlockEntity() ? world.getBlockEntity(pos) : null;
        Block.dropResources(state, world, pos, be);
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter world, BlockPos pos, FluidState other, Direction direction) {
        return false;
    }

    @Override
    protected int getSlopeFindDistance(LevelReader world) {
        return 4;
    }

    @Override
    protected int getDropOff(LevelReader world) {
        return 1;
    }

    @Override
    public int getTickDelay(LevelReader world) {
        return 6;
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        return Motorworks.GASOLINE_BLOCK.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }
}
