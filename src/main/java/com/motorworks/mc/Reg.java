package com.motorworks.mc;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Since 1.21.2 blocks and items must be told their own id before they are made. */
public final class Reg {
    private Reg() {
    }

    public static Item.Properties item(Identifier id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
    }

    public static Item.Properties blockItem(Identifier id) {
        return item(id).useBlockDescriptionPrefix();
    }

    /** A block's own copy of some settings. */
    public static BlockBehaviour.Properties block(Identifier id, BlockBehaviour.Properties settings) {
        return settings.setId(ResourceKey.create(Registries.BLOCK, id));
    }
}
