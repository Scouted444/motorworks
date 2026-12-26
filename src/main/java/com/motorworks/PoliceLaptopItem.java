package com.motorworks;

import com.motorworks.mc.Data;
import com.motorworks.mc.Ids;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A rugged police laptop. Right-click a police car with it to put it on the stand over the centre console; then open it
 * from the touchscreen's Police tab or with the police radio key. It runs the car's mobile data terminal: dispatch,
 * radar and plate lookup on nearby vehicles, other units, and a map.
 */
public class PoliceLaptopItem extends Item {
    public PoliceLaptopItem(Properties settings) {
        super(settings);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        if (Data.has(stack, "Model")) {
            tooltip.accept(Component.literal("Made from a ").append(Component.translatable(net.minecraft.core.registries.BuiltInRegistries.ITEM
                    .getValue(Ids.parse(Data.of(stack).getStringOr("Model", ""))).getDescriptionId())).withStyle(ChatFormatting.BLUE));
        }
        tooltip.accept(Component.literal("Right-click a police car to mount it").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Dispatch, radar, plate lookup, units, map").withStyle(ChatFormatting.DARK_GRAY));
    }
}
