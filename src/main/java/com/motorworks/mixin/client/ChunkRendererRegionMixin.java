package com.motorworks.mixin.client;

import com.motorworks.client.Headlights;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Mixin;

/** The block light chunk builders see (Fabric's renderer reads it straight from here) includes the headlight beams. */
@Mixin(RenderSectionRegion.class)
public abstract class ChunkRendererRegionMixin implements BlockAndTintGetter {
    @Override
    public int getBrightness(LightLayer type, BlockPos pos) {
        int was = getLightEngine().getLayerListener(type).getLightValue(pos);
        return type == LightLayer.BLOCK && Headlights.any() ? Headlights.level(was, this, pos) : was;
    }
}
