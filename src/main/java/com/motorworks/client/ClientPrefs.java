package com.motorworks.client;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Personal settings kept in config/motorworks-client.json. */
@Environment(EnvType.CLIENT)
public final class ClientPrefs {
    public enum Pref {
        MPH("mph", "Speed", "Speeds in miles or kilometres per hour", false),
        MARKS("tyreMarks", "Tyre marks", "Black marks where tyres skid", true),
        DUST("dust", "Dust and tyre smoke", "Dirt, dust and smoke thrown up by the wheels", true),
        BEAMS("headlightBeams", "Headlights light the road", "Turn this off if driving at night is slow on your computer", true),
        HELP("controlsHint", "Controls reminder", "The line of keys shown when you start driving", true),
        SHAKE("roughRide", "Rough roads shake the car", "The body bobs on gravel, cobbles and grass", true);

        final String key, title, help;
        private boolean on;

        Pref(String key, String title, String help, boolean on) {
            this.key = key;
            this.title = title;
            this.help = help;
            this.on = on;
        }

        public boolean on() {
            load();
            return on;
        }

        public void toggle() {
            load();
            on = !on;
            save();
        }
    }

    private static boolean loaded;

    private ClientPrefs() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("motorworks-client.json");
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            if (Files.isRegularFile(file())) {
                JsonObject o = new Gson().fromJson(Files.readString(file()), JsonObject.class);
                for (Pref p : Pref.values()) {
                    if (o != null && o.has(p.key)) {
                        p.on = o.get(p.key).getAsBoolean();
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void save() {
        try {
            JsonObject o = new JsonObject();
            for (Pref p : Pref.values()) {
                o.addProperty(p.key, p.on);
            }
            Files.createDirectories(file().getParent());
            Files.writeString(file(), new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(o));
        } catch (Exception ignored) {
        }
    }

    public static boolean mph() {
        return Pref.MPH.on();
    }

    public static void toggleMph() {
        Pref.MPH.toggle();
    }

    /** A speed in blocks per tick, in the chosen units. */
    public static int speed(double blocksPerTick) {
        double kmh = Math.abs(blocksPerTick) * 20 * 3.6;
        return (int) Math.round(mph() ? kmh / 1.609 : kmh);
    }

    public static String unit() {
        return mph() ? "mph" : "km/h";
    }
}
