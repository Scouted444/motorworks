package com.motorworks.client;

import com.motorworks.mc.Ids;
import com.motorworks.CarEntity;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;

/**
 * The satellite view behind the GPS: a top-down picture of the world around you, coloured like a vanilla map
 * (grass, sand, water by depth, roofs, roads) with hill shading, built from the chunks your client has loaded.
 *
 * Every chunk you've driven near is remembered for the session, so the map keeps the places you've been even after
 * they unload. The picture lives in one 512x512 texture (one pixel per block) centred near you.
 */
@Environment(EnvType.CLIENT)
public final class SatMap {
    public static final Identifier TEXTURE = Ids.of("motorworks", "satmap");
    public static final int SIZE = 512;
    /** Unexplored ground. */
    private static final int UNKNOWN = 0xFF1A1612;          // ABGR
    private static final int MAX_CHUNKS = 24000;

    private static final Long2ObjectOpenHashMap<int[]> CACHE = new Long2ObjectOpenHashMap<>();
    private static final Long2LongOpenHashMap AGE = new Long2LongOpenHashMap();
    private static final LongArrayList CHANGED = new LongArrayList();
    private static NativeImageBackedTexture texture;
    private static ClientWorld world;
    private static int originX = Integer.MIN_VALUE, originZ = Integer.MIN_VALUE;   // world block at texture (0,0)
    private static boolean fullBlit;
    private static long ticks;
    /** Kept running for a few seconds after the screen or car is left, so reopening is instant. */
    private static int wanted;

    private SatMap() {
    }

    /** Ask for the map to be kept up to date (the touchscreen calls this while open). */
    public static void want() {
        wanted = 100;
    }

    public static int originX() {
        return originX;
    }

    public static int originZ() {
        return originZ;
    }

    public static boolean ready() {
        return texture != null && originX != Integer.MIN_VALUE;
    }

    static void tick(MinecraftClient client) {
        ticks++;
        if (client.world == null || client.player == null) {
            return;
        }
        if (client.world != world) {                 // new world or dimension: forget everything
            world = client.world;
            CACHE.clear();
            AGE.clear();
            CHANGED.clear();
            originX = Integer.MIN_VALUE;
        }
        if (client.player.getVehicle() instanceof CarEntity) {
            wanted = 100;
        }
        if (wanted <= 0) {
            return;
        }
        wanted--;
        if (texture == null) {
            texture = new NativeImageBackedTexture(() -> "motorworks", new NativeImage(SIZE, SIZE, true));
            client.getTextureManager().registerTexture(TEXTURE, texture);
            fullBlit = true;
        }

        // keep the texture centred near the player (re-centre in 128-block steps)
        int px = client.player.getBlockX(), pz = client.player.getBlockZ();
        int ox = Math.floorDiv(px - SIZE / 2 + 64, 128) * 128, oz = Math.floorDiv(pz - SIZE / 2 + 64, 128) * 128;
        if (originX == Integer.MIN_VALUE || Math.abs(px - (originX + SIZE / 2)) > 96 || Math.abs(pz - (originZ + SIZE / 2)) > 96) {
            originX = ox;
            originZ = oz;
            fullBlit = true;
        }

        // scan loaded chunks from the player outwards: new ones first, then refresh nearby ones now and then
        ChunkPos cp = client.player.getChunkPos();
        int radius = Math.min(client.options.getViewDistance().getValue(), 16);
        int budget = 12;
        for (int r = 0; r <= radius && budget > 0; r++) {
            for (int dx = -r; dx <= r && budget > 0; dx++) {
                for (int dz = -r; dz <= r && budget > 0; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    int cx = cp.x + dx, cz = cp.z + dz;
                    long key = ChunkPos.toLong(cx, cz);
                    boolean seen = AGE.containsKey(key);
                    long age = seen ? AGE.get(key) : 0L;
                    boolean stale = !seen || (r <= 3 && ticks - age > 200) || ticks - age > 1200;
                    if (!stale || !world.getChunkManager().isChunkLoaded(cx, cz)) {
                        continue;
                    }
                    WorldChunk chunk = world.getChunk(cx, cz);
                    if (chunk == null || chunk.isEmpty()) {
                        continue;
                    }
                    CACHE.put(key, scan(chunk));
                    AGE.put(key, ticks);
                    CHANGED.add(key);
                    budget--;
                }
            }
        }
        if (CACHE.size() > MAX_CHUNKS) {            // forget the oldest far-away chunks
            CACHE.keySet().removeIf(k -> Math.abs(ChunkPos.getPackedX(k) - cp.x) > 96 || Math.abs(ChunkPos.getPackedZ(k) - cp.z) > 96);
            AGE.keySet().retainAll(CACHE.keySet());
        }

        if ((fullBlit || !CHANGED.isEmpty()) && ticks % 5 == 0) {
            blit();
        }
    }

