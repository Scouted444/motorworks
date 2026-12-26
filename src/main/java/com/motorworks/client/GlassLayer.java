package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.motorworks.mc.Ids;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Render layer for car glass: the vanilla entity-translucent setup, but it never writes depth. Glass that happens to
 * be drawn before the people sitting behind it can't hide them, whatever order the game draws entities in.
 */
@Environment(EnvType.CLIENT)
public final class GlassLayer {
    private static final Map<Identifier, RenderLayer> CACHE = new HashMap<>();
    private static final Set<RenderLayer> ALL = new HashSet<>();
    private static final RenderPipeline GLASS = RenderPipelines.register(copy(RenderPipelines.ENTITY_TRANSLUCENT, "pipeline/glass").withDepthWrite(false).build());
    private static final RenderPipeline GLOW = RenderPipelines.register(copy(RenderPipelines.RENDERTYPE_LIGHTNING, "pipeline/glow").withDepthWrite(false).withCull(false).build());
    private static RenderLayer glow;

    private GlassLayer() {
    }

    /** Starts a pipeline from everything another one does. */
    private static RenderPipeline.Builder copy(RenderPipeline p, String id) {
        RenderPipeline.Builder b = RenderPipeline.builder().withLocation(Ids.of(id)).withVertexShader(p.getVertexShader()).withFragmentShader(p.getFragmentShader())
                .withDepthTestFunction(p.getDepthTestFunction()).withPolygonMode(p.getPolygonMode()).withCull(p.isCull())
                .withColorWrite(p.isWriteColor(), p.isWriteAlpha()).withVertexFormat(p.getVertexFormat(), p.getVertexFormatMode());
        p.getBlendFunction().ifPresent(b::withBlend);
        p.getSamplers().forEach(b::withSampler);
        p.getUniforms().forEach(u -> b.withUniform(u.name(), u.type()));
        p.getShaderDefines().values().forEach((k, v) -> b.withShaderDefine(k, Float.parseFloat(v)));
        p.getShaderDefines().flags().forEach(b::withShaderDefine);
        return b;
    }

    static boolean isGlass(RenderLayer layer) {
        return ALL.contains(layer);
    }

    /** Beams and glare: plain colour added on top of the picture, hiding nothing. */
    static RenderLayer glow() {
        if (glow == null) {
            glow = RenderLayer.of("motorworks_glow", RenderSetup.builder(GLOW).translucent().build());
        }
        return glow;
    }

    public static RenderLayer of(Identifier texture) {
        return CACHE.computeIfAbsent(texture, t -> {
            RenderLayer l = RenderLayer.of("motorworks_glass", RenderSetup.builder(GLASS).texture("Sampler0", t).useLightmap().useOverlay().translucent().build());
            ALL.add(l);
            return l;
        });
    }
}
