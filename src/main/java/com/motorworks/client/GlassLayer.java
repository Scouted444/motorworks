package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Render layer for car glass: the vanilla entity-translucent setup, but it never writes depth. Glass that happens to
 * be drawn before the people sitting behind it can't hide them, whatever order the game draws entities in.
 * (Extends RenderLayer only to reach the protected render-phase constants.)
 */
@Environment(EnvType.CLIENT)
public final class GlassLayer extends RenderLayer {
    private static final Map<Identifier, RenderLayer> CACHE = new HashMap<>();

    private GlassLayer() {
        super("motorworks_glass_dummy", VertexFormats.POSITION, VertexFormat.DrawMode.QUADS, 0, false, false, () -> {
        }, () -> {
        });
    }

    private static RenderLayer glow;

    /** Beams and glare: plain colour added on top of the picture, hiding nothing. */
    static RenderLayer glow() {
        if (glow == null) {
            glow = RenderLayer.of("motorworks_glow", VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS, 256, false, true,
                    RenderLayer.MultiPhaseParameters.builder()
                            .program(COLOR_PROGRAM)
                            .transparency(LIGHTNING_TRANSPARENCY)
                            .cull(DISABLE_CULLING)
                            .writeMaskState(COLOR_MASK)
                            .build(false));
        }
        return glow;
    }

    public static RenderLayer of(Identifier texture) {
        return CACHE.computeIfAbsent(texture, t -> RenderLayer.of("motorworks_glass",
                VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL, VertexFormat.DrawMode.QUADS, 256, true, true,
                RenderLayer.MultiPhaseParameters.builder()
                        .program(ENTITY_TRANSLUCENT_PROGRAM)
                        .texture(new Texture(t, false, false))
                        .transparency(TRANSLUCENT_TRANSPARENCY)
                        .cull(DISABLE_CULLING)
                        .lightmap(ENABLE_LIGHTMAP)
                        .overlay(ENABLE_OVERLAY_COLOR)
                        .writeMaskState(COLOR_MASK)
                        .build(true)));
    }
}
