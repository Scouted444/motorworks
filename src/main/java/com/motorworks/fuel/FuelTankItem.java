package com.motorworks.fuel;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import com.motorworks.mc.Data;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;

/** The Fuel Tank item: remembers how much fuel was in it when it was picked up. */
public class FuelTankItem extends BlockItem {
    public FuelTankItem(Block block, Settings settings) {
        super(block, settings);
    }

    private static double fuel(ItemStack stack) {
        return Data.of(stack) != null ? Data.of(stack).getDouble("Fuel", 0.0) : 0.0;
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent shown, java.util.function.Consumer<Text> tooltip, TooltipType tip) {
        tooltip.accept(Text.literal("A big 2x2x2 fuel tank: " + Fuel.format(fuel(stack)) + " / " + (int) FuelTankBlockEntity.CAPACITY + " L")
                .formatted(Formatting.GRAY));
        tooltip.accept(Text.literal("Fill it with Fuel or Blocks of Fuel").formatted(Formatting.DARK_GRAY));
        tooltip.accept(Text.literal("Connect it to gas pumps with a Fuel Line Tool").formatted(Formatting.DARK_GRAY));
    }

    @Override
    public boolean isItemBarVisible(ItemStack stack) {
        return fuel(stack) > 0;
    }

    @Override
    public int getItemBarStep(ItemStack stack) {
        return (int) Math.round(13.0 * fuel(stack) / FuelTankBlockEntity.CAPACITY);
    }

    @Override
    public int getItemBarColor(ItemStack stack) {
        return 0xE8A33C;
    }
}
