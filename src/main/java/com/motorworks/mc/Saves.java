package com.motorworks.mc;

import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;

/** Since 1.21.6 saved data is handed over as a view; this turns the whole of one into a compound and back. */
public final class Saves {
    private static final MapCodec<NbtCompound> ALL = MapCodec.assumeMapUnsafe(NbtCompound.CODEC);

    private Saves() {
    }

    public static NbtCompound open(ReadView view) {
        return view.read(ALL).orElseGet(NbtCompound::new);
    }

    public static void close(WriteView view, NbtCompound nbt) {
        if (!nbt.isEmpty()) {
            view.put(ALL, nbt);
        }
    }
}
