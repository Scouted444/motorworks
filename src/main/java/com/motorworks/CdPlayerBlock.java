package com.motorworks;

import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** CD Player: put a CD or music disc in to play it out loud; right-click again to take it out. */
public class CdPlayerBlock extends BlockWithEntity {
    public CdPlayerBlock(Settings settings) {
        super(settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CdPlayerBlockEntity(pos, state);
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof CdPlayerBlockEntity player1)) {
            return ActionResult.PASS;
        }
        ItemStack held = player.getStackInHand(hand);
        if (player1.slot().isEmpty()) {
            String slot = CdItem.toSlot(held);
            if (slot == null) {
                return ActionResult.PASS;
            }
            if (!world.isClient) {
                player1.setSlot(slot);
                if (!player.getAbilities().creativeMode) {
                    held.decrement(1);
                }
                player.sendMessage(Text.literal("Now playing: " + CdItem.slotTitle(slot)), true);
                world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 0.4f, 1.6f);
            }
            return ActionResult.success(world.isClient);
        }
        if (!world.isClient) {
            eject(world, pos, player1);
        }
        return ActionResult.success(world.isClient);
    }

    private static void eject(World world, BlockPos pos, CdPlayerBlockEntity be) {
        ItemStack stack = CdItem.fromSlot(be.slot());
        be.setSlot("");
        if (!stack.isEmpty()) {
            ItemEntity item = new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, stack);
            item.setToDefaultPickupDelay();
            world.spawnEntity(item);
        }
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof CdPlayerBlockEntity be && !world.isClient) {
            eject(world, pos, be);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? checkType(type, Motorworks.CD_PLAYER_ENTITY, (w, p, s, be) -> CdPlayerBlockEntity.clientTick.accept(be)) : null;
    }
}
