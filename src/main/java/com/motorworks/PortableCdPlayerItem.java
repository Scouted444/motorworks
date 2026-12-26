package com.motorworks;

import net.minecraft.util.ActionResult;
import net.minecraft.item.tooltip.TooltipType;
import com.motorworks.mc.Data;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.List;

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
    public PortableCdPlayerItem(Settings settings) {
        super(settings);
    }

    public static String slot(ItemStack stack) {
        NbtCompound nbt = Data.of(stack);
        return nbt != null ? nbt.getString("Cd", "") : "";
    }

    public static boolean playing(ItemStack stack) {
        NbtCompound nbt = Data.of(stack);
        return nbt != null && nbt.getBoolean("Playing", false) && !slot(stack).isEmpty();
    }

    /** Bumped on every play, so pressing play after the end starts the song again. */
    public static int session(ItemStack stack) {
        NbtCompound nbt = Data.of(stack);
        return nbt != null ? nbt.getInt("Session", 0) : 0;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        Hand other = hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
        ItemStack disc = user.getStackInHand(other);
        String insert = CdItem.toSlot(disc);
        if (user.isSneaking()) {
            if (!slot(stack).isEmpty()) {
                give(user, CdItem.fromSlot(slot(stack)));
                Data.putString(stack, "Cd", "");
                Data.putBoolean(stack, "Playing", false);
                user.sendMessage(Text.literal("Ejected"), true);
                click(world, user);
            }
        } else if (insert != null) {
            String old = slot(stack);
            if (!user.getAbilities().creativeMode) {
                disc.decrement(1);
            }
            if (!old.isEmpty()) {
                give(user, CdItem.fromSlot(old));
            }
            Data.putString(stack, "Cd", insert);
            Data.putBoolean(stack, "Playing", true);
            Data.putInt(stack, "Session", session(stack) + 1);
            user.sendMessage(Text.literal("Now playing: " + CdItem.slotTitle(insert)), true);
            click(world, user);
        } else if (!slot(stack).isEmpty()) {
            boolean now = !playing(stack);
            Data.putBoolean(stack, "Playing", now);
            if (now) {
                Data.putInt(stack, "Session", session(stack) + 1);
            }
            user.sendMessage(Text.literal(now ? "Playing: " + CdItem.slotTitle(slot(stack)) : "Stopped"), true);
            click(world, user);
        } else {
            user.sendMessage(Text.literal("Hold a CD or music disc in your other hand and right-click to put it in"), true);
        }
        return ActionResult.SUCCESS;
    }

    private static void give(PlayerEntity user, ItemStack item) {
        if (!item.isEmpty() && !user.getInventory().insertStack(item)) {
            user.dropItem(item, false);
        }
    }

    private static void click(World world, PlayerEntity user) {
        world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.BLOCK_STONE_BUTTON_CLICK_ON, SoundCategory.PLAYERS, 0.4f, 1.6f);
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent shown, java.util.function.Consumer<Text> tooltip, TooltipType tip) {
        String s = slot(stack);
        if (s.isEmpty()) {
            tooltip.accept(Text.literal("Empty - right-click with a CD in your other hand").formatted(Formatting.GRAY));
        } else {
            tooltip.accept(Text.literal((playing(stack) ? "▶ " : "■ ") + CdItem.slotTitle(s)).formatted(Formatting.AQUA));
            tooltip.accept(Text.literal("Right-click: play/stop - Sneak: eject").formatted(Formatting.DARK_GRAY));
        }
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return false;
    }
}
