package com.motorworks.mc;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;

import java.util.UUID;

/** What an item carries (its colour, fuel, plate...). Read through {@link #of}, write only through the put methods. */
public final class Data {
    private Data() {
    }

    /** The item's data, or null if it has none. For reading only. */
    public static NbtCompound of(ItemStack stack) {
        return stack.getNbt();
    }

    public static boolean has(ItemStack stack, String key) {
        NbtCompound n = of(stack);
        return n != null && n.contains(key);
    }

    public static void putInt(ItemStack stack, String key, int v) {
        stack.getOrCreateNbt().putInt(key, v);
    }

    public static void putLong(ItemStack stack, String key, long v) {
        stack.getOrCreateNbt().putLong(key, v);
    }

    public static void putFloat(ItemStack stack, String key, float v) {
        stack.getOrCreateNbt().putFloat(key, v);
    }

    public static void putDouble(ItemStack stack, String key, double v) {
        stack.getOrCreateNbt().putDouble(key, v);
    }

    public static void putString(ItemStack stack, String key, String v) {
        stack.getOrCreateNbt().putString(key, v);
    }

    public static void putUuid(ItemStack stack, String key, UUID v) {
        stack.getOrCreateNbt().putUuid(key, v);
    }

    public static void putBoolean(ItemStack stack, String key, boolean v) {
        stack.getOrCreateNbt().putBoolean(key, v);
    }

    public static UUID uuid(ItemStack stack, String key) {
        NbtCompound n = of(stack);
        return n != null && n.containsUuid(key) ? n.getUuid(key) : null;
    }

    public static void remove(ItemStack stack, String key) {
        if (stack.getNbt() != null) {
            stack.getNbt().remove(key);
        }
    }

    public static void name(ItemStack stack, Text name) {
        stack.setCustomName(name);
    }

    public static boolean named(ItemStack stack) {
        return stack.hasCustomName();
    }
}
