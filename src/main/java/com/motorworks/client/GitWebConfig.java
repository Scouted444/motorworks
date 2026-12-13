package com.motorworks.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * config/motorworks-gitweb.json: which site network GitWeb reads first.
 *
 * <pre>
 * { "network": "https://raw.githubusercontent.com/Scouted444/OmniNet/main/" }
 * </pre>
 *
 * Any GitHub repo laid out like OmniNet works (raw.githubusercontent.com/OWNER/REPO/BRANCH/). The classic GitWeb
 * archives are always used as a fallback.
 */
@Environment(EnvType.CLIENT)
final class GitWebConfig {
    private GitWebConfig() {
    }

    static String load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("motorworks-gitweb.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        String net = GitWebRevival.OMNINET;
        try {
            if (Files.isRegularFile(file)) {
                JsonObject o = gson.fromJson(Files.readString(file), JsonObject.class);
                if (o != null && o.has("network")) {
                    String v = o.get("network").getAsString().trim();
                    if (v.startsWith("https://raw.githubusercontent.com/")) {
                        net = v.endsWith("/") ? v : v + "/";
                    }
                }
            } else {
                JsonObject o = new JsonObject();
                o.addProperty("network", net);
                o.addProperty("_help", "The GitHub repo GitWeb reads sites from first, as a raw.githubusercontent.com address. "
                        + "Classic GitWeb sites are always used as a fallback.");
                Files.createDirectories(file.getParent());
                Files.writeString(file, gson.toJson(o));
            }
        } catch (Exception ignored) {
        }
        return net;
    }
}
