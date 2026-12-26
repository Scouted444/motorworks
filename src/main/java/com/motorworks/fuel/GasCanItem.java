package com.motorworks.fuel;

import com.motorworks.mc.Data;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A 20-litre jerry can. Fill it at a pump, pour it into a car (right-click the car) or into a Fuel Tank. For when you
 * run dry miles from a pump.
 */
public class GasCanItem extends Item {
    public static final double CAPACITY = 20;

    public GasCanItem(Properties settings) {
        super(settings);
    }

    public static double fuel(ItemStack stack) {
        return Data.of(stack) != null ? Data.of(stack).getDoubleOr("Fuel", 0.0) : 0;
    }

    public static void setFuel(ItemStack stack, double litres) {
        Data.putDouble(stack, "Fuel", Math.clamp(litres, 0, CAPACITY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13 * fuel(stack) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xE8A33C;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        tooltip.accept(Component.literal(Fuel.format(fuel(stack)) + " / " + (int) CAPACITY + " L of fuel").withStyle(ChatFormatting.GOLD));
        tooltip.accept(Component.literal("Fill it at a pump; right-click a car to pour it in").withStyle(ChatFormatting.GRAY));
    }
}
