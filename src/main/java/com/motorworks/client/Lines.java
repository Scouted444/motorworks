package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;

/** Outlined boxes for the fuel line and road tools. */
@Environment(EnvType.CLIENT)
final class Lines {
    static final float WIDTH = 2.5f;

    private Lines() {
    }

    static void box(MatrixStack ms, VertexConsumer vc, Box b, float r, float g, float bl, float a) {
        double[][] c = {{b.minX, b.maxX}, {b.minY, b.maxY}, {b.minZ, b.maxZ}};
        for (int axis = 0; axis < 3; axis++) {
            int u = (axis + 1) % 3, v = (axis + 2) % 3;
            for (int i = 0; i < 4; i++) {
                for (int end = 0; end < 2; end++) {
                    double[] p = new double[3];
                    p[axis] = c[axis][end];
                    p[u] = c[u][i & 1];
                    p[v] = c[v][i >> 1];
                    vc.vertex(ms.peek().getPositionMatrix(), (float) p[0], (float) p[1], (float) p[2]).color(r, g, bl, a)
                            .normal(ms.peek(), axis == 0 ? 1 : 0, axis == 1 ? 1 : 0, axis == 2 ? 1 : 0).lineWidth(WIDTH);
                }
            }
        }
    }
}
