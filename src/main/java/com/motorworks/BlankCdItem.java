package com.motorworks;

import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;
import java.util.function.Consumer;

/** A blank CD. Right-click to burn one of your own songs (MP3 or OGG from .minecraft/motorworks_music) onto it. */
public class BlankCdItem extends Item {
    /** Set by the client: opens the burner screen for the given hand. */
    public static Consumer<Hand> openBurner = hand -> {
    };

    public BlankCdItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        if (world.isClient) {
            openBurner.accept(hand);
        }
        return TypedActionResult.success(player.getStackInHand(hand), world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType tip) {
        tooltip.add(Text.literal("Right-click to burn a song from your music folder").formatted(Formatting.GRAY));
        tooltip.add(Text.literal(".minecraft/motorworks_music (MP3 or OGG)").formatted(Formatting.DARK_GRAY));
    }
}
