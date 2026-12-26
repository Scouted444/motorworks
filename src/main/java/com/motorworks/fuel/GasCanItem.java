package com.motorworks.fuel;

import net.minecraft.item.tooltip.TooltipType;
import com.motorworks.mc.Data;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.List;

/**
 * A 20-litre jerry can. Fill it at a pump, pour it into a car (right-click the car) or into a Fuel Tank. For when you
 * run dry miles from a pump.
 */
public class GasCanItem extends Item {
    public static final double CAPACITY = 20;

    public GasCanItem(Settings settings) {
        super(settings);
    }

    public static double fuel(ItemStack stack) {
        return Data.of(stack) != null ? Data.of(stack).getDouble("Fuel", 0.0) : 0;
    }

    public static void setFuel(ItemStack stack, double litres) {
        Data.putDouble(stack, "Fuel", MathHelper.clamp(litres, 0, CAPACITY));
    }

    @Override
    public boolean isItemBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getItemBarStep(ItemStack stack) {
        return (int) Math.round(13 * fuel(stack) / CAPACITY);
    }

    @Override
    public int getItemBarColor(ItemStack stack) {
        return 0xE8A33C;
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent shown, java.util.function.Consumer<Text> tooltip, TooltipType tip) {
        tooltip.accept(Text.literal(Fuel.format(fuel(stack)) + " / " + (int) CAPACITY + " L of fuel").formatted(Formatting.GOLD));
        tooltip.accept(Text.literal("Fill it at a pump; right-click a car to pour it in").formatted(Formatting.GRAY));
    }
}
