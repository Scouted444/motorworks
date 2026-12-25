package snownee.jade.api;

import net.minecraft.nbt.NbtCompound;

public interface IServerDataProvider<T extends Accessor<?>> extends IJadeProvider {
    void appendServerData(NbtCompound data, T accessor);
}
