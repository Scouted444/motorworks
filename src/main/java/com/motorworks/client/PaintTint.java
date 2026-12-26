package com.motorworks.client;

import com.mojang.serialization.MapCodec;
import com.motorworks.CarItem;
import com.motorworks.Palette;
import com.motorworks.ToolItem;
import com.motorworks.TrailerItem;
import com.motorworks.TrailerType;
import com.motorworks.mc.Data;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.item.tint.TintSource;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

/** The paint on an item's icon: whichever palette colour it carries ("motorworks:paint" in assets/motorworks/items). */
@Environment(EnvType.CLIENT)
public record PaintTint() implements TintSource {
    public static final MapCodec<PaintTint> CODEC = MapCodec.unit(new PaintTint());

    @Override
    public int getTint(ItemStack stack, ClientWorld world, LivingEntity user) {
        if (stack.getItem() instanceof TrailerItem) {
            for (TrailerType t : TrailerType.values()) {
                if (t.item == stack.getItem()) {
                    return 0xFF000000 | Palette.rgb(Data.has(stack, "Color") ? Palette.clamp(Data.of(stack).getInt("Color", 0)) : t.defaultColor);
                }
            }
        }
        return 0xFF000000 | Palette.rgb(stack.getItem() instanceof ToolItem ? ToolItem.color(stack) : CarItem.colorOf(stack));
    }

    @Override
    public MapCodec<? extends TintSource> getCodec() {
        return CODEC;
    }
}
