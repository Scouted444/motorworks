package com.motorworks.client;

import net.minecraft.client.render.RenderLayers;
import com.motorworks.mc.Ids;
import com.motorworks.Motorworks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Draws the moving parts of blocks with the same block textures as the parts that stay still: one texel to a sixteenth of a block. */
@Environment(EnvType.CLIENT)
final class BlockSkin {
    private final MatrixStack.Entry at;
    private final VertexConsumer out;
    private final int light, overlay;

    BlockSkin(MatrixStack ms, VertexConsumerProvider vcp, int light, int overlay) {
        this.at = ms.peek();
        this.out = vcp.getBuffer(TexturedRenderLayers.getEntityCutout());
        this.light = light;
        this.overlay = overlay;
    }

    static Sprite sprite(String name) {
        return MinecraftClient.getInstance().getAtlasManager().getSprite(new net.minecraft.client.util.SpriteIdentifier(net.minecraft.client.texture.SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, Ids.of("block/" + name)));
    }

    /** One flat piece: corners counter-clockwise from outside, texture position (0..16) for each. */
    void quad(Sprite s, float[][] p, float[][] uv) {
        Vector3f a = new Vector3f(p[1][0] - p[0][0], p[1][1] - p[0][1], p[1][2] - p[0][2]);
        Vector3f n = a.cross(p[2][0] - p[0][0], p[2][1] - p[0][1], p[2][2] - p[0][2]);
        if (n.lengthSquared() < 1.0e-10f) {                              // (two corners in one place: a triangle)
            n = new Vector3f(p[2][0] - p[0][0], p[2][1] - p[0][1], p[2][2] - p[0][2]).cross(p[3][0] - p[0][0], p[3][1] - p[0][1], p[3][2] - p[0][2]);
        }
        if (n.lengthSquared() < 1.0e-10f) {
            return;
        }
        n.normalize();
        for (int i = 0; i < 4; i++) {
            out.vertex(at.getPositionMatrix(), p[i][0], p[i][1], p[i][2]).color(255, 255, 255, 255)
                    .texture(s.getFrameU(uv[i][0] / 16f), s.getFrameV(uv[i][1] / 16f)).overlay(overlay).light(light)
                    .normal(at, n.x, n.y, n.z);
        }
    }

    /** A flat rectangle from corner o along u and v (blocks), its texture repeating every block and starting at (u0, v0) texels. */
    void sheet(Sprite s, float[] o, float[] du, float[] dv, float lu, float lv, float u0, float v0) {
        for (float a = 0; a < lu - 1.0e-4f; ) {
            float ua = (u0 + a * 16) % 16, wa = Math.min(lu - a, (16 - ua) / 16);
            for (float b = 0; b < lv - 1.0e-4f; ) {
                float vb = (v0 + b * 16) % 16, wb = Math.min(lv - b, (16 - vb) / 16);
                quad(s, new float[][]{at(o, du, dv, a, b), at(o, du, dv, a, b + wb), at(o, du, dv, a + wa, b + wb), at(o, du, dv, a + wa, b)},
                        new float[][]{{ua, vb}, {ua, vb + wb * 16}, {ua + wa * 16, vb + wb * 16}, {ua + wa * 16, vb}});
                b += wb;
            }
            a += wa;
        }
    }

    private static float[] at(float[] o, float[] du, float[] dv, float a, float b) {
        return new float[]{o[0] + du[0] * a + dv[0] * b, o[1] + du[1] * a + dv[1] * b, o[2] + du[2] * a + dv[2] * b};
    }

    void box(float x0, float y0, float z0, float x1, float y1, float z1, Sprite side, Sprite top) {
        float w = x1 - x0, h = y1 - y0, d = z1 - z0;
        float[] px = {1, 0, 0}, nx = {-1, 0, 0}, pz = {0, 0, 1}, nz = {0, 0, -1}, down = {0, -1, 0};
        sheet(side, new float[]{x0, y1, z1}, px, down, w, h, 0, 0);
        sheet(side, new float[]{x1, y1, z0}, nx, down, w, h, 0, 0);
        sheet(side, new float[]{x1, y1, z1}, nz, down, d, h, 0, 0);
        sheet(side, new float[]{x0, y1, z0}, pz, down, d, h, 0, 0);
        sheet(top, new float[]{x0, y1, z0}, px, pz, w, d, 0, 0);
        sheet(side, new float[]{x0, y0, z1}, px, nz, w, d, 0, 0);
    }

    void box(float x0, float y0, float z0, float x1, float y1, float z1, Sprite s) {
        box(x0, y0, z0, x1, y1, z1, s, s);
    }

