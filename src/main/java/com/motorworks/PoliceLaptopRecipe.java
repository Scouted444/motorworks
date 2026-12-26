package com.motorworks;

import com.motorworks.mc.Data;
import com.google.gson.JsonObject;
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
        public PoliceLaptopRecipe read(Identifier id, JsonObject json) {
            return new PoliceLaptopRecipe(RecipeSerializer.SHAPELESS.read(id, json));
        }

        @Override
        public PoliceLaptopRecipe read(Identifier id, PacketByteBuf buf) {
            return new PoliceLaptopRecipe(RecipeSerializer.SHAPELESS.read(id, buf));
        }

        @Override
        public void write(PacketByteBuf buf, PoliceLaptopRecipe recipe) {
            RecipeSerializer.SHAPELESS.write(buf, recipe);
        }
    };

    public PoliceLaptopRecipe(ShapelessRecipe base) {
        super(base.getId(), base.getGroup(), base.getCategory(), base.getOutput(null), base.getIngredients());
    }

    @Override
    public ItemStack craft(RecipeInputInventory inventory, DynamicRegistryManager registries) {
        ItemStack out = super.craft(inventory, registries);
        for (int i = 0; i < inventory.size(); i++) {
            Identifier id = Registries.ITEM.getId(inventory.getStack(i).getItem());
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
