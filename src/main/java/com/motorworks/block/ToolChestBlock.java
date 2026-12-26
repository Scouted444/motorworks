package com.motorworks.block;

import net.minecraft.storage.WriteView;
import net.minecraft.storage.ReadView;
import com.motorworks.mc.Saves;
import net.minecraft.registry.RegistryWrapper;
import com.motorworks.mc.Data;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A red roll cab: 27 slots, and an ordinary inventory as far as hoppers, pipes and storage networks are concerned. */
public class ToolChestBlock extends FacingBlock implements BlockEntityProvider {
    public ToolChestBlock(Settings settings) {
        super(settings, Shapes.box(0.5, 0, 2, 15.5, 16, 15));
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private ActionResult use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!world.isClient() && world.getBlockEntity(pos) instanceof NamedScreenHandlerFactory f) {
            player.openHandledScreen(f);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (Data.named(stack) && world.getBlockEntity(pos) instanceof Entity be) {
            be.readComponents(stack);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        if (!world.getBlockState(pos).isOf(this) && world.getBlockEntity(pos) instanceof Inventory inv) {
            ItemScatterer.spawn(world, pos, inv);
            world.updateComparators(pos, this);
        }
        super.onStateReplaced(state, world, pos, moved);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getComparatorOutput(BlockState state, World world, BlockPos pos, net.minecraft.util.math.Direction side) {
        return ScreenHandler.calculateComparatorOutput(world.getBlockEntity(pos));
    }

    public static class Entity extends LootableContainerBlockEntity {
        private DefaultedList<ItemStack> items = DefaultedList.ofSize(27, ItemStack.EMPTY);

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlocks.TOOL_CHEST_ENTITY, pos, state);
        }

        @Override
        protected Text getContainerName() {
            return Text.translatable("container.motorworks.tool_chest");
        }

        @Override
        protected ScreenHandler createScreenHandler(int syncId, PlayerInventory inv) {
            return GenericContainerScreenHandler.createGeneric9x3(syncId, inv, this);
        }

        @Override
        protected DefaultedList<ItemStack> getHeldStacks() {
            return items;
        }

        @Override
        protected void setHeldStacks(DefaultedList<ItemStack> list) {
            items = list;
        }

        @Override
        public int size() {
            return 27;
        }

        @Override
        public void onOpen(net.minecraft.entity.ContainerUser user) {
            drawer(user.asLivingEntity(), 1.3f);
        }

        @Override
        public void onClose(net.minecraft.entity.ContainerUser user) {
            drawer(user.asLivingEntity(), 1.0f);
        }

        private void drawer(net.minecraft.entity.LivingEntity player, float pitch) {
            if (world != null && !world.isClient() && !player.isSpectator()) {
                world.playSound(null, pos, pitch > 1.1f ? SoundEvents.BLOCK_BARREL_OPEN : SoundEvents.BLOCK_BARREL_CLOSE, SoundCategory.BLOCKS, 0.4f, pitch);
            }
        }

        @Override
        protected void writeData(WriteView view) {
            NbtCompound nbt = new NbtCompound();
            super.writeData(view);
            if (!writeLootTable(view)) {
                Inventories.writeData(view, items);
            }
            Saves.close(view, nbt);
        }

        @Override
        protected void readData(ReadView view) {
            NbtCompound nbt = Saves.open(view);
            super.readData(view);
            items = DefaultedList.ofSize(size(), ItemStack.EMPTY);
            if (!readLootTable(view)) {
                Inventories.readData(view, items);
            }
        }
    }
}
