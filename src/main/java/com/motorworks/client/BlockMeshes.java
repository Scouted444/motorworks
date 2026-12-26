package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.motorworks.mc.Ids;
import net.fabricmc.fabric.api.client.model.loading.v1.UnbakedModelDeserializer;
import net.minecraft.client.render.model.BakedGeometry;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.Baker;
import net.minecraft.client.render.model.Geometry;
import net.minecraft.client.render.model.ModelBakeSettings;
import net.minecraft.client.render.model.ModelTextures;
import net.minecraft.client.render.model.SimpleModel;
import net.minecraft.client.render.model.UnbakedModel;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.render.model.json.Transformation;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.util.math.Vector2f;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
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

    private record Mesh(ModelTextures.Textures textures, Geometry geometry) implements UnbakedModel {
        @Override
        public Boolean ambientOcclusion() {
            return true;
        }
    }

    private record Pose(Identifier parent, ModelTransformation transformations) implements UnbakedModel {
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
                quads.add(new Quad(a.get(0).getAsString(), v, a.get(2).getAsInt() != 0, a.get(3).isJsonNull() ? null : Direction.byId(a.get(3).getAsString())));
            }
            return new Mesh(ModelTextures.fromJson(particle), (textures, baker, turn, name) -> bake(quads, baker, turn, name));
        });
        UnbakedModelDeserializer.register(Ids.of("pose"), (o, ctx) ->
                new Pose(Ids.parse(o.get("of").getAsString()), transforms(o.get("scale").getAsFloat(), o.get("y").getAsFloat() / 16f, o.get("yaw").getAsFloat())));
    }

    private static BakedGeometry bake(List<Quad> quads, Baker baker, ModelBakeSettings turn, SimpleModel name) {
        Matrix4fc m = turn.getRotation().getMatrix();
        BakedGeometry.Builder out = new BakedGeometry.Builder();
        for (Quad q : quads) {
            Sprite s = baker.getSpriteGetter().get(new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, Ids.parse(q.texture)), name);
            Vector3f[] p = new Vector3f[4];
            long[] uv = new long[4];
            for (int i = 0; i < 4; i++) {
                p[i] = new Vector3f(q.v[i * 5] / 16f - 0.5f, q.v[i * 5 + 1] / 16f - 0.5f, q.v[i * 5 + 2] / 16f - 0.5f);
                m.transformPosition(p[i]);
                p[i].add(0.5f, 0.5f, 0.5f);
                // a hair inside the tile, so neighbouring textures never bleed in
                uv[i] = Vector2f.toLong(s.getFrameU(Math.max(0.02f, Math.min(15.98f, q.v[i * 5 + 3])) / 16f), s.getFrameV(Math.max(0.02f, Math.min(15.98f, q.v[i * 5 + 4])) / 16f));
            }
            Vector3f n = new Vector3f(p[2]).sub(p[0]).cross(new Vector3f(p[3]).sub(p[1]));
            if (n.lengthSquared() < 1e-12f) {
                continue;
            }
            n.normalize();
            BakedQuad quad = new BakedQuad(p[0], p[1], p[2], p[3], uv[0], uv[1], uv[2], uv[3], -1, Direction.getFacing(n.x, n.y, n.z), s, q.shade, 0);
            if (q.cull == null) {
                out.add(quad);
            } else {
                out.add(Direction.transform(m, q.cull), quad);
            }
        }
        return out.build();
    }

    /** The usual poses of a block item, scaled to fit whatever this is. */
    private static ModelTransformation transforms(float k, float y, float yaw) {
        Transformation third = t(75, yaw - 180, 2.5f / 16 + y * 0.375f, 0.375f * k), first = t(0, yaw - 180, y * 0.4f, 0.40f * k);
        Transformation wall = t(0, 180, y * 0.5f, 0.5f * k);
        return new ModelTransformation(third, third, first, first, t(0, 180, 14f / 16 + y, k), t(30, yaw, y, 0.625f * k), t(0, yaw - 180, 3f / 16 + y * 0.25f, 0.25f * k), wall, wall);
    }

    private static Transformation t(float rx, float ry, float y, float scale) {
        return new Transformation(new Vector3f(rx, ry, 0), new Vector3f(0, y, 0), new Vector3f(scale, scale, scale));
    }
}
