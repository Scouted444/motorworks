package com.motorworks.client;

import com.motorworks.mc.Ids;
import com.mojang.blaze3d.systems.RenderSystem;
import com.motorworks.CarEntity;
import com.motorworks.CarSpec;
import com.motorworks.CarType;
import com.motorworks.mixin.client.MinecraftClientAccessor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * The backup camera in modern cars. While you reverse, the world is also drawn from a camera on the boot lid, looking
 * back and down, into a small off-screen picture. That picture is shown on the dash touchscreen and on your screen,
 * mirrored like a real reversing camera, with parking guide lines.
 *
 * The extra view is drawn every other frame at a third of the screen's size, so it costs little. With a shader pack
 * (Iris) or Fabulous graphics the game can't draw the world twice, so the camera switches to {@link SoftCamera}, its own
 * built-in renderer, which works with any shaders.
 */
@Environment(EnvType.CLIENT)
public final class RearCamera {
    public static final Identifier TEXTURE = Ids.of("motorworks", "rear_camera");
    private static Framebuffer fb;
    private static boolean rendering, registered, broken, ready;
    private static int frame, linger;
    private static CarEntity car;

    private RearCamera() {
    }

    /** True while the rear view is being drawn (so the car leaves out things that belong to the driver's own view). */
    public static boolean isRendering() {
        return rendering;
    }

    /** Whether this car's camera picture is live (reversing, or just stopped reversing). */
    public static boolean showing(CarEntity c) {
        return (soft() ? SoftCamera.ready() : ready) && c == car && linger > 0 && !rendering;
    }

    /** The texture the dash screen should show, and whether it's already mirrored and the right way up. */
    public static Identifier texture() {
        return soft() ? SoftCamera.TEXTURE : TEXTURE;
    }

    /** The built-in camera renderer is used instead of a second world render (shaders, Fabulous, or after an error). */
    public static boolean soft() {
        MinecraftClient client = MinecraftClient.getInstance();
        return broken || client.options.getGraphicsMode().getValue() == GraphicsMode.FABULOUS || shadersInUse();
    }

    private static long shaderCheckedAt;
    private static boolean shaders;

