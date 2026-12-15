package com.motorworks.client;

import com.motorworks.fuel.Fuel;
import com.motorworks.fuel.FuelTankBlockEntity;
import com.motorworks.fuel.GasPumpBlock;
import com.motorworks.fuel.GasPumpBlockEntity;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Block entity renderers for the Fuel Tank (2x2x2) and the Gas Pump, built from the same box primitives as the cars. */
final class FuelRenderers {
    private FuelRenderers() {
    }

    /** Fuel tank model, centred on x = z = 0, standing on y = 0, 2 blocks across and tall. {@code level} is 0..1. */
    static void tank(Gfx g, float level) {
        final float a = 0.92f, c = 0.30f;
        // skids
        g.box(-0.94f, 0f, -0.70f, 0.94f, 0.12f, -0.46f, Gfx.TRIM);
        g.box(-0.94f, 0f, 0.46f, 0.94f, 0.12f, 0.70f, Gfx.TRIM);
        // body: an octagonal prism (flat sides, chamfered corners)
        octagon(g, a, c, 0.12f, 1.80f, Gfx.PAINT);
        // reinforcing bands
        octagon(g, a + 0.025f, c + 0.01f, 0.40f, 0.50f, Gfx.PAINT_DARK);
        octagon(g, a + 0.025f, c + 0.01f, 1.40f, 1.50f, Gfx.PAINT_DARK);
        // stepped top and the fill hatch
        octagon(g, a - 0.12f, c - 0.04f, 1.80f, 1.88f, Gfx.PAINT_LIGHT);
        g.box(-0.22f, 1.88f, -0.22f, 0.22f, 1.94f, 0.22f, Gfx.TRIM);
        g.box(-0.16f, 1.94f, -0.16f, 0.16f, 1.98f, 0.16f, Gfx.CHROME);
        // sight gauge on the front (+z): a dark tube showing the fuel level
        float z = a, gy0 = 0.62f, gy1 = 1.30f;
        g.box(-0.10f, gy0 - 0.06f, z, 0.10f, gy1 + 0.06f, z + 0.03f, Gfx.TRIM);
        float lvl = gy0 + (gy1 - gy0) * Math.max(0f, Math.min(1f, level));
        if (lvl > gy0 + 0.005f) {
            g.box(-0.06f, gy0, z + 0.03f, 0.06f, lvl, z + 0.045f, Gfx.AMBER_LIT);
        }
        if (lvl < gy1 - 0.005f) {
            g.box(-0.06f, lvl, z + 0.03f, 0.06f, gy1, z + 0.045f, Gfx.SCREEN_DARK);
        }
        // hazard plate and outlet valve
        g.box(-0.30f, 1.58f, z, 0.30f, 1.72f, z + 0.02f, Gfx.AMBER);
        g.box(0.32f, 0.20f, z, 0.50f, 0.36f, z + 0.10f, Gfx.TRIM);
        g.box(0.36f, 0.36f, z + 0.02f, 0.46f, 0.42f, z + 0.08f, Gfx.TAILLIGHT);
        // ladder up the right side (+x)
        float lx0 = a, lx1 = a + 0.08f;
        g.box(lx0, 0.12f, -0.22f, lx1, 1.88f, -0.17f, Gfx.CHROME);
        g.box(lx0, 0.12f, 0.17f, lx1, 1.88f, 0.22f, Gfx.CHROME);
        for (float y = 0.35f; y < 1.8f; y += 0.28f) {
            g.box(lx0 + 0.01f, y, -0.17f, lx1 - 0.01f, y + 0.04f, 0.17f, Gfx.CHROME);
        }
    }

    /** Octagonal prism of half-width {@code a} with corner chamfers {@code c}, from y0 to y1. */
    private static void octagon(Gfx g, float a, float c, float y0, float y1, int mat) {
        g.box(-a, y0, -a + c, a, y1, a - c, mat);
        float e = a - c;
        // front and back trapezoids
        g.hull(new float[][]{
                {-a, y0, e}, {a, y0, e}, {e, y0, a}, {-e, y0, a},
                {-a, y1, e}, {a, y1, e}, {e, y1, a}, {-e, y1, a}}, mat);
        g.hull(new float[][]{
                {-e, y0, -a}, {e, y0, -a}, {a, y0, -e}, {-a, y0, -e},
                {-e, y1, -a}, {e, y1, -a}, {a, y1, -e}, {-a, y1, -e}}, mat);
    }