    /** A square bar leaning in the y/z plane, between two points. */
    void strut(float x, float y0, float z0, float y1, float z1, float wide, float thick, Sprite s) {
        float dy = y1 - y0, dz = z1 - z0, len = (float) Math.sqrt(dy * dy + dz * dz);
        float ey = dy / len, ez = dz / len, ny = ez * thick / 2, nz = -ey * thick / 2, a = x - wide / 2, b = x + wide / 2;   // n: across the bar, on its upper side when it runs to +z
        if (ny < 0) {
            ny = -ny;
            nz = -nz;
        }
        float[] along = {0, ey, ez}, back = {0, -ey, -ez}, px = {1, 0, 0}, nx = {-1, 0, 0};
        float[] in = {0, -ny * 2 / thick, -nz * 2 / thick};
        boolean f = ez > 0;
        sheet(s, new float[]{b, (f ? y1 : y0) + ny, (f ? z1 : z0) + nz}, f ? back : along, in, len, thick, 0, 0);
        sheet(s, new float[]{a, (f ? y0 : y1) + ny, (f ? z0 : z1) + nz}, f ? along : back, in, len, thick, 0, 0);
        sheet(s, new float[]{a, (f ? y0 : y1) + ny, (f ? z0 : z1) + nz}, px, f ? along : back, wide, len, 0, 0);
        sheet(s, new float[]{b, (f ? y0 : y1) - ny, (f ? z0 : z1) - nz}, nx, f ? along : back, wide, len, 0, 0);
    }

    /** A level polygon facing up (counter-clockwise seen from above, x/z pairs), cut from block-sized tiles so the texture isn't stretched. */
    void floor(Sprite s, float[][] poly, float y) {
        floor(s, poly, y, false);
    }

    void floor(Sprite s, float[][] poly, float y, boolean down) {
        for (int bx = -4; bx < 4; bx++) {
            for (int bz = -4; bz < 4; bz++) {
                List<float[]> p = List.of(poly);
                p = clip(clip(clip(clip(p, 0, bx, 1), 0, bx + 1, -1), 1, bz, 1), 1, bz + 1, -1);
                for (int i = 1; i + 1 < p.size(); i += 2) {
                    float[][] q = {p.get(0), p.get(i), p.get(i + 1), p.get(Math.min(i + 2, p.size() - 1))}, v = new float[4][], t = new float[4][];
                    for (int k = 0; k < 4; k++) {
                        v[k] = new float[]{q[k][0], y, q[k][1]};
                        t[k] = new float[]{(q[k][0] - bx) * 16, (q[k][1] - bz) * 16};
                    }
                    if (down) {
                        quad(s, new float[][]{v[3], v[2], v[1], v[0]}, new float[][]{t[3], t[2], t[1], t[0]});
                    } else {
                        quad(s, v, t);
                    }
                }
            }
        }
    }

    private static List<float[]> clip(List<float[]> p, int axis, float at, int keep) {
        List<float[]> out = new ArrayList<>();
        for (int i = 0; i < p.size(); i++) {
            float[] a = p.get(i), b = p.get((i + 1) % p.size());
            float da = (a[axis] - at) * keep, db = (b[axis] - at) * keep;
            if (da >= 0) {
                out.add(a);
            }
            if (da > 0 && db < 0 || da < 0 && db > 0) {
                float t = da / (da - db);
                out.add(new float[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t});
            }
        }
        return out;
    }

    /** Upright sides round a polygon given like {@link #floor}'s. */
    void walls(Sprite s, float[][] poly, float y0, float y1) {
        for (int i = 0; i < poly.length; i++) {
            float[] a = poly[i], b = poly[(i + 1) % poly.length];
            float dx = b[0] - a[0], dz = b[1] - a[1], l = (float) Math.sqrt(dx * dx + dz * dz);
            sheet(s, new float[]{a[0], y1, a[1]}, new float[]{dx / l, 0, dz / l}, new float[]{0, -1, 0}, l, y1 - y0, 0, 0);
        }
    }

    /** A square with its corners cut off, for {@link #floor} and {@link #walls}. */
    static float[][] octagon(float a, float c) {
        float e = a - c;
        return new float[][]{{-e, a}, {e, a}, {a, e}, {a, -e}, {e, -a}, {-e, -a}, {-a, -e}, {-a, e}};
    }

    static float[][] ngon(int n, float r) {
        float[][] p = new float[n][];
        for (int i = 0; i < n; i++) {
            double t = -Math.PI * 2 * i / n;
            p[i] = new float[]{(float) Math.cos(t) * r, (float) Math.sin(t) * r};
        }
        return p;
    }
}
