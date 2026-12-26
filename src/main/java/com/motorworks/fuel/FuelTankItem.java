package com.motorworks.fuel;

import com.motorworks.mc.Data;
import net.minecraft.block.Block;
import net.minecraft.client.item.TooltipContext;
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
        return Data.of(stack) != null ? Data.of(stack).getDouble("Fuel") : 0.0;
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("A big 2x2x2 fuel tank: " + Fuel.format(fuel(stack)) + " / " + (int) FuelTankBlockEntity.CAPACITY + " L")
                .formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Fill it with Fuel or Blocks of Fuel").formatted(Formatting.DARK_GRAY));
        tooltip.add(Text.literal("Connect it to gas pumps with a Fuel Line Tool").formatted(Formatting.DARK_GRAY));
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
