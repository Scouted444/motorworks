package com.motorworks;

import com.motorworks.mc.Data;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A pair of number plates. Right-click to stamp them (text and style), then right-click a car to fit them; you get the
 * car's old plates back. Blank plates keep the car's registration and only change the style.
 */
public class LicensePlateItem extends Item {
    /** Client: opens the plate stamping screen for the plates in this hand. */
    public static java.util.function.Consumer<InteractionHand> openEditor;

    public LicensePlateItem(Properties settings) {
        super(settings);
    }

    public static ItemStack create(String text, int style) {
        ItemStack s = new ItemStack(Motorworks.LICENSE_PLATE);
        set(s, text, style);
        return s;
    }

    public static void set(ItemStack s, String text, int style) {
        Data.putString(s, "Plate", CarEntity.cleanPlate(text));
        Data.putInt(s, "Style", Math.floorMod(style, CarEntity.PLATE_STYLES.length));
    }

    public static String text(ItemStack s) {
        return Data.of(s) != null ? Data.of(s).getStringOr("Plate", "") : "";
    }

    public static int style(ItemStack s) {
        return Data.of(s) != null ? Math.floorMod(Data.of(s).getIntOr("Style", 0), CarEntity.PLATE_STYLES.length) : 0;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        if (world.isClientSide() && openEditor != null) {
            openEditor.accept(hand);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public Component getName(ItemStack stack) {
        String t = text(stack);
        return t.isEmpty() ? super.getName(stack) : Component.translatable(getDescriptionId()).append(": " + t);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        tooltip.accept(Component.literal(CarEntity.PLATE_STYLES[style(stack)] + " style" + (text(stack).isEmpty() ? ", blank" : ""))
                .withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Right-click to stamp, right-click a car to fit").withStyle(ChatFormatting.DARK_GRAY));
    }
}