    /** Whether Iris (or OptiFine through OptiFabric) is drawing with a shader pack right now. */
    private static boolean shadersInUse() {
        long now = System.currentTimeMillis();
        if (now - shaderCheckedAt < 1000) {
            return shaders;
        }
        shaderCheckedAt = now;
        shaders = FabricLoader.getInstance().isModLoaded("optifabric");
        if (!shaders && FabricLoader.getInstance().isModLoaded("iris")) {
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object iris = api.getMethod("getInstance").invoke(null);
                shaders = (Boolean) api.getMethod("isShaderPackInUse").invoke(iris);
            } catch (Throwable t) {
                shaders = true;                         // can't tell: play it safe
            }
        }
        return shaders;
    }

    public static String unavailableReason() {
        return null;
    }

    /** Called at the start of every frame, before the world is drawn. */
    public static void beforeFrame(float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        CarEntity c = client.player != null && client.player.getVehicle() instanceof CarEntity v
                && v.getControllingPassenger() == client.player && CarSpec.hasScreen(v.getSpec()) ? v : null;
        if (c == null || client.world == null) {
            linger = 0;
            car = null;
            return;
        }
        if (c.getGear() < 0 || c.getMeasuredSpeed() < -0.01) {
            linger = 60;                             // stays on for a moment after you stop reversing
        } else if (linger > 0) {
            linger--;
        }
        car = c;
        if (linger <= 0) {
            return;
        }
        if (soft()) {
            SoftCamera.update(client, cameraPos(tickDelta), yaw(tickDelta), pitch());
            return;
        }
        if ((frame++ & 1) == 0) {
            capture(client, c, tickDelta);
        }
    }

    private static void capture(MinecraftClient client, CarEntity c, float tickDelta) {
        Framebuffer main = client.getFramebuffer();
        int w = Math.max(96, main.textureWidth / 3), h = Math.max(54, main.textureHeight / 3);
        if (fb == null || fb.textureWidth != w || fb.textureHeight != h) {
            if (fb != null) {
                fb.delete();
            }
            fb = new SimpleFramebuffer(w, h, true, MinecraftClient.IS_SYSTEM_MAC);
            fb.setClearColor(0f, 0f, 0f, 1f);
        }
        if (!registered) {
            client.getTextureManager().registerTexture(TEXTURE, new AbstractTexture() {
                @Override
                public void load(ResourceManager manager) {
                }

                @Override
                public int getGlId() {
                    return fb != null ? fb.getColorAttachment() : 0;
                }

                @Override
                public void clearGlId() {
                }
            });
            registered = true;
        }
        SimpleOption<Boolean> bob = client.options.getBobView();
        boolean bobbing = bob.getValue();
        MinecraftClientAccessor acc = (MinecraftClientAccessor) client;
        rendering = true;
        try {
            bob.setValue(false);
            client.gameRenderer.setRenderHand(false);
            acc.motorworks$setFramebuffer(fb);
            fb.beginWrite(true);
            client.gameRenderer.renderWorld(tickDelta, Util.getMeasuringTimeNano(), new MatrixStack());
            ready = true;
        } catch (Throwable t) {
            broken = true;
            com.motorworks.Motorworks.LOGGER.warn("Motorworks: backup camera turned off after an error", t);
        } finally {
            acc.motorworks$setFramebuffer(main);
            client.gameRenderer.setRenderHand(true);
            bob.setValue(bobbing);
            rendering = false;
            main.beginWrite(true);
        }
    }

    /** Where the camera sits (on the boot lid, just behind the car) and which way it looks. Null if not rendering. */
    public static Vec3d eye(float tickDelta) {
        if (!rendering || car == null) {
            return null;
        }
        return cameraPos(tickDelta);
    }

    private static Vec3d cameraPos(float tickDelta) {
        float[] w = CarModels.wheelSpec(car.getCarType());
        double back = w[4] - w[0] - 0.62;               // just past the rear bumper
        Vec3d local = new Vec3d(0, 0.95 + car.rideOffset(), back);
        float pitch = net.minecraft.util.math.MathHelper.lerp(tickDelta, car.prevBodyPitch, car.bodyPitch);
        float roll = net.minecraft.util.math.MathHelper.lerp(tickDelta, car.prevBodyRoll, car.bodyRoll);
        float yaw = car.getYaw(tickDelta);
        Vec3d off = CarEntity.toWorldOffset(local, yaw, pitch, roll);
        return car.getLerpedPos(tickDelta).add(off);
    }

    /** The camera looks backwards and down at the ground behind the car. */
    public static float yaw(float tickDelta) {
        return car.getYaw(tickDelta) + 180f;
    }

    public static float pitch() {
        return 28f;
    }

    /** Your screen: the camera picture top-centre, mirrored, with green/yellow/red parking guide lines. */
    public static void renderHud(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (car == null || linger <= 0) {
            return;
        }
        int sw = ctx.getScaledWindowWidth();
        int w = Math.min(200, sw / 3), h = w * 9 / 16, x = (sw - w) / 2, y = 6;
        ctx.fill(x - 2, y - 2, x + w + 2, y + h + 12, 0xE0101014);
        if (soft()) {
            if (SoftCamera.ready()) {
                ctx.drawTexture(SoftCamera.TEXTURE, x, y, w, h, 0f, 0f, SoftCamera.W, SoftCamera.H, SoftCamera.W, SoftCamera.H);
                guides(ctx, x, y, w, h);
            } else {
                ctx.drawCenteredTextWithShadow(client.textRenderer, "Starting camera...", sw / 2, y + h / 2 - 4, 0xFFAAAAAA);
            }
        } else if (!ready) {
            ctx.drawCenteredTextWithShadow(client.textRenderer, "Starting camera...", sw / 2, y + h / 2 - 4, 0xFFAAAAAA);
        } else {
            drawPicture(ctx, x, y, w, h);
            guides(ctx, x, y, w, h);
        }
        ctx.drawCenteredTextWithShadow(client.textRenderer, "REAR CAMERA", sw / 2, y + h + 2, 0xFFFFFFFF);
    }

    private static void drawPicture(DrawContext ctx, int x, int y, int w, int h) {
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        RenderSystem.setShaderTexture(0, fb.getColorAttachment());
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder bb = Tessellator.getInstance().getBuffer();
        bb.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        // mirrored (u runs right to left) and flipped (framebuffer rows start at the bottom)
        bb.vertex(m, x, y, 0).texture(1f, 1f).next();
        bb.vertex(m, x, y + h, 0).texture(1f, 0f).next();
        bb.vertex(m, x + w, y + h, 0).texture(0f, 0f).next();
        bb.vertex(m, x + w, y, 0).texture(0f, 1f).next();
        BufferRenderer.drawWithGlobalProgram(bb.end());
    }

    /** Guide lines that narrow towards the distance: red close, yellow, then green. */
    private static void guides(DrawContext ctx, int x, int y, int w, int h) {
        int[] colors = {0xFFFF4040, 0xFFFFD040, 0xFF40FF60};
        for (int band = 0; band < 3; band++) {
            float t0 = 1f - band / 3f, t1 = 1f - (band + 1) / 3f;
            for (int side = -1; side <= 1; side += 2) {
                float xa = 0.5f + side * (0.18f + 0.22f * t0), xb = 0.5f + side * (0.18f + 0.22f * t1);
                float ya = 0.35f + 0.65f * t0, yb = 0.35f + 0.65f * t1;
                int steps = 8;
                for (int i = 0; i < steps; i++) {
                    float k = i / (float) steps;
                    int px = x + Math.round((xa + (xb - xa) * k) * w), py = y + Math.round((ya + (yb - ya) * k) * h);
                    ctx.fill(px - 1, py - 1, px + 1, py + 1, colors[band]);
                }
            }
            int yy = y + Math.round((0.35f + 0.65f * t1) * h);
            float half = 0.18f + 0.22f * t1;
            ctx.fill(x + Math.round((0.5f - half) * w), yy, x + Math.round((0.5f - half) * w) + 6, yy + 1, colors[band]);
            ctx.fill(x + Math.round((0.5f + half) * w) - 6, yy, x + Math.round((0.5f + half) * w), yy + 1, colors[band]);
        }
    }

    static CarType type() {
        return car != null ? car.getCarType() : null;
    }
}
