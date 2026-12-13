package com.motorworks;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;

/**
 * A rugged police laptop. Right-click a police car with it to put it on the stand over the centre console; then open it
 * from the touchscreen's Police tab or with the police radio key. It runs the car's mobile data terminal: dispatch,
 * radar and plate lookup on nearby vehicles, other units, and a map.
 */
public class PoliceLaptopItem extends Item {
    public PoliceLaptopItem(Settings settings) {
        super(settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        if (stack.getNbt() != null && stack.getNbt().contains("Model")) {
            tooltip.add(Text.literal("Made from a ").append(Text.translatable(net.minecraft.registry.Registries.ITEM
                    .get(new net.minecraft.util.Identifier(stack.getNbt().getString("Model"))).getTranslationKey())).formatted(Formatting.BLUE));
        }
        tooltip.add(Text.literal("Right-click a police car to mount it").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Dispatch, radar, plate lookup, units, map").formatted(Formatting.DARK_GRAY));
    }
}
