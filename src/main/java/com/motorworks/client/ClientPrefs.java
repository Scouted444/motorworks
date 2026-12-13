package com.motorworks.client;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Personal settings kept in config/motorworks-client.json: speed units. */
@Environment(EnvType.CLIENT)
public final class ClientPrefs {
    private static boolean loaded, mph;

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
                mph = o != null && o.has("mph") && o.get("mph").getAsBoolean();
            }
        } catch (Exception ignored) {
        }
    }

    public static boolean mph() {
        load();
        return mph;
    }

    public static void toggleMph() {
        load();
        mph = !mph;
        try {
            JsonObject o = new JsonObject();
            o.addProperty("mph", mph);
            Files.createDirectories(file().getParent());
            Files.writeString(file(), new Gson().toJson(o));
        } catch (Exception ignored) {
        }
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
