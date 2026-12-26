package com.motorworks.fuel;

import com.motorworks.mc.Saves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.motorworks.Motorworks;

/**
 * The fuel held by a Fuel Tank (on its bottom-north-west corner block). Hoppers and players feed it anything that burns
 * in a car, which it turns into litres of fuel; Gas Pumps linked to it with a Fuel Line Tool draw from it.
 */
public class FuelTankBlockEntity extends BlockEntity implements WorldlyContainer, FuelStore {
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
        setChanged();
        if (level != null && !level.isClientSide() && syncCooldown <= 0) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            syncCooldown = 10;
        }
    }

    public static void tick(net.minecraft.world.level.Level world, BlockPos pos, BlockState state, FuelTankBlockEntity be) {
        if (be.syncCooldown > 0 && --be.syncCooldown == 0) {
            world.sendBlockUpdated(pos, state, state, 3);
        }
        int level = be.comparator();
        if (level != be.lastLevel) {                                // comparators on any side of the tank follow the level
            be.lastLevel = level;
            for (int p = 0; p < 8; p++) {
                world.updateNeighbourForOutputSignal(pos.offset(p & 1, p >> 2 & 1, p >> 1 & 1), state.getBlock());
            }
        }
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

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider reg) {
        return saveWithoutMetadata(reg);
    }

    // ------------------------------------------------ hoppers: anything that burns goes in and becomes fuel

    @Override
    public int[] getSlotsForFace(Direction side) {
        return new int[]{0};
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return false;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        double l = Fuel.litres(stack);
        return l > 0 && space() >= l && !stack.is(com.motorworks.Motorworks.GASOLINE_BUCKET);   // hoppers would eat the bucket
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        fill(Fuel.litres(stack) * stack.getCount());
    }

    @Override
    public boolean stillValid(Player player) {
        return false;
    }

    @Override
    public void clearContent() {
    }
}
