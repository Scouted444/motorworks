package com.motorworks.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.motorworks.CarSpec;
import com.motorworks.CarType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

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
    record Shot(CarType type, int color, int spec, float cx, float cy, float scale, float yaw, float pitch, ScreenRectangle scissorArea) implements PictureInPictureRenderState {
        @Override
        public int x0() {
            return (int) (cx - scale * 4);
        }

        @Override
        public int x1() {
            return (int) (cx + scale * 4);
        }

        @Override
        public int y0() {
            return (int) (cy - scale * 3);
        }

        @Override
        public int y1() {
            return (int) (cy + scale * 3);
        }

        @Override
        public ScreenRectangle bounds() {
            return PictureInPictureRenderState.getBounds(x0(), y0(), x1(), y1(), scissorArea);
        }
    }

    static final class Renderer extends PictureInPictureRenderer<Shot> {
        @Override
        public Class<Shot> getRenderStateClass() {
            return Shot.class;
        }

        @Override
        protected String getTextureLabel() {
            return "motorworks car";
        }

        @Override
        protected float getTranslateY(int height, int windowScale) {
            return height / 2f;
        }

        @Override
        protected void renderToTexture(Shot s, PoseStack ms, net.minecraft.client.renderer.SubmitNodeCollector queue) {
            Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
            car(ms, new Batch(queue), s.type, s.color, s.spec, s.yaw, s.pitch);
        }
    }

    /** cx, cy: where the middle of the car goes. scale: pixels per block. yaw 0 = facing you. */
    static void draw(GuiGraphicsExtractor ctx, CarType type, int color, int spec, float cx, float cy, float scale, float yaw, float pitch) {
        ctx.guiRenderState.addPicturesInPictureState(new Shot(type, color, spec, cx, cy, scale, yaw, pitch, ctx.scissorStack.peek()));
    }

    private static void car(PoseStack ms, Batch vcp, CarType type, int color, int spec, float yaw, float pitch) {
        ms.pushPose();
        ms.rotate(Axis.ZP.rotationDegrees(180f));
        ms.rotate(Axis.XP.rotationDegrees(-pitch));
        ms.rotate(Axis.YP.rotationDegrees(180f + yaw));
        float[] ext = type.extent();
        ms.translate(0f, -Math.min(2.2f, ext[3]) * 0.45f, -(ext[1] + ext[2]) / 2f);
        Gfx g = new Gfx(ms, vcp, CarRenderer.TEXTURE, net.minecraft.util.LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color, false, false);
        g.literal = type.design != null;
        int family = CarSpec.family(CarSpec.era(spec));
        g.setSpec(family, CarSpec.tint(spec), type.brand.badge);
        boolean seventies = family == CarSpec.SEVENTIES;
        g.setSeventies(type.design == null && seventies && (type == CarType.SEDAN || type == CarType.TAXI || type == CarType.WAGON
                || type == CarType.SPORTS || type == CarType.HATCH), seventies && type != CarType.OFFROAD);
        CarModels.wheels(g, type, CarSpec.wheel(spec), 0f, 0f);
        ms.pushPose();
        ms.translate(0f, CarSpec.rideOffset(spec), 0f);
        CarModels.body(g, type, 0f, null);
        ms.popPose();
        vcp.send();
        g.finishNow();
        vcp.send();
        ms.popPose();
    }
}