    /** Gas pump model facing +z, centred on x = z = 0, 2 blocks tall. */
    static void pump(Gfx g, boolean nozzleOut) {
        g.box(-0.44f, 0f, -0.38f, 0.44f, 0.10f, 0.38f, Gfx.UNDER);             // concrete plinth
        g.box(-0.36f, 0.10f, -0.28f, 0.36f, 1.50f, 0.28f, Gfx.PAINT);           // body
        g.box(-0.37f, 0.10f, -0.29f, 0.37f, 0.22f, 0.29f, Gfx.PAINT_DARK);      // kick plate
        g.box(-0.26f, 0.30f, 0.28f, 0.26f, 0.86f, 0.295f, Gfx.PAINT_DARK);      // service door
        g.box(0.16f, 0.56f, 0.295f, 0.22f, 0.62f, 0.31f, Gfx.CHROME);           // its latch
        // display panel
        g.box(-0.30f, 0.98f, 0.28f, 0.30f, 1.44f, 0.30f, Gfx.TRIM);
        g.box(-0.25f, 1.12f, 0.30f, 0.25f, 1.38f, 0.31f, Gfx.SCREEN_DARK);
        g.box(-0.25f, 1.02f, 0.30f, -0.15f, 1.08f, 0.31f, Gfx.AMBER);           // grade buttons
        g.box(-0.05f, 1.02f, 0.30f, 0.05f, 1.08f, 0.31f, Gfx.AMBER);
        g.box(0.15f, 1.02f, 0.30f, 0.25f, 1.08f, 0.31f, Gfx.AMBER);
        // head with the lit sign band
        g.box(-0.40f, 1.50f, -0.32f, 0.40f, 1.86f, 0.32f, Gfx.WHITE);
        g.box(-0.41f, 1.62f, -0.33f, 0.41f, 1.76f, 0.33f, Gfx.PAINT);
        g.box(-0.36f, 1.86f, -0.28f, 0.36f, 1.90f, 0.28f, Gfx.TRIM);
        // holster on the right side (+x), with the nozzle hanging in it
        g.box(0.36f, 0.84f, -0.10f, 0.44f, 1.08f, 0.10f, Gfx.TRIM);
        if (!nozzleOut) {
            g.box(0.44f, 0.90f, -0.05f, 0.50f, 1.12f, 0.05f, Gfx.GLOSS_BLACK);
            g.box(0.40f, 0.80f, -0.03f, 0.46f, 0.90f, 0.03f, Gfx.CHROME);
        }
    }

    static final class Tank implements BlockEntityRenderer<FuelTankBlockEntity> {
        Tank(BlockEntityRendererFactory.Context ctx) {
        }

        @Override
        public void render(FuelTankBlockEntity be, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light, int overlay) {
            ms.push();
            ms.translate(1.0, 0.0, 1.0);
            Gfx g = new Gfx(ms, vcp, CarRenderer.TEXTURE, light, overlay, 0, false, false);
            g.setSpec(1, 0, 0xFFFFFF);
            tank(g, (float) (be.getFuel() / FuelTankBlockEntity.CAPACITY));
            g.finish();
            ms.pop();
        }

        @Override
        public boolean rendersOutsideBoundingBox(FuelTankBlockEntity be) {
            return true;
        }

        @Override
        public int getRenderDistance() {
            return 96;
        }
    }

    static final class Pump implements BlockEntityRenderer<GasPumpBlockEntity> {
        private final TextRenderer text;

        Pump(BlockEntityRendererFactory.Context ctx) {
            this.text = ctx.getTextRenderer();
        }

        @Override
        public void render(GasPumpBlockEntity be, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light, int overlay) {
            ms.push();
            ms.translate(0.5, 0.0, 0.5);
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-be.getCachedState().get(GasPumpBlock.FACING).asRotation()));
            Gfx g = new Gfx(ms, vcp, CarRenderer.TEXTURE, light, overlay, 14, false, false);
            g.setSpec(1, 0, 0xFFFFFF);
            pump(g, be.isPumping());
            g.finish();

            // the display: litres pumped (or what's in the linked tanks), drawn just in front of the dark screen
            ms.push();
            ms.translate(0.0, 1.36, 0.3125);
            float s = 1f / 220f;
            ms.scale(s, -s, s);
            int full = LightmapTextureManager.MAX_LIGHT_COORDINATE;
            String top, bottom;
            if (be.getTanks().isEmpty()) {
                top = "NO LINE";
                bottom = "connect a tank";
            } else if (be.isPumping()) {
                top = Fuel.format(be.getPumped()) + " L";
                bottom = "PUMPING";
            } else {
                top = "READY";
                bottom = Fuel.format(be.available()) + " L in tank";
            }
            text.draw(top, -text.getWidth(top) / 2f, 2, 0xFFE8A33C, false, ms.peek().getPositionMatrix(), vcp,
                    TextRenderer.TextLayerType.POLYGON_OFFSET, 0, full);
            ms.scale(0.6f, 0.6f, 0.6f);
            text.draw(bottom, -text.getWidth(bottom) / 2f, 26, 0xFF8FA0A8, false, ms.peek().getPositionMatrix(), vcp,
                    TextRenderer.TextLayerType.POLYGON_OFFSET, 0, full);
            ms.pop();
            ms.pop();
        }

        @Override
        public boolean rendersOutsideBoundingBox(GasPumpBlockEntity be) {
            return true;
        }
    }
}