    private static void blit() {
        NativeImage img = texture.getImage();
        if (img == null) {
            return;
        }
        if (fullBlit) {
            img.fillRect(0, 0, SIZE, SIZE, UNKNOWN);
            int c0x = originX >> 4, c0z = originZ >> 4;
            for (int cx = c0x; cx < c0x + SIZE / 16; cx++) {
                for (int cz = c0z; cz < c0z + SIZE / 16; cz++) {
                    int[] px = CACHE.get(ChunkPos.toLong(cx, cz));
                    if (px != null) {
                        put(img, cx, cz, px);
                    }
                }
            }
            fullBlit = false;
        } else {
            for (int i = 0; i < CHANGED.size(); i++) {
                long k = CHANGED.getLong(i);
                int[] px = CACHE.get(k);
                if (px != null) {
                    put(img, ChunkPos.getPackedX(k), ChunkPos.getPackedZ(k), px);
                }
            }
        }
        CHANGED.clear();
        texture.upload();
    }

    private static void put(NativeImage img, int cx, int cz, int[] px) {
        int bx = (cx << 4) - originX, bz = (cz << 4) - originZ;
        if (bx < 0 || bz < 0 || bx + 16 > SIZE || bz + 16 > SIZE) {
            return;
        }
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                img.setColor(bx + x, bz + z, px[z * 16 + x]);
            }
        }
    }

    /** One chunk's 16x16 pixels (ABGR), shaded by height against the block to the north like a vanilla map. */
    private static int[] scan(WorldChunk chunk) {
        int[] out = new int[256];
        int[] height = new int[256];
        MapColor[] colors = new MapColor[256];
        int[] depth = new int[256];
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int bottom = chunk.getBottomY();
        int baseX = chunk.getPos().getStartX(), baseZ = chunk.getPos().getStartZ();
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int y = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, x, z);
                MapColor color = MapColor.CLEAR;
                BlockState state = null;
                while (y >= bottom) {
                    pos.set(baseX + x, y, baseZ + z);
                    state = chunk.getBlockState(pos);
                    color = state.getMapColor(chunk, pos);
                    if (color != MapColor.CLEAR) {
                        break;
                    }
                    y--;
                }
                int d = 0;
                if (state != null && !state.getFluidState().isEmpty()) {          // water: how deep is it?
                    int yy = y - 1;
                    while (yy >= bottom && d < 12) {
                        pos.set(baseX + x, yy, baseZ + z);
                        FluidState f = chunk.getBlockState(pos).getFluidState();
                        if (f.isEmpty()) {
                            break;
                        }
                        d++;
                        yy--;
                    }
                }
                height[z * 16 + x] = y;
                colors[z * 16 + x] = color;
                depth[z * 16 + x] = d;
            }
        }
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int i = z * 16 + x;
                MapColor c = colors[i];
                if (c == MapColor.CLEAR) {
                    out[i] = UNKNOWN;
                    continue;
                }
                MapColor.Brightness b;
                if (c == MapColor.WATER_BLUE) {
                    int d = depth[i];
                    b = d < 2 ? MapColor.Brightness.HIGH : d < 5 ? MapColor.Brightness.NORMAL : MapColor.Brightness.LOW;
                } else {
                    int north = z > 0 ? height[i - 16] : height[i];
                    int diff = height[i] - north;
                    b = diff > 0 ? MapColor.Brightness.HIGH : diff < 0 ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
                }
                out[i] = c.getRenderColor(b);
            }
        }
        return out;
    }
}
