package snownee.jade.api;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;

public interface IWailaClientRegistration {
    void registerBlockComponent(IBlockComponentProvider provider, Class<? extends Block> type);

    void registerEntityComponent(IEntityComponentProvider provider, Class<? extends Entity> type);
}
