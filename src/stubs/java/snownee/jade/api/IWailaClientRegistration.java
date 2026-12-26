package snownee.jade.api;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.entity.Entity;

public interface IWailaClientRegistration {
    void registerBlockComponent(IBlockComponentProvider provider, Class<? extends Block> type);

    void registerEntityComponent(IEntityComponentProvider provider, Class<? extends Entity> type);
}
