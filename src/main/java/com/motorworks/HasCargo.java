package com.motorworks;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;

/**
 * Vehicles with a load space are inventories, the way chest minecarts are: hoppers load them from above and unload them
 * from below, and so does anything from another mod that works with chest minecarts and boats. Vehicles without one have
 * no slots at all, which everything takes as "nothing to see here".
 */
public interface HasCargo extends Inventory {
    /** The load space, or null. */
    SimpleInventory hold();

    private Entity self() {
        return (Entity) this;
    }

    @Override
    default int size() {
        return hold() == null ? 0 : hold().size();
    }

    @Override
    default boolean isEmpty() {
        return hold() == null || hold().isEmpty();
    }

    @Override
    default ItemStack getStack(int slot) {
        return hold() == null ? ItemStack.EMPTY : hold().getStack(slot);
    }

    @Override
    default ItemStack removeStack(int slot, int amount) {
        return hold() == null ? ItemStack.EMPTY : hold().removeStack(slot, amount);
    }

    @Override
    default ItemStack removeStack(int slot) {
        return hold() == null ? ItemStack.EMPTY : hold().removeStack(slot);
    }

    @Override
    default void setStack(int slot, ItemStack stack) {
        if (hold() != null) {
            hold().setStack(slot, stack);
        }
    }

    @Override
    default void markDirty() {
    }

    @Override
    default boolean canPlayerUse(PlayerEntity player) {
        return !self().isRemoved() && self().squaredDistanceTo(player) < 64;
    }

    @Override
    default void clear() {
        if (hold() != null) {
            hold().clear();
        }
    }
}
