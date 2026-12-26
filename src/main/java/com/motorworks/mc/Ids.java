package com.motorworks.mc;

import com.motorworks.Motorworks;
import net.minecraft.util.Identifier;

/** This package holds what differs between Minecraft versions, so the rest of the mod can stay the same. Here: making identifiers. */
public final class Ids {
    private Ids() {
    }

    /** One of ours. */
    public static Identifier of(String path) {
        return new Identifier(Motorworks.MOD_ID, path);
    }

    public static Identifier of(String namespace, String path) {
        return new Identifier(namespace, path);
    }

    /** "namespace:path", or just a path for vanilla's. */
    public static Identifier parse(String id) {
        return new Identifier(id);
    }
}
