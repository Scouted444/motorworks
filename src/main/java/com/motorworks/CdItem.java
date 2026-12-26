package com.motorworks;

import com.motorworks.mc.Data;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A burned CD: holds the file name of a song in your .minecraft/motorworks_music folder (MP3 or OGG). Play it in a
 * car's CD slot or a CD Player. Players who have the same file in their own music folder hear it too.
 */
public class CdItem extends Item {
    public CdItem(Properties settings) {
        super(settings);
    }

    public static String track(ItemStack stack) {
        return Data.of(stack) != null ? Data.of(stack).getStringOr("Track", "") : "";
    }

    public static ItemStack burned(String track) {
        ItemStack stack = new ItemStack(Motorworks.CD);
        Data.putString(stack, "Track", track);
        return stack;
    }

    /** Title shown for a song file: the file name without its extension. */
    public static String title(String track) {
        int dot = track.lastIndexOf('.');
        return dot > 0 ? track.substring(0, dot) : track;
    }

    /** What a CD or music disc looks like in a slot ("file:..." / "disc:..."), or null if it isn't one. */
    public static String toSlot(ItemStack stack) {
        if (stack.getItem() instanceof CdItem && !track(stack).isEmpty()) {
            return "file:" + track(stack);
        }
        if (stack.has(net.minecraft.core.component.DataComponents.JUKEBOX_PLAYABLE)) {
            return "disc:" + BuiltInRegistries.ITEM.getKey(stack.getItem());
        }
        return null;
    }

    /** The item a slot holds, or EMPTY. */
    public static ItemStack fromSlot(String slot) {
        if (slot == null || slot.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (slot.startsWith("file:")) {
            return burned(slot.substring(5));
        }
        if (slot.startsWith("disc:")) {
            Identifier id = Identifier.tryParse(slot.substring(5));
            Item item = id != null ? BuiltInRegistries.ITEM.getValue(id) : null;
            return item != null ? new ItemStack(item) : ItemStack.EMPTY;
        }
        return ItemStack.EMPTY;
    }

    public static String slotTitle(String slot) {
        if (slot.startsWith("file:")) {
            return title(slot.substring(5));
        }
        if (slot.startsWith("disc:")) {
            Identifier id = Identifier.tryParse(slot.substring(5));
            String path = id != null ? id.getPath() : slot;
            return path.replace("music_disc_", "Disc ").replace('_', ' ');
        }
        return "";
    }

    @Override
    public Component getName(ItemStack stack) {
        String t = track(stack);
        return t.isEmpty() ? super.getName(stack) : Component.literal("CD - " + title(t));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        tooltip.accept(Component.literal("Song file: " + track(stack)).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Play it in a car or a CD Player").withStyle(ChatFormatting.DARK_GRAY));
    }
}
