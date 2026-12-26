package com.motorworks.client;

import com.motorworks.mc.Ids;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Optional;

/**
 * The backup camera's own renderer, used when the game can't draw the world a second time (a shader pack through Iris,
 * or Fabulous graphics). It traces a ray for every pixel of a small picture through the blocks behind the car, colours
 * each hit like a map (grass, stone, water...) with simple face shading and distance haze, and shows people, mobs and
 * cars as solid shapes. It's drawn a slice at a time over a few frames, so it costs very little.
 */
@Environment(EnvType.CLIENT)
public final class SoftCamera {
    public static final Identifier TEXTURE = Ids.of("motorworks", "rear_camera_soft");
    public static final int W = 160, H = 90;
    private static final double RANGE = 28, FOV = 70;
    private static final int SLICES = 3;
    private static NativeImageBackedTexture texture;
    private static int slice;
    private static boolean ready;

    private SoftCamera() {
    }

    public static boolean ready() {
        return ready;
    }

    /** Traces the next slice of rows from the camera at {@code eye} looking along yaw/pitch (degrees, Minecraft-style). */
    static void update(MinecraftClient client, Vec3d eye, float yaw, float pitch) {
        ClientWorld world = client.world;
        if (world == null) {
            return;
        }
        if (texture == null) {
            texture = new NativeImageBackedTexture(() -> "motorworks", new NativeImage(W, H, false));
            client.getTextureManager().registerTexture(TEXTURE, texture);
        }
        NativeImage img = texture.getImage();
        if (img == null) {
            return;
        }
        // camera basis
        Vec3d forward = Vec3d.fromPolar(pitch, yaw);
        Vec3d right = forward.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d up = right.crossProduct(forward).normalize();
        double tanX = Math.tan(Math.toRadians(FOV) / 2), tanY = tanX * H / W;
        List<Entity> entities = world.getOtherEntities(null, new Box(eye, eye).expand(RANGE),
                e -> !(e == client.player) && !(e.hasPassenger(client.player)) && (e instanceof LivingEntity || e instanceof com.motorworks.CarEntity));
        int sky = skyColor(world);
        int rows0 = slice * H / SLICES, rows1 = (slice + 1) * H / SLICES;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int py = rows0; py < rows1; py++) {
            double sy = (1 - 2.0 * (py + 0.5) / H) * tanY;
            for (int px = 0; px < W; px++) {
                // mirrored like a real reversing camera: screen left is the car's left
                double sx = (2.0 * (px + 0.5) / W - 1) * tanX * -1;
                Vec3d dir = forward.add(right.multiply(sx)).add(up.multiply(sy)).normalize();
                img.setColor(px, py, trace(world, pos, eye, dir, entities, sky));
            }
        }
        slice = (slice + 1) % SLICES;
        if (slice == 0) {
            texture.upload();
            ready = true;
        }
    }

    /** One ray: the colour (ABGR) of the first block or creature it meets, or the sky. */
    private static int trace(ClientWorld world, BlockPos.Mutable pos, Vec3d o, Vec3d d, List<Entity> entities, int sky) {
        // nearest entity hit
        double entityT = Double.MAX_VALUE;
        Entity entityHit = null;
        Vec3d end = o.add(d.multiply(RANGE));
        for (Entity e : entities) {
            Optional<Vec3d> hit = e.getBoundingBox().raycast(o, end);
            if (hit.isPresent()) {
                double t = hit.get().distanceTo(o);
                if (t < entityT) {
                    entityT = t;
                    entityHit = e;
                }
            }
        }
        // blocks: step through the grid cell by cell (Amanatides & Woo)
        int x = MathHelper.floor(o.x), y = MathHelper.floor(o.y), z = MathHelper.floor(o.z);
        int stepX = d.x > 0 ? 1 : -1, stepY = d.y > 0 ? 1 : -1, stepZ = d.z > 0 ? 1 : -1;
        double tdx = Math.abs(1 / d.x), tdy = Math.abs(1 / d.y), tdz = Math.abs(1 / d.z);
        double tmx = (d.x > 0 ? (x + 1 - o.x) : (o.x - x)) * tdx;
        double tmy = (d.y > 0 ? (y + 1 - o.y) : (o.y - y)) * tdy;
        double tmz = (d.z > 0 ? (z + 1 - o.z) : (o.z - z)) * tdz;
        double t = 0;
        int face = 1;                                   // 0 x-side, 1 top/bottom, 2 z-side
        while (t < RANGE && t < entityT) {
            pos.set(x, y, z);
            BlockState state = world.getBlockState(pos);
            if (!state.isAir()) {
                MapColor mc = state.getFluidState().isEmpty() ? state.getMapColor(world, pos) : MapColor.WATER_BLUE;
                if (mc != MapColor.CLEAR) {
                    int rgb = mc.color;
                    double shade = face == 1 ? (d.y < 0 ? 1.0 : 0.55) : face == 0 ? 0.78 : 0.66;
                    return shadeAndHaze(rgb, shade, t, sky);
                }
            }
            if (tmx < tmy && tmx < tmz) {
                t = tmx;
                tmx += tdx;
                x += stepX;
                face = 0;
            } else if (tmy < tmz) {
                t = tmy;
                tmy += tdy;
                y += stepY;
                face = 1;
            } else {
                t = tmz;
                tmz += tdz;
                z += stepZ;
                face = 2;
            }
        }
        if (entityHit != null) {
            int rgb = entityHit instanceof com.motorworks.CarEntity car ? com.motorworks.Palette.rgb(car.getColor())
                    : entityHit instanceof net.minecraft.entity.player.PlayerEntity ? 0x3A6FD0 : 0xC09070;
            return shadeAndHaze(rgb, 0.9, entityT, sky);
        }
        return sky;
    }

    private static int shadeAndHaze(int rgb, double shade, double dist, int skyAbgr) {
        double haze = MathHelper.clamp(dist / RANGE, 0, 1);
        haze *= haze;
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        int sr = skyAbgr & 255, sg = (skyAbgr >> 8) & 255, sb = (skyAbgr >> 16) & 255;
        r = (int) (r * shade * (1 - haze) + sr * haze);
        g = (int) (g * shade * (1 - haze) + sg * haze);
        b = (int) (b * shade * (1 - haze) + sb * haze);
        return 0xFF000000 | (b << 16) | (g << 8) | r;           // NativeImage is ABGR
    }

    private static int skyColor(ClientWorld world) {
        float day = MathHelper.clamp(MathHelper.cos((((world.getTimeOfDay() % 24000L) / 24000f + 0.75f) % 1f) * (float) (Math.PI * 2)) * 2 + 0.5f, 0, 1);
        int r = (int) (40 + 100 * day), g = (int) (50 + 140 * day), b = (int) (80 + 170 * day);
        return 0xFF000000 | (b << 16) | (g << 8) | r;
    }
}
