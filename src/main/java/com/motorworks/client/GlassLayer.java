package com.motorworks.client;

import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Render layer for car glass: the vanilla entity-translucent setup, but it never writes depth. Glass that happens to
 * be drawn before the people sitting behind it can't hide them, whatever order the game draws entities in.
 */
public final class GlassLayer {
    private static final Map<Identifier, RenderType> CACHE = new HashMap<>();
    private static final Set<RenderType> ALL = new HashSet<>();
    private static final EntityRenderPipelineVariant GLASS = glass(EntityRenderPipelineVariant.TRANSLUCENT);

    private GlassLayer() {
    }

    private static EntityRenderPipelineVariant glass(EntityRenderPipelineVariant v) {
        return new EntityRenderPipelineVariant("motorworks_glass", v.nonOitColorTargetState(), new DepthStencilState(v.nonOitDepthStencilState().depthTest(), false), v.lighting(),
                v.supportsOit(), v.hasOverlay(), v.hasAlphaCutout(), v.hasBackFaceCulling(), v.hasGlint(), v.isEmissive(), v.applyTextureMatrix(), v.dissolve(), v.additive());
    }

    static boolean isGlass(RenderType layer) {
        return ALL.contains(layer);
    }

    /** Beams and glare: plain colour added on top of the picture, hiding nothing. */
    static RenderType glow() {
        return RenderTypes.lightning();
    }

    public static RenderType of(Identifier texture) {
        return CACHE.computeIfAbsent(texture, t -> {
            RenderType l = RenderType.create("motorworks_glass", RenderSetup.builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(GLASS, stage)))
                    .withTexture("Sampler0", t).useLightmap().useOverlay().sortOnUpload().createRenderSetup());
            ALL.add(l);
            return l;
        });
    }
}
