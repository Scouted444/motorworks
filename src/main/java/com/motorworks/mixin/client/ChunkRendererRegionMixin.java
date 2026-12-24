package com.motorworks.mixin.client;

import com.motorworks.client.Headlights;
import net.minecraft.client.render.chunk.ChunkRendererRegion;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import net.minecraft.world.LightType;
import org.spongepowered.asm.mixin.Mixin;

/** The block light chunk builders see (Fabric's renderer reads it straight from here) includes the headlight beams. */
@Mixin(ChunkRendererRegion.class)
public abstract class ChunkRendererRegionMixin implements BlockRenderView {
    @Override
    public int getLightLevel(LightType type, BlockPos pos) {
        int was = getLightingProvider().get(type).getLightLevel(pos);
        return type == LightType.BLOCK && Headlights.any() ? Headlights.level(was, this, pos) : was;
    }
}
