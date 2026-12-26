package snownee.jade.api;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;

public interface BlockAccessor extends Accessor<BlockHitResult> {
    BlockState getBlockState();

    BlockEntity getBlockEntity();

    BlockPos getPosition();
}
