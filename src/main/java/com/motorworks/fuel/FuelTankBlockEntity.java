package com.motorworks.fuel;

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
 * in a furnace, which it turns into litres of fuel; Gas Pumps linked to it with a Fuel Line Tool draw from it.
 */
public class FuelTankBlockEntity extends BlockEntity implements SidedInventory {
    public static final double CAPACITY = 2000;
    private double fuel;
    private int syncCooldown;

    public FuelTankBlockEntity(BlockPos pos, BlockState state) {
        super(Motorworks.FUEL_TANK_ENTITY, pos, state);
    }

    public double getFuel() {
        return fuel;
    }

    public double space() {
        return CAPACITY - fuel;
    }

    /** Adds fuel; returns how much fitted. */
    public double fill(double litres) {
        double add = Math.max(0, Math.min(litres, space()));
        fuel += add;
        changed();
        return add;
    }

    /** Takes up to {@code litres}; returns how much it gave. */
    public double drain(double litres) {
        double take = Math.max(0, Math.min(litres, fuel));
        fuel -= take;
        changed();
        return take;
    }

    public void setFuel(double litres) {
        fuel = Math.max(0, Math.min(CAPACITY, litres));
        changed();
    }

    private void changed() {
        markDirty();
        if (world != null && !world.isClient && syncCooldown <= 0) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 3);
            syncCooldown = 10;
        }
    }

    public static void tick(net.minecraft.world.World world, BlockPos pos, BlockState state, FuelTankBlockEntity be) {
        if (be.syncCooldown > 0 && --be.syncCooldown == 0) {
            world.updateListeners(pos, state, state, 3);
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putDouble("Fuel", fuel);
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        fuel = nbt.getDouble("Fuel");
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() {
        return createNbt();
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
