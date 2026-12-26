package com.motorworks;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A blank CD. Right-click to burn one of your own songs (MP3 or OGG from .minecraft/motorworks_music) onto it. */
public class BlankCdItem extends Item {
    /** Set by the client: opens the burner screen for the given hand. */
    public static Consumer<InteractionHand> openBurner = hand -> {
    };

    public BlankCdItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        if (world.isClientSide()) {
            openBurner.accept(hand);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        tooltip.accept(Component.literal("Right-click to burn a song from your music folder").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal(".minecraft/motorworks_music (MP3 or OGG)").withStyle(ChatFormatting.DARK_GRAY));
    }
}
