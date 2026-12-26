package com.motorworks.fuel;

import com.motorworks.mc.Data;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** The Fuel Tank item: remembers how much fuel was in it when it was picked up. */
public class FuelTankItem extends BlockItem {
    public FuelTankItem(Block block, Properties settings) {
        super(block, settings);
    }

    private static double fuel(ItemStack stack) {
        return Data.of(stack) != null ? Data.of(stack).getDoubleOr("Fuel", 0.0) : 0.0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        tooltip.accept(Component.literal("A big 2x2x2 fuel tank: " + Fuel.format(fuel(stack)) + " / " + (int) FuelTankBlockEntity.CAPACITY + " L")
                .withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Fill it with Fuel or Blocks of Fuel").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.literal("Connect it to gas pumps with a Fuel Line Tool").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return fuel(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13.0 * fuel(stack) / FuelTankBlockEntity.CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xE8A33C;
    }
}
