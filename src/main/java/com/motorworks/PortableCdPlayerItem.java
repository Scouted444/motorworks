package com.motorworks;

import com.motorworks.mc.Data;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A portable CD player you carry around, with headphones. Holds one CD (or music disc):
 *
 * - Right-click while holding a CD in your other hand: put it in (swaps with the one inside).
 * - Right-click: play / pause.
 * - Sneak + right-click: eject.
 *
 * It keeps playing in your pocket (you hear it in your headphones). Other players hear it from you while you hold it.
 */
public class PortableCdPlayerItem extends Item {
    public PortableCdPlayerItem(Properties settings) {
        super(settings);
    }

    public static String slot(ItemStack stack) {
        CompoundTag nbt = Data.of(stack);
        return nbt != null ? nbt.getStringOr("Cd", "") : "";
    }

    public static boolean playing(ItemStack stack) {
        CompoundTag nbt = Data.of(stack);
        return nbt != null && nbt.getBooleanOr("Playing", false) && !slot(stack).isEmpty();
    }

    /** Bumped on every play, so pressing play after the end starts the song again. */
    public static int session(ItemStack stack) {
        CompoundTag nbt = Data.of(stack);
        return nbt != null ? nbt.getIntOr("Session", 0) : 0;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack disc = user.getItemInHand(other);
        String insert = CdItem.toSlot(disc);
        if (user.isShiftKeyDown()) {
            if (!slot(stack).isEmpty()) {
                give(user, CdItem.fromSlot(slot(stack)));
                Data.putString(stack, "Cd", "");
                Data.putBoolean(stack, "Playing", false);
                user.sendOverlayMessage(Component.literal("Ejected"));
                click(world, user);
            }
        } else if (insert != null) {
            String old = slot(stack);
            if (!user.getAbilities().instabuild) {
                disc.shrink(1);
            }
            if (!old.isEmpty()) {
                give(user, CdItem.fromSlot(old));
            }
            Data.putString(stack, "Cd", insert);
            Data.putBoolean(stack, "Playing", true);
            Data.putInt(stack, "Session", session(stack) + 1);
            user.sendOverlayMessage(Component.literal("Now playing: " + CdItem.slotTitle(insert)));
            click(world, user);
        } else if (!slot(stack).isEmpty()) {
            boolean now = !playing(stack);
            Data.putBoolean(stack, "Playing", now);
            if (now) {
                Data.putInt(stack, "Session", session(stack) + 1);
            }
            user.sendOverlayMessage(Component.literal(now ? "Playing: " + CdItem.slotTitle(slot(stack)) : "Stopped"));
            click(world, user);
        } else {
            user.sendOverlayMessage(Component.literal("Hold a CD or music disc in your other hand and right-click to put it in"));
        }
        return InteractionResult.SUCCESS;
    }

    private static void give(Player user, ItemStack item) {
        if (!item.isEmpty() && !user.getInventory().add(item)) {
            user.drop(item, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
    }

    private static void click(Level world, Player user) {
        world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.PLAYERS, 0.4f, 1.6f);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        String s = slot(stack);
        if (s.isEmpty()) {
            tooltip.accept(Component.literal("Empty - right-click with a CD in your other hand").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.accept(Component.literal((playing(stack) ? "▶ " : "■ ") + CdItem.slotTitle(s)).withStyle(ChatFormatting.AQUA));
            tooltip.accept(Component.literal("Right-click: play/stop - Sneak: eject").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }
}
