package com.motorworks.block;

import com.motorworks.mc.Uses;
import net.minecraft.util.ItemActionResult;
import net.minecraft.registry.RegistryWrapper;
import com.motorworks.mc.Data;
import com.motorworks.fuel.Fuel;
import com.motorworks.fuel.FuelStore;
import com.motorworks.fuel.FuelUse;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import net.minecraft.world.World;

/** A 200-litre drum. Fill it and empty it by hand, by pipe or by hopper-fed machines; it keeps its fuel when you pick it up. */
public class OilDrumBlock extends FacingBlock implements BlockEntityProvider {
    public static final double CAPACITY = 200;

    public OilDrumBlock(Settings settings) {
        super(settings, Shapes.box(1.5, 0, 1.5, 14.5, 16, 14.5));
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (Data.of(stack) != null && world.getBlockEntity(pos) instanceof Entity be) {
            be.setFuel(Data.of(stack).getDouble("Fuel"));
        }
    }

    @Override
    public ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state) {
        ItemStack s = super.getPickStack(world, pos, state);
        if (world.getBlockEntity(pos) instanceof Entity be && be.fuel > 0) {
            Data.putDouble(s, "Fuel", be.fuel);
        }
        return s;
    }

    @Override
    @SuppressWarnings("deprecation")
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        return Uses.result(use(state, world, pos, player, hand, hit));
    }

    private ActionResult use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return player.getStackInHand(hand).getItem() instanceof net.minecraft.item.BlockItem ? ActionResult.PASS : ActionResult.SUCCESS;
        }
        if (!(world.getBlockEntity(pos) instanceof Entity be)) {
            return ActionResult.PASS;
        }
        String said = FuelUse.hand(world, pos, player, hand, be);
        if (said == null && player.getStackInHand(hand).getItem() instanceof net.minecraft.item.BlockItem) {
            return ActionResult.PASS;
        }
        player.sendMessage(Text.literal(said != null && !said.isEmpty() ? said : "Fuel drum: " + Fuel.format(be.fuel) + " / " + (int) CAPACITY + " L"), true);
        return ActionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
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
            markDirty();                                        // (tells comparators too)
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup reg) {
            super.writeNbt(nbt, reg);
            nbt.putDouble("Fuel", fuel);
        }

        @Override
        public void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup reg) {
            super.readNbt(nbt, reg);
            fuel = nbt.getDouble("Fuel");
        }
    }
}
