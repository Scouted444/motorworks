package com.motorworks.fuel;

import com.motorworks.Motorworks;
import net.minecraft.item.ItemStack;

/** Fuel units: litres. Only Fuel (refined from Fossil Fuel) and Blocks of Fuel go into a Fuel Tank. */
public final class Fuel {
    public static final double PER_FUEL = 5.0;
    public static final double PER_BLOCK = 45.0;
    /** A bucket of Gasoline: four Fuel and a bucket, or drawn from a tank. */
    public static final double PER_BUCKET = 20.0;

    public static double litres(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.isOf(Motorworks.FUEL)) {
            return PER_FUEL;
        }
        if (stack.isOf(Motorworks.GASOLINE_BUCKET)) {
            return PER_BUCKET;
        }
        if (stack.isOf(Motorworks.FUEL_BLOCK_ITEM)) {
            return PER_BLOCK;
        }
        return 0;
    }

    public static String format(double litres) {
        return litres >= 100 ? String.valueOf(Math.round(litres)) : String.format(java.util.Locale.ROOT, "%.1f", litres);
    }

    private Fuel() {
    }
}
