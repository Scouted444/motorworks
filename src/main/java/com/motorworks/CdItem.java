package com.motorworks;

import net.minecraft.item.tooltip.TooltipType;
import com.motorworks.mc.Data;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.List;

/**
 * A burned CD: holds the file name of a song in your .minecraft/motorworks_music folder (MP3 or OGG). Play it in a
 * car's CD slot or a CD Player. Players who have the same file in their own music folder hear it too.
 */
public class CdItem extends Item {
    public CdItem(Settings settings) {
        super(settings);
    }

    public static String track(ItemStack stack) {
        return Data.of(stack) != null ? Data.of(stack).getString("Track", "") : "";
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
        if (stack.contains(net.minecraft.component.DataComponentTypes.JUKEBOX_PLAYABLE)) {
            return "disc:" + Registries.ITEM.getId(stack.getItem());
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
            Item item = id != null ? Registries.ITEM.get(id) : null;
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
    public Text getName(ItemStack stack) {
        String t = track(stack);
        return t.isEmpty() ? super.getName(stack) : Text.literal("CD - " + title(t));
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent shown, java.util.function.Consumer<Text> tooltip, TooltipType tip) {
        tooltip.accept(Text.literal("Song file: " + track(stack)).formatted(Formatting.GRAY));
        tooltip.accept(Text.literal("Play it in a car or a CD Player").formatted(Formatting.DARK_GRAY));
    }
}
