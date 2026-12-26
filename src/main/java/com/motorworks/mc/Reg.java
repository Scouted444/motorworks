package com.motorworks.mc;

import net.minecraft.block.AbstractBlock;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

/** Since 1.21.2 blocks and items must be told their own id before they are made. */
public final class Reg {
    private Reg() {
    }

    public static Item.Settings item(Identifier id) {
        return new Item.Settings().registryKey(RegistryKey.of(RegistryKeys.ITEM, id));
    }

    public static Item.Settings blockItem(Identifier id) {
        return item(id).useBlockPrefixedTranslationKey();
    }

    /** A block's own copy of some settings. */
    public static AbstractBlock.Settings block(Identifier id, AbstractBlock.Settings settings) {
        return settings.registryKey(RegistryKey.of(RegistryKeys.BLOCK, id));
    }
}
