package com.motorworks;

import com.motorworks.mc.Data;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.inventory.RecipeInputInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.ShapelessRecipe;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/**
 * Turning a Devices Mod laptop into a Police Laptop: a normal shapeless recipe that also remembers which laptop went in,
 * so the police car shows that laptop's own model (in its colour) on the stand.
 */
public class PoliceLaptopRecipe extends ShapelessRecipe {
    public static final RecipeSerializer<PoliceLaptopRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<PoliceLaptopRecipe> codec() {
            return RecipeSerializer.SHAPELESS.codec().xmap(PoliceLaptopRecipe::new, r -> r);
        }

        @Override
        public PacketCodec<RegistryByteBuf, PoliceLaptopRecipe> packetCodec() {
            return RecipeSerializer.SHAPELESS.packetCodec().xmap(PoliceLaptopRecipe::new, r -> r);
        }
    };

    public PoliceLaptopRecipe(ShapelessRecipe base) {
        super(base.getGroup(), base.getCategory(), base.getResult(null), base.getIngredients());
    }

    @Override
    public ItemStack craft(CraftingRecipeInput inventory, RegistryWrapper.WrapperLookup registries) {
        ItemStack out = super.craft(inventory, registries);
        for (int i = 0; i < inventory.getSize(); i++) {
            Identifier id = Registries.ITEM.getId(inventory.getStackInSlot(i).getItem());
            if (id.getNamespace().equals("devices") && id.getPath().endsWith("_laptop")) {
                Data.putString(out, "Model", id.toString());
            }
        }
        return out;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
