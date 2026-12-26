package com.motorworks.client;

import com.motorworks.mc.Net;
import com.motorworks.CarItem;
import com.motorworks.CarSpec;
import com.motorworks.CarType;
import com.motorworks.Dealer;
import com.motorworks.Motorworks;
import com.motorworks.Palette;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * What the computer-mod apps show and do, shared by the Devices Mod laptop apps and the MineDevice phone app:
 * the car dealership (choose a model, year and colour, then order it) and the CD burner.
 */
@Environment(EnvType.CLIENT)
public final class Showroom {
    private static int model, year, color = 14;

    private Showroom() {
    }

    // ------------------------------------------------------------------ dealership

    public static CarType car() {
        return version().type();
    }

    /** The chosen model line's chosen version. */
    private static Dealer.Version version() {
        List<Dealer.Line> all = Dealer.lines();
        model = Math.floorMod(model, all.size());
        List<Dealer.Version> versions = all.get(model).versions();
        year = Math.floorMod(year, versions.size());
        return versions.get(year);
    }

    public static int era() {
        return version().era();
    }

    public static int color() {
        return color;
    }

    public static void nextModel(int d) {
        model += d;
        year = -1;                                  // start on the newest year
    }

    public static void nextYear(int d) {
        year += d;
    }

    public static void nextColor(int d) {
        color = Math.floorMod(color + d, Palette.NAMES.length);
    }

    public static String modelName() {
        return Component.translatable("item.motorworks." + car().id).getString();
    }

    public static String yearName() {
        return car().year(era()) + "  (" + CarSpec.ERA_NAMES[era()] + ")";
    }

    public static String colorName() {
        return Palette.NAMES[color];
    }

    /** The colour as ARGB, for a swatch. */
    public static int colorArgb() {
        return 0xFF000000 | Palette.rgb(color);
    }

    public static int price() {
        return Dealer.price(car(), era());
    }

    public static boolean free() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getAbilities().instabuild;
    }

    public static int emeralds() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? 0 : mc.player.getInventory().countItem(Items.EMERALD);
    }

    public static boolean canAfford() {
        return free() || emeralds() >= price();
    }

    public static String priceText() {
        return free() ? "Free (creative)" : price() + " emeralds (you have " + emeralds() + ")";
    }

    /** The chosen car as an item, for a picture. */
    public static ItemStack preview() {
        return CarItem.create(car(), color, CarSpec.withEra(CarSpec.DEFAULT, era()));
    }

    public static String topSpeed() {
        return Math.round(car().maxSpeed * 20 * 3.6) + " km/h";
    }

    public static void order() {
        FriendlyByteBuf buf = Net.buf();
        buf.writeUtf(car().id);
        buf.writeVarInt(era());
        buf.writeVarInt(color);
        NetClient.toServer(Dealer.ORDER_PACKET, buf);
    }

    // ------------------------------------------------------------------ CD burner

    private static List<String> songs = new ArrayList<>();
    private static long songsAt;

    /** Song files (.mp3 / .ogg) in your motorworks_music folder, refreshed every couple of seconds. */
    public static List<String> songs() {
        if (System.currentTimeMillis() - songsAt > 2000) {
            songsAt = System.currentTimeMillis();
            List<String> out = new ArrayList<>();
            try (Stream<Path> list = Files.list(FileSoundInstance.musicFolder())) {
                list.filter(Files::isRegularFile)
                        .map(p -> p.getFileName().toString())
                        .filter(n -> n.toLowerCase().endsWith(".mp3") || n.toLowerCase().endsWith(".ogg"))
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .forEach(out::add);
            } catch (Exception ignored) {
            }
            songs = out;
        }
        return songs;
    }

    public static int blankCds() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? 0 : mc.player.getInventory().countItem(Motorworks.BLANK_CD);
    }

    /** Burns a song onto a Blank CD from your inventory. */
    public static void burn(String file) {
        FriendlyByteBuf buf = Net.buf();
        buf.writeVarInt(2);
        buf.writeUtf(file);
        NetClient.toServer(Motorworks.BURN_PACKET, buf);
        songsAt = 0;
    }

    public static void openMusicFolder() {
        com.mojang.blaze3d.Blaze3D.openPath(FileSoundInstance.musicFolder());
    }

    public static String title(String file) {
        int dot = file.lastIndexOf('.');
        return dot > 0 ? file.substring(0, dot) : file;
    }
}
