package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Since 1.21.9 the game collects everything to draw first and draws it later, sorted. Our models are drawn as they go, so
 * this writes the corners down, layer by layer, and hands each layer over in one piece. Glass goes after everything else,
 * so the people behind it stay visible.
 */
@Environment(EnvType.CLIENT)
final class Batch implements Layers {
    private static final PoseStack HERE = new PoseStack();
    private final Map<RenderType, Tape> tapes = new LinkedHashMap<>();
    final SubmitNodeCollector queue;

    Batch(SubmitNodeCollector queue) {
        this.queue = queue;
    }

    @Override
    public VertexConsumer getBuffer(RenderType layer) {
        return tapes.computeIfAbsent(layer, l -> new Tape());
    }

    /** An item's own model at the current place. */
    void item(ItemStack stack, PoseStack ms, int light) {
        ItemStackRenderState state = new ItemStackRenderState();
        Minecraft mc = Minecraft.getInstance();
        mc.getItemModelResolver().updateForTopItem(state, stack, ItemDisplayContext.NONE, mc.level, null, 0);
        state.submit(ms, queue, light, OverlayTexture.NO_OVERLAY, 0);
    }

    @Override
    public void text(String text, float x, float y, int color, PoseStack at, int light) {
        queue.submitText(at, x, y, net.minecraft.network.chat.Component.literal(text).getVisualOrderText(), false,
                net.minecraft.client.gui.Font.DisplayMode.POLYGON_OFFSET, light, color, 0, 0);
    }

    void send() {
        tapes.forEach((layer, tape) -> {
            if (tape.n > 0) {
                (GlassLayer.isGlass(layer) ? queue.order(1) : queue).submitCustomGeometry(HERE, layer, (entry, out) -> tape.play(out));
            }
        });
        tapes.clear();
    }

    private static final class Tape implements VertexConsumer {
        private float[] f = new float[8 * 256];             // x y z u v nx ny nz
        private int[] i = new int[3 * 256];                 // colour, overlay, light
        private int n;
        private float width;

        void play(VertexConsumer out) {
            for (int k = 0; k < n; k++) {
                int a = k * 8, b = k * 3;
                out.addVertex(f[a], f[a + 1], f[a + 2], i[b], f[a + 3], f[a + 4], i[b + 1], i[b + 2], f[a + 5], f[a + 6], f[a + 7]);
            }
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (n * 8 == f.length) {
                f = java.util.Arrays.copyOf(f, f.length * 2);
                i = java.util.Arrays.copyOf(i, i.length * 2);
            }
            int a = n++ * 8;
            f[a] = x;
            f[a + 1] = y;
            f[a + 2] = z;
            i[(n - 1) * 3] = -1;
            i[(n - 1) * 3 + 1] = OverlayTexture.NO_OVERLAY;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return setColor(a << 24 | r << 16 | g << 8 | b);
        }

        @Override
        public VertexConsumer setColor(int argb) {
            i[(n - 1) * 3] = argb;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            f[(n - 1) * 8 + 3] = u;
            f[(n - 1) * 8 + 4] = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            i[(n - 1) * 3 + 1] = u & 0xFFFF | v << 16;
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            i[(n - 1) * 3 + 2] = u & 0xFFFF | v << 16;
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            f[(n - 1) * 8 + 5] = x;
            f[(n - 1) * 8 + 6] = y;
            f[(n - 1) * 8 + 7] = z;
            return this;
        }

        @Override
        public VertexConsumer setUv3(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float w) {
            width = w;
            return this;
        }
    }
}
