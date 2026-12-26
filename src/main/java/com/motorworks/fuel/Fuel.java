package com.motorworks.fuel;

import com.motorworks.mc.Ids;
import net.minecraft.world.item.ItemStack;
import com.motorworks.Motorworks;

/**
 * Fuel units: litres. Fuel (refined from Fossil Fuel), Blocks of Fuel and gasoline go into tanks, and so do other mods'
 * liquid fuels: the fluid tags motorworks:fuel/strong, regular and weak say which, and how far a litre of each goes.
 */
public final class Fuel {
    public static final double PER_FUEL = 5.0;
    public static final double PER_BLOCK = 45.0;
    /** A bucket of Gasoline: four Fuel and a bucket, or drawn from a tank. */
    public static final double PER_BUCKET = 20.0;

    private static net.minecraft.tags.TagKey<net.minecraft.world.level.material.Fluid> tag(String name) {
        return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.FLUID, Ids.of("motorworks", "fuel/" + name));
    }

    public static final net.minecraft.tags.TagKey<net.minecraft.world.level.material.Fluid> STRONG = tag("strong"), REGULAR = tag("regular"), WEAK = tag("weak");

    /** How good a fuel this fluid is, against gasoline (0 = it won't burn in an engine). */
    @SuppressWarnings("deprecation")
    public static double quality(net.minecraft.world.level.material.Fluid fluid) {
        if (fluid == Motorworks.GASOLINE) {
            return 1.0;
        }
        var kind = fluid.defaultFluidState().typeHolder();
        return kind.is(STRONG) ? 1.5 : kind.is(REGULAR) ? 1.0 : kind.is(WEAK) ? 0.5 : 0.0;
    }

    public static double litres(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.is(Motorworks.FUEL)) {
            return PER_FUEL;
        }
        if (stack.is(Motorworks.GASOLINE_BUCKET)) {
            return PER_BUCKET;
        }
        if (stack.is(Motorworks.FUEL_BLOCK_ITEM)) {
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
