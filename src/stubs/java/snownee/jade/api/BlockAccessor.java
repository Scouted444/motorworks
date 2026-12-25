package snownee.jade.api;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;

public interface BlockAccessor extends Accessor<BlockHitResult> {
    BlockState getBlockState();

    BlockEntity getBlockEntity();

    BlockPos getPosition();
}
