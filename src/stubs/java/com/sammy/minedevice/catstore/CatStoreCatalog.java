package com.sammy.minedevice.catstore;

import net.minecraft.item.ItemStack;

/** Stub (MineDevice). */
public final class CatStoreCatalog {
    public static void register(Entry entry) {
    }

    public static boolean isInstalled(ItemStack phone, String id) {
        return false;
    }

    public record Entry(String id, String developer, String version, int sizeKb, Category category, int accent) {
    }

    public enum Category {
        UTILITIES, LIFESTYLE, PRODUCTIVITY, GAMES
    }
}
