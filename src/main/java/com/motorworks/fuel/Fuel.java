package com.motorworks.fuel;

import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.item.ItemStack;

/** Fuel units: litres. Anything that burns in a furnace can be turned into fuel in a Fuel Tank. */
public final class Fuel {
    /** Burn time to litres: coal (1600 ticks) makes 16 L, a coal block 160 L, a lava bucket 200 L. */
    public static double litres(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        Integer ticks = FuelRegistry.INSTANCE.get(stack.getItem());
        return ticks == null || ticks <= 0 ? 0 : ticks / 100.0;
    }

    public static String format(double litres) {
        return litres >= 100 ? String.valueOf(Math.round(litres)) : String.format(java.util.Locale.ROOT, "%.1f", litres);
    }

    private Fuel() {
    }
}
