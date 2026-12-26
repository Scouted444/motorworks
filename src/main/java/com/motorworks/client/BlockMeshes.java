package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.motorworks.mc.Ids;
import net.fabricmc.fabric.api.client.model.loading.v1.UnbakedModelDeserializer;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Block models made of any flat quads, not just upright boxes: tapered cones, sloping ramps, eight-sided drums. They are
 * ordinary model files of the type "motorworks:mesh" in models/mesh (and "motorworks:pose" for how items hold them), and
 * bake to plain vanilla quads, so every renderer draws them like any other block.
 */
@Environment(EnvType.CLIENT)
public final class BlockMeshes {
    private BlockMeshes() {
    }

    private record Quad(String texture, float[] v, boolean shade, Direction cull) {
    }

    private record Mesh(TextureSlots.Data textureSlots, UnbakedGeometry geometry) implements UnbakedModel {
        @Override
        public Boolean ambientOcclusion() {
            return true;
        }
    }

    private record Pose(Identifier parent, ItemTransforms transforms) implements UnbakedModel {
    }

    public static void register() {
        UnbakedModelDeserializer.register(Ids.of("mesh"), (o, ctx) -> {
            JsonObject particle = new JsonObject();
            particle.add("particle", o.get("particle"));
            List<Quad> quads = new ArrayList<>();
            for (JsonElement q : o.getAsJsonArray("quads")) {
                JsonArray a = q.getAsJsonArray(), va = a.get(1).getAsJsonArray();
                float[] v = new float[20];
                for (int i = 0; i < 20; i++) {
                    v[i] = va.get(i).getAsFloat();
                }
                quads.add(new Quad(a.get(0).getAsString(), v, a.get(2).getAsInt() != 0, a.get(3).isJsonNull() ? null : Direction.byName(a.get(3).getAsString())));
            }
            return new Mesh(TextureSlots.parseTextureMap(particle), (textures, baker, turn, name) -> bake(quads, baker, turn, name));
        });
        UnbakedModelDeserializer.register(Ids.of("pose"), (o, ctx) ->
                new Pose(Ids.parse(o.get("of").getAsString()), transforms(o.get("scale").getAsFloat(), o.get("y").getAsFloat() / 16f, o.get("yaw").getAsFloat())));
    }

    private static QuadCollection bake(List<Quad> quads, ModelBaker baker, ModelState turn, ModelDebugName name) {
        Matrix4fc m = turn.transformation().getMatrix();
        QuadCollection.Builder out = new QuadCollection.Builder();
        for (Quad q : quads) {
            Material.Baked skin = baker.materials().get(new Material(Ids.parse(q.texture)), name);
            TextureAtlasSprite s = skin.sprite();
            Vector3f[] p = new Vector3f[4];
            long[] uv = new long[4];
            for (int i = 0; i < 4; i++) {
                p[i] = new Vector3f(q.v[i * 5] / 16f - 0.5f, q.v[i * 5 + 1] / 16f - 0.5f, q.v[i * 5 + 2] / 16f - 0.5f);
                m.transformPosition(p[i]);
                p[i].add(0.5f, 0.5f, 0.5f);
                // a hair inside the tile, so neighbouring textures never bleed in
                uv[i] = UVPair.pack(s.getU(Math.max(0.02f, Math.min(15.98f, q.v[i * 5 + 3])) / 16f), s.getV(Math.max(0.02f, Math.min(15.98f, q.v[i * 5 + 4])) / 16f));
            }
            Vector3f n = new Vector3f(p[2]).sub(p[0]).cross(new Vector3f(p[3]).sub(p[1]));
            if (n.lengthSquared() < 1e-12f) {
                continue;
            }
            n.normalize();
            BakedQuad quad = new BakedQuad(p[0], p[1], p[2], p[3], uv[0], uv[1], uv[2], uv[3], Direction.getApproximateNearest(n.x, n.y, n.z),
                    BakedQuad.MaterialInfo.of(skin, s.transparency(), -1, q.shade ? null : Direction.UP, 0));
            if (q.cull == null) {
                out.addUnculledFace(quad);
            } else {
                out.addCulledFace(Direction.rotate(m, q.cull), quad);
            }
        }
        return out.build();
    }

    /** The usual poses of a block item, scaled to fit whatever this is. */
    private static ItemTransforms transforms(float k, float y, float yaw) {
        ItemTransform third = t(75, yaw - 180, 2.5f / 16 + y * 0.375f, 0.375f * k), first = t(0, yaw - 180, y * 0.4f, 0.40f * k);
        ItemTransform wall = t(0, 180, y * 0.5f, 0.5f * k);
        return new ItemTransforms(third, third, first, first, t(0, 180, 14f / 16 + y, k), t(30, yaw, y, 0.625f * k), t(0, yaw - 180, 3f / 16 + y * 0.25f, 0.25f * k), wall, wall);
    }

    private static ItemTransform t(float rx, float ry, float y, float scale) {
        return new ItemTransform(new Vector3f(rx, ry, 0), new Vector3f(0, y, 0), new Vector3f(scale, scale, scale));
    }
}
