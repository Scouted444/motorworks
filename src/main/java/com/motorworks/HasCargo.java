package com.motorworks;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Vehicles with a load space are inventories, the way chest minecarts are: hoppers load them from above and unload them
 * from below, and so does anything from another mod that works with chest minecarts and boats. Vehicles without one have
 * no slots at all, which everything takes as "nothing to see here".
 */
public interface HasCargo extends Container {
    /** The load space, or null. */
    SimpleContainer hold();

    private Entity self() {
        return (Entity) this;
    }

    @Override
    default int getContainerSize() {
        return hold() == null ? 0 : hold().getContainerSize();
    }

    @Override
    default boolean isEmpty() {
        return hold() == null || hold().isEmpty();
    }

    @Override
    default ItemStack getItem(int slot) {
        return hold() == null ? ItemStack.EMPTY : hold().getItem(slot);
    }

    @Override
    default ItemStack removeItem(int slot, int amount) {
        return hold() == null ? ItemStack.EMPTY : hold().removeItem(slot, amount);
    }

    @Override
    default ItemStack removeItemNoUpdate(int slot) {
        return hold() == null ? ItemStack.EMPTY : hold().removeItemNoUpdate(slot);
    }

    @Override
    default void setItem(int slot, ItemStack stack) {
        if (hold() != null) {
            hold().setItem(slot, stack);
        }
    }

    @Override
    default void setChanged() {
    }

    @Override
    default boolean stillValid(Player player) {
        return !self().isRemoved() && self().distanceToSqr(player) < 64;
    }

    @Override
    default void clearContent() {
        if (hold() != null) {
            hold().clearContent();
        }
    }
}
