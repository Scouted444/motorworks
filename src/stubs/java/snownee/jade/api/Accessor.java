package snownee.jade.api;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.HitResult;

public interface Accessor<T extends HitResult> {
    net.minecraft.world.level.Level getLevel();

    CompoundTag getServerData();
}
