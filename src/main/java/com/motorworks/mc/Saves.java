package com.motorworks.mc;

import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Since 1.21.6 saved data is handed over as a view; this turns the whole of one into a compound and back. */
public final class Saves {
    private static final MapCodec<CompoundTag> ALL = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    private Saves() {
    }

    public static CompoundTag open(ValueInput view) {
        return view.read(ALL).orElseGet(CompoundTag::new);
    }

    public static void close(ValueOutput view, CompoundTag nbt) {
        if (!nbt.isEmpty()) {
            view.store(ALL, nbt);
        }
    }
}
