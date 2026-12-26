package com.motorworks.client;

import com.motorworks.CarSpec;
import com.motorworks.CarType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.render.state.special.SpecialGuiElementRenderState;
import net.minecraft.client.gui.render.SpecialGuiElementRenderer;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Draws a car (the real model, not its icon) into a screen. */
@Environment(EnvType.CLIENT)
final class CarPreview {
    private CarPreview() {
    }

    /** Can this car be shown in 3D? (Imported mesh cars, bikes and boats use their icons.) */
    static boolean supports(CarType type) {
        return !type.isMesh() && !type.isBike() && !type.straddle() && !type.isBoat();
    }

    /** One car on a screen. The game draws it into its own picture first and then puts that in place. */
    record Shot(CarType type, int color, int spec, float cx, float cy, float scale, float yaw, float pitch, ScreenRect scissorArea) implements SpecialGuiElementRenderState {
        @Override
        public int x1() {
            return (int) (cx - scale * 4);
        }

        @Override
        public int x2() {
            return (int) (cx + scale * 4);
        }

        @Override
        public int y1() {
            return (int) (cy - scale * 3);
        }

        @Override
        public int y2() {
            return (int) (cy + scale * 3);
        }

        @Override
        public ScreenRect bounds() {
            return SpecialGuiElementRenderState.createBounds(x1(), y1(), x2(), y2(), scissorArea);
        }
    }

    static final class Renderer extends SpecialGuiElementRenderer<Shot> {
        Renderer(VertexConsumerProvider.Immediate vcp) {
            super(vcp);
        }

        @Override
        public Class<Shot> getElementClass() {
            return Shot.class;
        }

        @Override
        protected String getName() {
            return "motorworks car";
        }

        @Override
        protected float getYOffset(int height, int windowScale) {
            return height / 2f;
        }

        @Override
        protected void render(Shot s, MatrixStack ms) {
            MinecraftClient.getInstance().gameRenderer.getDiffuseLighting().setShaderLights(DiffuseLighting.Type.ENTITY_IN_UI);
            car(ms, vertexConsumers, s.type, s.color, s.spec, s.yaw, s.pitch);
        }
    }

    /** cx, cy: where the middle of the car goes. scale: pixels per block. yaw 0 = facing you. */
    static void draw(DrawContext ctx, CarType type, int color, int spec, float cx, float cy, float scale, float yaw, float pitch) {
        ctx.state.addSpecialElement(new Shot(type, color, spec, cx, cy, scale, yaw, pitch, ctx.scissorStack.peekLast()));
    }

    private static void car(MatrixStack ms, VertexConsumerProvider.Immediate vcp, CarType type, int color, int spec, float yaw, float pitch) {
        ms.push();
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180f));
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-pitch));
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f + yaw));
        float[] ext = type.extent();
        ms.translate(0f, -Math.min(2.2f, ext[3]) * 0.45f, -(ext[1] + ext[2]) / 2f);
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
    }
}
