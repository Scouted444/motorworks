package snownee.jade.api;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.hit.HitResult;

public interface Accessor<T extends HitResult> {
    net.minecraft.world.World getLevel();

    NbtCompound getServerData();
}
