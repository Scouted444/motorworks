package com.motorworks.block;

import com.motorworks.mc.Saves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import com.motorworks.mc.Data;

/** A red roll cab: 27 slots, and an ordinary inventory as far as hoppers, pipes and storage networks are concerned. */
public class ToolChestBlock extends FacingBlock implements EntityBlock {
    public ToolChestBlock(Properties settings) {
        super(settings, Boxes.box(0.5, 0, 2, 15.5, 16, 15));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof MenuProvider f) {
            player.openMenu(f);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (Data.named(stack) && world.getBlockEntity(pos) instanceof Entity be) {
            be.applyComponentsFromItemStack(stack);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        if (!world.getBlockState(pos).is(this) && world.getBlockEntity(pos) instanceof Container inv) {
            Containers.dropContents(world, pos, inv);
            world.updateNeighbourForOutputSignal(pos, this);
        }
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction side) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(world.getBlockEntity(pos));
    }

    public static class Entity extends RandomizableContainerBlockEntity {
        private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlocks.TOOL_CHEST_ENTITY, pos, state);
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("container.motorworks.tool_chest");
        }

        @Override
        protected AbstractContainerMenu createMenu(int syncId, Inventory inv) {
            return ChestMenu.threeRows(syncId, inv, this);
        }

        @Override
        protected NonNullList<ItemStack> getItems() {
            return items;
        }

        @Override
        protected void setItems(NonNullList<ItemStack> list) {
            items = list;
        }

        @Override
        public int getContainerSize() {
            return 27;
        }

        @Override
        public void startOpen(net.minecraft.world.entity.ContainerUser user) {
            drawer(user.getLivingEntity(), 1.3f);
        }

        @Override
        public void stopOpen(net.minecraft.world.entity.ContainerUser user) {
            drawer(user.getLivingEntity(), 1.0f);
        }

        private void drawer(net.minecraft.world.entity.LivingEntity player, float pitch) {
            if (level != null && !level.isClientSide() && !player.isSpectator()) {
                level.playSound(null, worldPosition, pitch > 1.1f ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.4f, pitch);
            }
        }

        @Override
        protected void saveAdditional(ValueOutput view) {
            CompoundTag nbt = new CompoundTag();
            super.saveAdditional(view);
            if (!trySaveLootTable(view)) {
                ContainerHelper.saveAllItems(view, items);
            }
            Saves.close(view, nbt);
        }

        @Override
        protected void loadAdditional(ValueInput view) {
            CompoundTag nbt = Saves.open(view);
            super.loadAdditional(view);
            items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
            if (!tryLoadLootTable(view)) {
                ContainerHelper.loadAllItems(view, items);
            }
        }
    }
}
