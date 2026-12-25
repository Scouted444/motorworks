package snownee.jade.api;

import net.minecraft.block.entity.BlockEntity;

public interface IWailaCommonRegistration {
    void registerBlockDataProvider(IServerDataProvider<BlockAccessor> provider, Class<? extends BlockEntity> type);
}
