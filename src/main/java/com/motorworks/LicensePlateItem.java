package com.motorworks;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/**
 * A pair of number plates. Right-click to stamp them (text and style), then right-click a car to fit them; you get the
 * car's old plates back. Blank plates keep the car's registration and only change the style.
 */
public class LicensePlateItem extends Item {
    /** Client: opens the plate stamping screen for the plates in this hand. */
    public static java.util.function.Consumer<Hand> openEditor;

    public LicensePlateItem(Settings settings) {
        super(settings);
    }

    public static ItemStack create(String text, int style) {
        ItemStack s = new ItemStack(Motorworks.LICENSE_PLATE);
        set(s, text, style);
        return s;
    }

    public static void set(ItemStack s, String text, int style) {
        NbtCompound n = s.getOrCreateNbt();
        n.putString("Plate", CarEntity.cleanPlate(text));
        n.putInt("Style", Math.floorMod(style, CarEntity.PLATE_STYLES.length));
    }

    public static String text(ItemStack s) {
        return s.getNbt() != null ? s.getNbt().getString("Plate") : "";
    }

    public static int style(ItemStack s) {
        return s.getNbt() != null ? Math.floorMod(s.getNbt().getInt("Style"), CarEntity.PLATE_STYLES.length) : 0;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient && openEditor != null) {
            openEditor.accept(hand);
        }
        return TypedActionResult.success(user.getStackInHand(hand), world.isClient);
    }

    @Override
    public Text getName(ItemStack stack) {
        String t = text(stack);
        return t.isEmpty() ? super.getName(stack) : Text.translatable(getTranslationKey()).append(": " + t);
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal(CarEntity.PLATE_STYLES[style(stack)] + " style" + (text(stack).isEmpty() ? ", blank" : ""))
                .formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Right-click to stamp, right-click a car to fit").formatted(Formatting.DARK_GRAY));
    }
}
