package com.motorworks;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Reads data/motorworks/imported_cars.json (written by tools/bake.py) and adds one {@link CarType} per entry.
 * Runs on both client and server, before entity/item registration.
 */
public final class ImportedCars {
    private static boolean loaded;

    private ImportedCars() {
    }

    public static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Path path = FabricLoader.getInstance().getModContainer(Motorworks.MOD_ID)
                .flatMap(container -> container.findPath("data/" + Motorworks.MOD_ID + "/imported_cars.json"))
                .orElse(null);
        if (path == null) {
            Motorworks.LOGGER.warn("imported_cars.json not found; no imported vehicles will be registered");
            return;
        }
        try {
            JsonArray array = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement element : array) {
                CarType.register(parse(element.getAsJsonObject()));
            }
        } catch (IOException | RuntimeException e) {
            Motorworks.LOGGER.error("Failed to read imported_cars.json", e);
        }
    }

    private static CarType parse(JsonObject o) {
        JsonArray seatArray = o.getAsJsonArray("seats");
        double[][] seats = new double[seatArray.size()][3];
        for (int i = 0; i < seats.length; i++) {
            JsonArray s = seatArray.get(i).getAsJsonArray();
            for (int k = 0; k < 3; k++) {
                seats[i][k] = s.get(k).getAsDouble();
            }
        }
        CarType.Render render = switch (o.get("mode").getAsString()) {
            case "tint" -> CarType.Render.MESH_TINT;
            case "color" -> CarType.Render.MESH_COLOR;
            default -> CarType.Render.MESH_PALETTE;
        };
        return new CarType(
                o.get("id").getAsString(),
                o.get("maxSpeed").getAsDouble(),
                o.get("accel").getAsDouble(),
                o.get("brake").getAsDouble(),
                o.get("wheelbase").getAsDouble(),
                o.get("wheelRadius").getAsFloat(),
                o.get("width").getAsFloat(),
                o.get("height").getAsFloat(),
                o.get("defaultColor").getAsInt(),
                o.get("hornPitch").getAsFloat(),
                seats,
                render,
                o.get("kind").getAsString(),
                o.get("lean").getAsFloat(),
                o.has("paintable") && o.get("paintable").getAsBoolean());
    }
}
