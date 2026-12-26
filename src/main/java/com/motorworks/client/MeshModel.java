package com.motorworks.client;

import com.motorworks.mc.Ids;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.motorworks.Motorworks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * A baked vehicle mesh (written by tools/bake.py): part 0 is the static body, the remaining parts are wheels
 * with a pivot (and a flag saying whether they steer). All quads are already in model space: +Z front,
 * +X left, ground at y = 0.
 *
 * File format (big endian): int magic 'MWK1', int partCount; per part: float pivotX/Y/Z, byte steer, int quadCount;
 * per quad: byte mode (0 = atlas uv, 1 = palette material, 2 = atlas uv drawn in the translucent pass), short material, float normal[3], 4 x (x, y, z, u, v).
 */
@Environment(EnvType.CLIENT)
final class MeshModel {
    private static final int MAGIC = 0x4D574B31;
    private static final Map<String, MeshModel> CACHE = new HashMap<>();

    static final class Part {
        float px, py, pz;
        boolean steer;
        int count;
        byte[] mode;
        short[] material;
        float[] normal;   // 3 per quad
        float[] vertex;   // 20 per quad: x y z u v, four times
    }

    final Part[] parts;
    /** True if any quad is glass (mode 2) and needs the translucent render pass. */
    final boolean hasTranslucent;

    private MeshModel(Part[] parts) {
        this.parts = parts;
        boolean translucent = false;
        for (Part p : parts) {
            for (int i = 0; i < p.count; i++) {
                if (p.mode[i] == 2) {
                    translucent = true;
                }
            }
        }
        this.hasTranslucent = translucent;
    }

    /** Loads (and caches) the mesh for a vehicle id, or returns null if it cannot be read. */
    static synchronized MeshModel get(String id) {
        if (CACHE.containsKey(id)) {
            return CACHE.get(id);
        }
        MeshModel model = null;
        Identifier file = Ids.of("meshes/" + id + ".bin");
        try {
            Optional<Resource> resource = MinecraftClient.getInstance().getResourceManager().getResource(file);
            if (resource.isPresent()) {
                try (InputStream raw = resource.get().getInputStream();
                     DataInputStream in = new DataInputStream(new BufferedInputStream(raw, 1 << 16))) {
                    model = read(in);
                }
            } else {
                Motorworks.LOGGER.error("Missing vehicle mesh {}", file);
            }
        } catch (IOException | RuntimeException e) {
            Motorworks.LOGGER.error("Could not load vehicle mesh " + file, e);
        }
        CACHE.put(id, model);
        return model;
    }

    private static MeshModel read(DataInputStream in) throws IOException {
        if (in.readInt() != MAGIC) {
            throw new IOException("bad mesh magic");
        }
        int partCount = in.readInt();
        Part[] parts = new Part[partCount];
        for (int p = 0; p < partCount; p++) {
            Part part = new Part();
            part.px = in.readFloat();
            part.py = in.readFloat();
            part.pz = in.readFloat();
            part.steer = in.readByte() != 0;
            int n = in.readInt();
            part.count = n;
            part.mode = new byte[n];
            part.material = new short[n];
            part.normal = new float[n * 3];
            part.vertex = new float[n * 20];
            for (int i = 0; i < n; i++) {
                part.mode[i] = in.readByte();
                part.material[i] = in.readShort();
                part.normal[i * 3] = in.readFloat();
                part.normal[i * 3 + 1] = in.readFloat();
                part.normal[i * 3 + 2] = in.readFloat();
                for (int k = 0; k < 20; k++) {
                    part.vertex[i * 20 + k] = in.readFloat();
                }
            }
            parts[p] = part;
        }
        return new MeshModel(parts);
    }

    /**
     * Emits one part with the current matrix. {@code tint} is an 0xRRGGBB multiplier (white = none);
     * {@code paintColor} selects the palette column for quads that use palette materials.
     */
    void draw(Part part, boolean translucentPass, MatrixStack ms, VertexConsumer vc, int light, int overlay, int tint, int paintColor) {
        MatrixStack.Entry entry = ms.peek();
        Matrix4f pos = entry.getPositionMatrix();
        Matrix3f nrm = entry.getNormalMatrix();
        int r = (tint >> 16) & 255, g = (tint >> 8) & 255, b = tint & 255;
        for (int i = 0; i < part.count; i++) {
            if ((part.mode[i] == 2) != translucentPass) {
                continue;
            }
            float nx = part.normal[i * 3], ny = part.normal[i * 3 + 1], nz = part.normal[i * 3 + 2];
            float paletteU = 0, paletteV = 0;
            boolean palette = part.mode[i] == 1;
            int cr = r, cg = g, cb = b;
            if (palette) {
                int mat = part.material[i];
                int col, row;
                if (mat == -1) {
                    col = paintColor;
                    row = 0;
                } else if (mat == -2) {
                    col = paintColor;
                    row = 2;
                } else if (mat == -3) {
                    col = paintColor;
                    row = 3;
                } else {
                    col = mat & 15;
                    row = mat >> 4;
                }
                paletteU = (col + 0.5f) / 16f;
                paletteV = (row + 0.5f) / 16f;
                cr = 255;
                cg = 255;
                cb = 255;
            }
            int base = i * 20;
            for (int k = 0; k < 4; k++) {
                int o = base + k * 5;
                float u = palette ? paletteU : part.vertex[o + 3];
                float v = palette ? paletteV : part.vertex[o + 4];
                vc.vertex(pos, part.vertex[o], part.vertex[o + 1], part.vertex[o + 2])
                        .color(cr, cg, cb, 255).texture(u, v).overlay(overlay).light(light)
                        .normal(nrm, nx, ny, nz).next();
            }
        }
    }
}
