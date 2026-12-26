package com.motorworks.mc;

import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.DataComponentTypes;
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
        NbtComponent c = stack.get(DataComponentTypes.CUSTOM_DATA);
        return c == null ? null : c.copyNbt();
    }

    public static boolean has(ItemStack stack, String key) {
        NbtCompound n = of(stack);
        return n != null && n.contains(key);
    }

    public static void putInt(ItemStack stack, String key, int v) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, n -> n.putInt(key, v));
    }

    public static void putLong(ItemStack stack, String key, long v) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, n -> n.putLong(key, v));
    }

    public static void putFloat(ItemStack stack, String key, float v) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, n -> n.putFloat(key, v));
    }

    public static void putDouble(ItemStack stack, String key, double v) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, n -> n.putDouble(key, v));
    }

    public static void putString(ItemStack stack, String key, String v) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, n -> n.putString(key, v));
    }

    public static void putUuid(ItemStack stack, String key, UUID v) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, n -> n.put(key, net.minecraft.util.Uuids.INT_STREAM_CODEC, v));
    }

    public static void putBoolean(ItemStack stack, String key, boolean v) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, n -> n.putBoolean(key, v));
    }

    public static UUID uuid(ItemStack stack, String key) {
        NbtCompound n = of(stack);
        return n == null ? null : n.get(key, net.minecraft.util.Uuids.INT_STREAM_CODEC).orElse(null);
    }

    public static void remove(ItemStack stack, String key) {
        if (has(stack, key)) {
            NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, n -> n.remove(key));
        }
    }

    public static void name(ItemStack stack, Text name) {
        stack.set(DataComponentTypes.CUSTOM_NAME, name);
    }

    public static boolean named(ItemStack stack) {
        return stack.contains(DataComponentTypes.CUSTOM_NAME);
    }
}
