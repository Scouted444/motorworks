package com.motorworks.client;

import com.motorworks.mc.Ids;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.motorworks.Motorworks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.Baker;
import net.minecraft.client.render.model.ModelBakeSettings;
import net.minecraft.client.render.model.UnbakedModel;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.render.model.json.Transformation;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Block models made of any flat quads, not just upright boxes: tapered cones, sloping ramps, eight-sided drums. They live
 * in assets/motorworks/meshes and are used from ordinary block states as "motorworks:mesh/(name)". They bake to plain
 * vanilla quads, so every renderer (Sodium, Iris shaders and the rest) draws them like any other block.
 */
@Environment(EnvType.CLIENT)
public final class BlockMeshes {
    private BlockMeshes() {
    }

    private record Quad(String texture, float[] v, boolean shade, Direction cull) {
    }

    private record Mesh(String particle, List<Quad> quads) {
    }

    private record ItemShape(String mesh, float scale, float y, float yaw) {
    }

    private record Loaded(Map<String, Mesh> meshes, Map<String, ItemShape> items) {
    }

    public static void register() {
        PreparableModelLoadingPlugin.register((manager, executor) -> CompletableFuture.supplyAsync(() -> load(manager), executor), (data, ctx) ->
                ctx.resolveModel().register(rc -> {
                    Identifier id = rc.id();
                    if (!id.getNamespace().equals(Motorworks.MOD_ID)) {
                        return null;
                    }
                    if (id.getPath().startsWith("mesh/")) {
                        Mesh m = data.meshes.get(id.getPath().substring(5));
                        return m == null ? null : new Unbaked(m, null);
                    }
                    if (id.getPath().startsWith("item/")) {
                        ItemShape shape = data.items.get(id.getPath().substring(5));
                        Mesh m = shape == null ? null : data.meshes.get(shape.mesh);
                        return m == null ? null : new Unbaked(m, shape);
                    }
                    return null;
                }));
    }

    private static Loaded load(ResourceManager manager) {
        Map<String, Mesh> meshes = new HashMap<>();
        Map<String, ItemShape> items = new HashMap<>();
        for (Map.Entry<Identifier, Resource> e : manager.findResources("meshes", p -> p.getNamespace().equals(Motorworks.MOD_ID) && p.getPath().endsWith(".json")).entrySet()) {
            String name = e.getKey().getPath().substring("meshes/".length(), e.getKey().getPath().length() - 5);
            try (Reader in = e.getValue().getReader()) {
                JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
                if (name.equals("_items")) {
                    for (Map.Entry<String, JsonElement> it : o.entrySet()) {
                        JsonObject s = it.getValue().getAsJsonObject();
                        items.put(it.getKey(), new ItemShape(s.get("mesh").getAsString(), s.get("scale").getAsFloat(), s.get("y").getAsFloat(), s.get("yaw").getAsFloat()));
                    }
                    continue;
                }
                List<Quad> quads = new ArrayList<>();
                for (JsonElement q : o.getAsJsonArray("quads")) {
                    JsonArray a = q.getAsJsonArray(), va = a.get(1).getAsJsonArray();
                    float[] v = new float[20];
                    for (int i = 0; i < 20; i++) {
                        v[i] = va.get(i).getAsFloat();
                    }
                    quads.add(new Quad(a.get(0).getAsString(), v, a.get(2).getAsInt() != 0, a.get(3).isJsonNull() ? null : Direction.byName(a.get(3).getAsString())));
                }
                meshes.put(name, new Mesh(o.get("particle").getAsString(), quads));
            } catch (Exception ex) {
                Motorworks.LOGGER.warn("Motorworks: couldn't read the block mesh {} ({})", name, ex.toString());
            }
        }
        return new Loaded(meshes, items);
    }

