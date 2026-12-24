package com.motorworks.client;

import com.motorworks.CarSpec;
import com.motorworks.CarType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/** Draws a car (the real model, not its icon) into a screen. */
@Environment(EnvType.CLIENT)
final class CarPreview {
    private CarPreview() {
    }

    /** Can this car be shown in 3D? (Imported mesh cars, bikes and boats use their icons.) */
    static boolean supports(CarType type) {
        return !type.isMesh() && !type.isBike() && !type.straddle() && !type.isBoat();
    }

    /** cx, cy: where the middle of the car goes. scale: pixels per block. yaw 0 = facing you. */
    static void draw(DrawContext ctx, CarType type, int color, int spec, float cx, float cy, float scale, float yaw, float pitch) {
        MatrixStack ms = ctx.getMatrices();
        ctx.draw();
        ms.push();
        ms.translate(cx, cy, 250);
        ms.multiplyPositionMatrix(new Matrix4f().scaling(scale, scale, -scale));
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180f));
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-pitch));
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f + yaw));
        float[] ext = type.extent();
        ms.translate(0f, -Math.min(2.2f, ext[3]) * 0.45f, -(ext[1] + ext[2]) / 2f);
        DiffuseLighting.method_34742();
        VertexConsumerProvider.Immediate vcp = ctx.getVertexConsumers();
        Gfx g = new Gfx(ms, vcp, CarRenderer.TEXTURE, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, color, false, false);
        g.literal = type.design != null;
        int family = CarSpec.family(CarSpec.era(spec));
        g.setSpec(family, CarSpec.tint(spec), type.brand.badge);
        boolean seventies = family == CarSpec.SEVENTIES;
        g.setSeventies(type.design == null && seventies && (type == CarType.SEDAN || type == CarType.TAXI || type == CarType.WAGON
                || type == CarType.SPORTS || type == CarType.HATCH), seventies && type != CarType.OFFROAD);
        CarModels.wheels(g, type, CarSpec.wheel(spec), 0f, 0f);
        ms.push();
        ms.translate(0f, CarSpec.rideOffset(spec), 0f);
        CarModels.body(g, type, 0f, null);
        ms.pop();
        vcp.draw();
        g.finishNow();
        vcp.draw();
        ms.pop();
        DiffuseLighting.enableGuiDepthLighting();
    }
}
