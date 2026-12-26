package com.motorworks;

import net.minecraft.item.tooltip.TooltipType;
import com.motorworks.mc.Data;
import com.motorworks.mc.Ids;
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
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent shown, java.util.function.Consumer<Text> tooltip, TooltipType tip) {
        if (Data.has(stack, "Model")) {
            tooltip.accept(Text.literal("Made from a ").append(Text.translatable(net.minecraft.registry.Registries.ITEM
                    .get(Ids.parse(Data.of(stack).getString("Model", ""))).getTranslationKey())).formatted(Formatting.BLUE));
        }
        tooltip.accept(Text.literal("Right-click a police car to mount it").formatted(Formatting.GRAY));
        tooltip.accept(Text.literal("Dispatch, radar, plate lookup, units, map").formatted(Formatting.DARK_GRAY));
    }
}