    private static SpriteIdentifier sprite(String id) {
        return new SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, Ids.parse(id));
    }

    private static final class Unbaked implements UnbakedModel {
        private final Mesh mesh;
        private final ItemShape item;

        Unbaked(Mesh mesh, ItemShape item) {
            this.mesh = mesh;
            this.item = item;
        }

        @Override
        public Collection<Identifier> getModelDependencies() {
            return List.of();
        }

        @Override
        public void setParents(Function<Identifier, UnbakedModel> getter) {
        }

        @Override
        public BakedModel bake(Baker baker, Function<SpriteIdentifier, Sprite> sprites, ModelBakeSettings turn) {
            Matrix4f m = turn.getRotation().getMatrix();
            Baked out = new Baked(sprites.apply(sprite(mesh.particle)), item);
            Set<Direction> none = new HashSet<>();
            for (Quad q : mesh.quads) {
                Sprite s = sprites.apply(sprite(q.texture));
                Vector3f[] p = new Vector3f[4];
                for (int i = 0; i < 4; i++) {
                    p[i] = new Vector3f(q.v[i * 5] / 16f - 0.5f, q.v[i * 5 + 1] / 16f - 0.5f, q.v[i * 5 + 2] / 16f - 0.5f);
                    m.transformPosition(p[i]);
                    p[i].add(0.5f, 0.5f, 0.5f);
                }
                Vector3f n = new Vector3f(p[2]).sub(p[0]).cross(new Vector3f(p[3]).sub(p[1]));
                if (n.lengthSquared() < 1e-12f) {
                    continue;
                }
                n.normalize();
                int[] data = new int[32];
                int packed = (Math.round(n.x * 127) & 255) | (Math.round(n.y * 127) & 255) << 8 | (Math.round(n.z * 127) & 255) << 16;
                for (int i = 0; i < 4; i++) {
                    int o = i * 8;
                    data[o] = Float.floatToRawIntBits(p[i].x);
                    data[o + 1] = Float.floatToRawIntBits(p[i].y);
                    data[o + 2] = Float.floatToRawIntBits(p[i].z);
                    data[o + 3] = -1;
                    // a hair inside the tile, so neighbouring textures never bleed in
                    data[o + 4] = Float.floatToRawIntBits(s.getFrameU(Math.max(0.02f, Math.min(15.98f, q.v[i * 5 + 3])) / 16f));
                    data[o + 5] = Float.floatToRawIntBits(s.getFrameV(Math.max(0.02f, Math.min(15.98f, q.v[i * 5 + 4])) / 16f));
                    data[o + 6] = 0;
                    data[o + 7] = packed;
                }
                Direction face = Direction.getFacing(n.x, n.y, n.z);
                Direction cull = q.cull == null ? null : Direction.transform(m, q.cull);
                (cull == null ? out.always : out.sided[cull.getId()]).add(new BakedQuad(data, -1, face, s, q.shade));
            }
            return out;
        }
    }

    private static final class Baked implements BakedModel {
        final List<BakedQuad> always = new ArrayList<>();
        @SuppressWarnings("unchecked")
        final List<BakedQuad>[] sided = new List[6];
        private final Sprite particle;
        private final ModelTransformation transform;

        Baked(Sprite particle, ItemShape item) {
            this.particle = particle;
            for (int i = 0; i < 6; i++) {
                sided[i] = new ArrayList<>();
            }
            this.transform = item == null ? ModelTransformation.NONE : transforms(item);
        }

        /** The usual poses of a block item, scaled to fit whatever this is. */
        private static ModelTransformation transforms(ItemShape s) {
            float k = s.scale, y = s.y / 16f;
            Transformation third = t(75, s.yaw - 180, 0, 0, 2.5f / 16 + y * 0.375f, 0, 0.375f * k), first = t(0, s.yaw - 180, 0, 0, y * 0.4f, 0, 0.40f * k);
            return new ModelTransformation(third, third, first, first, t(0, 180, 0, 0, 14f / 16 + y, 0, k), t(30, s.yaw, 0, 0, y, 0, 0.625f * k),
                    t(0, s.yaw - 180, 0, 0, 3f / 16 + y * 0.25f, 0, 0.25f * k), t(0, 180, 0, 0, y * 0.5f, 0, 0.5f * k));
        }

        private static Transformation t(float rx, float ry, float rz, float x, float y, float z, float scale) {
            return new Transformation(new Vector3f(rx, ry, rz), new Vector3f(x, y, z), new Vector3f(scale, scale, scale));
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction face, Random random) {
            return face == null ? always : sided[face.getId()];
        }

        @Override
        public boolean useAmbientOcclusion() {
            return true;
        }

        @Override
        public boolean hasDepth() {
            return true;
        }

        @Override
        public boolean isSideLit() {
            return true;
        }

        @Override
        public boolean isBuiltin() {
            return false;
        }

        @Override
        public Sprite getParticleSprite() {
            return particle;
        }

        @Override
        public ModelTransformation getTransformation() {
            return transform;
        }

        @Override
        public ModelOverrideList getOverrides() {
            return ModelOverrideList.EMPTY;
        }
    }
}
