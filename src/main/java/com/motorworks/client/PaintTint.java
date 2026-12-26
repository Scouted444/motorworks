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
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** The paint on an item's icon: whichever palette colour it carries ("motorworks:paint" in assets/motorworks/items). */
@Environment(EnvType.CLIENT)
public record PaintTint() implements ItemTintSource {
    public static final MapCodec<PaintTint> CODEC = MapCodec.unit(new PaintTint());

    @Override
    public int calculate(ItemStack stack, ClientLevel world, LivingEntity user) {
        if (stack.getItem() instanceof TrailerItem) {
            for (TrailerType t : TrailerType.values()) {
                if (t.item == stack.getItem()) {
                    return 0xFF000000 | Palette.rgb(Data.has(stack, "Color") ? Palette.clamp(Data.of(stack).getIntOr("Color", 0)) : t.defaultColor);
                }
            }
        }
        return 0xFF000000 | Palette.rgb(stack.getItem() instanceof ToolItem ? ToolItem.color(stack) : CarItem.colorOf(stack));
    }

    @Override
    public MapCodec<? extends ItemTintSource> type() {
        return CODEC;
    }
}
