package com.motorworks.fuel;

import net.minecraft.storage.WriteView;
import net.minecraft.storage.ReadView;
import com.motorworks.mc.Saves;
import net.minecraft.registry.RegistryWrapper;
import com.motorworks.Motorworks;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * The fuel held by a Fuel Tank (on its bottom-north-west corner block). Hoppers and players feed it anything that burns
 * in a car, which it turns into litres of fuel; Gas Pumps linked to it with a Fuel Line Tool draw from it.
 */
public class FuelTankBlockEntity extends BlockEntity implements SidedInventory, FuelStore {
    public static final double CAPACITY = 2000;
    private double fuel;
    private int syncCooldown, lastLevel = -1;

    public FuelTankBlockEntity(BlockPos pos, BlockState state) {
        super(Motorworks.FUEL_TANK_ENTITY, pos, state);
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
        changed();
    }

    private void changed() {
        markDirty();
        if (world != null && !world.isClient() && syncCooldown <= 0) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 3);
            syncCooldown = 10;
        }
    }

    public static void tick(net.minecraft.world.World world, BlockPos pos, BlockState state, FuelTankBlockEntity be) {
        if (be.syncCooldown > 0 && --be.syncCooldown == 0) {
            world.updateListeners(pos, state, state, 3);
        }
        int level = be.comparator();
        if (level != be.lastLevel) {                                // comparators on any side of the tank follow the level
            be.lastLevel = level;
            for (int p = 0; p < 8; p++) {
                world.updateComparators(pos.add(p & 1, p >> 2 & 1, p >> 1 & 1), state.getBlock());
            }
        }
    }

    @Override
    protected void writeData(WriteView view) {
        NbtCompound nbt = new NbtCompound();
        super.writeData(view);
        nbt.putDouble("Fuel", fuel);
        Saves.close(view, nbt);
    }

    @Override
    protected void readData(ReadView view) {
        NbtCompound nbt = Saves.open(view);
        super.readData(view);
        fuel = nbt.getDouble("Fuel", 0.0);
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup reg) {
        return createNbt(reg);
    }

    // ------------------------------------------------ hoppers: anything that burns goes in and becomes fuel

    @Override
    public int[] getAvailableSlots(Direction side) {
        return new int[]{0};
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack, Direction dir) {
        return isValid(slot, stack);
    }

    @Override
    public boolean canExtract(int slot, ItemStack stack, Direction dir) {
        return false;
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        double l = Fuel.litres(stack);
        return l > 0 && space() >= l && !stack.isOf(com.motorworks.Motorworks.GASOLINE_BUCKET);   // hoppers would eat the bucket
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return true;
    }

    @Override
    public ItemStack getStack(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeStack(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        fill(Fuel.litres(stack) * stack.getCount());
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return false;
    }

    @Override
    public void clear() {
    }
}
