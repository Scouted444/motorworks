package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.CarSpec;
import com.motorworks.CarType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/**
 * The backup camera in modern cars. While you reverse, a camera on the boot lid looks back and down, and its picture is
 * shown on the dash touchscreen and on your screen, mirrored like a real reversing camera, with parking guide lines.
 * {@link SoftCamera} draws the picture itself, so it works with any shaders.
 */
@Environment(EnvType.CLIENT)
public final class RearCamera {
    private static int linger;
    private static CarEntity car;

    private RearCamera() {
    }

    /** Whether this car's camera picture is live (reversing, or just stopped reversing). */
    public static boolean showing(CarEntity c) {
        return SoftCamera.ready() && c == car && linger > 0;
    }

    /** The texture the dash screen should show, and whether it's already mirrored and the right way up. */
    public static Identifier texture() {
        return SoftCamera.TEXTURE;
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
        SoftCamera.update(client, cameraPos(tickDelta), yaw(tickDelta), pitch());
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
        if (SoftCamera.ready()) {
            ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, SoftCamera.TEXTURE, x, y, 0f, 0f, w, h, SoftCamera.W, SoftCamera.H, SoftCamera.W, SoftCamera.H);
            guides(ctx, x, y, w, h);
        } else {
            ctx.drawCenteredTextWithShadow(client.textRenderer, "Starting camera...", sw / 2, y + h / 2 - 4, 0xFFAAAAAA);
        }
        ctx.drawCenteredTextWithShadow(client.textRenderer, "REAR CAMERA", sw / 2, y + h + 2, 0xFFFFFFFF);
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
