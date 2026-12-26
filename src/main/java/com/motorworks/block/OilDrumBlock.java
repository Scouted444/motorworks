package com.motorworks.block;

import com.motorworks.mc.Saves;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import com.motorworks.mc.Data;
import com.motorworks.fuel.Fuel;
import com.motorworks.fuel.FuelStore;
import com.motorworks.fuel.FuelUse;

/** A 200-litre drum. Fill it and empty it by hand, by pipe or by hopper-fed machines; it keeps its fuel when you pick it up. */
public class OilDrumBlock extends FacingBlock implements EntityBlock {
    public static final double CAPACITY = 200;

    public OilDrumBlock(Properties settings) {
        super(settings, Boxes.box(1.5, 0, 1.5, 14.5, 16, 14.5));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (Data.of(stack) != null && world.getBlockEntity(pos) instanceof Entity be) {
            be.setFuel(Data.of(stack).getDoubleOr("Fuel", 0.0));
        }
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader world, BlockPos pos, BlockState state, boolean data) {
        ItemStack s = super.getCloneItemStack(world, pos, state, data);
        if (world.getBlockEntity(pos) instanceof Entity be && be.fuel > 0) {
            Data.putDouble(s, "Fuel", be.fuel);
        }
        return s;
    }

    @Override
    @SuppressWarnings("deprecation")
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            return player.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.BlockItem ? InteractionResult.PASS : InteractionResult.SUCCESS;
        }
        if (!(world.getBlockEntity(pos) instanceof Entity be)) {
            return InteractionResult.PASS;
        }
        String said = FuelUse.hand(world, pos, player, hand, be);
        if (said == null && player.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.BlockItem) {
            return InteractionResult.PASS;
        }
        player.sendOverlayMessage(Component.literal(said != null && !said.isEmpty() ? said : "Fuel drum: " + Fuel.format(be.fuel) + " / " + (int) CAPACITY + " L"));
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction side) {
        return world.getBlockEntity(pos) instanceof Entity be ? be.comparator() : 0;
    }

    public static class Entity extends BlockEntity implements FuelStore {
        private double fuel;

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlocks.DRUM_ENTITY, pos, state);
        }

        @Override
        public double getFuel() {
            return fuel;
        }

        @Override
        public double fuelCapacity() {
            return CAPACITY;
        }

        @Override
        public void setFuel(double litres) {
            fuel = Math.max(0, Math.min(CAPACITY, litres));
            setChanged();                                        // (tells comparators too)
        }

        @Override
        protected void saveAdditional(ValueOutput view) {
            CompoundTag nbt = new CompoundTag();
            super.saveAdditional(view);
            nbt.putDouble("Fuel", fuel);
            Saves.close(view, nbt);
        }

        @Override
        protected void loadAdditional(ValueInput view) {
            CompoundTag nbt = Saves.open(view);
            super.loadAdditional(view);
            fuel = nbt.getDoubleOr("Fuel", 0.0);
        }
    }
}
