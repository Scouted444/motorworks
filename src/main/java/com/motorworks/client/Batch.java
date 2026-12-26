package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Since 1.21.9 the game collects everything to draw first and draws it later, sorted. Our models are drawn as they go, so
 * this writes the corners down, layer by layer, and hands each layer over in one piece. Glass goes after everything else,
 * so the people behind it stay visible.
 */
@Environment(EnvType.CLIENT)
final class Batch implements VertexConsumerProvider {
    private static final MatrixStack HERE = new MatrixStack();
    private final Map<RenderLayer, Tape> tapes = new LinkedHashMap<>();
    final OrderedRenderCommandQueue queue;

    Batch(OrderedRenderCommandQueue queue) {
        this.queue = queue;
    }

    @Override
    public VertexConsumer getBuffer(RenderLayer layer) {
        return tapes.computeIfAbsent(layer, l -> new Tape());
    }

    /** An item's own model at the current place. */
    void item(ItemStack stack, MatrixStack ms, int light) {
        ItemRenderState state = new ItemRenderState();
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.getItemModelManager().clearAndUpdate(state, stack, ItemDisplayContext.NONE, mc.world, null, 0);
        state.render(ms, queue, light, OverlayTexture.DEFAULT_UV, 0);
    }

    void send() {
        tapes.forEach((layer, tape) -> {
            if (tape.n > 0) {
                (GlassLayer.isGlass(layer) ? queue.getBatchingQueue(1) : queue).submitCustom(HERE, layer, (entry, out) -> tape.play(out));
            }
        });
        tapes.clear();
    }

    private static final class Tape implements VertexConsumer {
        private float[] f = new float[8 * 256];             // x y z u v nx ny nz
        private int[] i = new int[3 * 256];                 // colour, overlay, light
        private int n;

        void play(VertexConsumer out) {
            for (int k = 0; k < n; k++) {
                int a = k * 8, b = k * 3;
                out.vertex(f[a], f[a + 1], f[a + 2], i[b], f[a + 3], f[a + 4], i[b + 1], i[b + 2], f[a + 5], f[a + 6], f[a + 7]);
            }
        }

        @Override
        public VertexConsumer vertex(float x, float y, float z) {
            if (n * 8 == f.length) {
                f = java.util.Arrays.copyOf(f, f.length * 2);
                i = java.util.Arrays.copyOf(i, i.length * 2);
            }
            int a = n++ * 8;
            f[a] = x;
            f[a + 1] = y;
            f[a + 2] = z;
            i[(n - 1) * 3] = -1;
            i[(n - 1) * 3 + 1] = OverlayTexture.DEFAULT_UV;
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            return color(a << 24 | r << 16 | g << 8 | b);
        }

        @Override
        public VertexConsumer color(int argb) {
            i[(n - 1) * 3] = argb;
            return this;
        }

        @Override
        public VertexConsumer texture(float u, float v) {
            f[(n - 1) * 8 + 3] = u;
            f[(n - 1) * 8 + 4] = v;
            return this;
        }

        @Override
        public VertexConsumer overlay(int u, int v) {
            i[(n - 1) * 3 + 1] = u & 0xFFFF | v << 16;
            return this;
        }

        @Override
        public VertexConsumer light(int u, int v) {
            i[(n - 1) * 3 + 2] = u & 0xFFFF | v << 16;
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            f[(n - 1) * 8 + 5] = x;
            f[(n - 1) * 8 + 6] = y;
            f[(n - 1) * 8 + 7] = z;
            return this;
        }

        @Override
        public VertexConsumer lineWidth(float w) {
            return this;
        }
    }
}
