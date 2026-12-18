package com.motorworks.client;

import static com.motorworks.client.CarModels.b;
import static com.motorworks.client.CarModels.bm;
import static com.motorworks.client.CarModels.glass;
import static com.motorworks.client.Gfx.*;

import com.motorworks.TrailerType;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/**
 * Trailer bodies, in pixels like the cars (+x left, +y up, +z forward), origin on the ground under the axle(s).
 * Straight edges, chunky parts: an A-frame tongue with a coupler and jack, painted frames, wooden decks.
 */
public final class TrailerModels {
    private TrailerModels() {
    }

    public static void draw(Gfx g, TrailerType type, float spin, float door) {
        switch (type) {
            case UTILITY -> {
                wheels(g, 0.30f, 16f, 3.5f, new float[]{0}, spin);
                utility(g);
            }
            case CAMPER -> {
                wheels(g, 0.35f, 13.5f, 4f, new float[]{0}, spin);
                camper(g, door);
            }
            case HAULER -> {
                wheels(g, 0.33f, 15.5f, 4f, new float[]{7.5f, -7.5f}, spin);
                hauler(g);
            }
        }
    }

    private static void wheels(Gfx g, float r, float x, float w, float[] zs, float spin) {
        MatrixStack ms = g.stack();
        for (float z : zs) {
            for (int side : new int[]{1, -1}) {
                ms.push();
                ms.translate(side * x / 16f, r, z / 16f);
                ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(spin));
                g.blockWheel(side, r, w / 16f, 0, SILVER);
                ms.pop();
            }
        }
    }

    /** A-frame tongue from the front of the body to the coupler at {@code tip}, with a crank jack. */
    private static void tongue(Gfx g, float front, float tip, float y, float half) {
        b(g, -1.5f, y, front, 1.5f, y + 2.5f, tip - 2, GLOSS_BLACK);                // centre beam
        b(g, -half, y, front - 1, half, y + 2.5f, front + 2, GLOSS_BLACK);            // cross member
        for (float z = front + 2, x = half; z < tip - 4; z += 2, x = Math.max(1.5f, x - (half - 1.5f) * 2 / (tip - 4 - front))) {
            bm(g, 1.5f, y, z, x, y + 2.5f, z + 2, GLOSS_BLACK);                       // the A, stepped like a staircase
        }
        b(g, -2.2f, y - 0.5f, tip - 3, 2.2f, y + 3.5f, tip, SILVER);                  // coupler
        b(g, -1.4f, y + 3.5f, tip - 2.4f, 1.4f, y + 4.3f, tip - 0.6f, GLOSS_BLACK);   // latch
        float jz = front + (tip - front) * 0.45f;
        b(g, -1.2f, 0.8f, jz, 1.2f, y + 5, jz + 2.4f, SILVER);                        // jack
        b(g, -2, 0, jz - 0.8f, 2, 0.8f, jz + 3.2f, GLOSS_BLACK);                      // its foot
        b(g, -0.6f, y + 5, jz + 0.6f, 2.6f, y + 5.8f, jz + 1.8f, GLOSS_BLACK);        // crank
    }

    private static void tailLights(Gfx g, float z, float y, float x) {
        bm(g, x - 3.5f, y, z - 0.3f, x, y + 2, z, TAILLIGHT);
        bm(g, x - 5.5f, y, z - 0.3f, x - 3.5f, y + 2, z, AMBER);
    }

    // ===================================================================== utility trailer
    // Open box 28 x 32 px on one axle, wooden floor, painted 7 px sides, drop tailgate, fenders over the wheels.

    private static void utility(Gfx g) {
        b(g, -12, 6.5f, -17.1f, 12, 7.9f, 13.9f, UNDER);                                  // chassis
        b(g, -13, 8, -16.2f, 13, 9.5f, 13, WOOD);                                   // floor
        bm(g, 13, 8, -17.6f, 14.5f, 16.5f, 14.4f, PAINT);                              // sides
        bm(g, 13, 16.5f, -17.6f, 14.8f, 17.3f, 14.4f, PAINT_DARK);                     // top rails
        b(g, -13, 8, 13, 13, 16.5f, 14.4f, PAINT);                                     // front wall
        b(g, -13, 16.5f, 13, 13, 17.3f, 14.4f, PAINT_DARK);
        b(g, -13, 8, -17.6f, 13, 15.5f, -16.2f, PAINT);                                // tailgate
        b(g, -13, 15.5f, -17.6f, 13, 16.3f, -16.2f, PAINT_DARK);
        bm(g, 14.5f, 9.8f, -6, 18.2f, 11, 6, PAINT_DARK);                              // fenders
        bm(g, 14.5f, 6.8f, 5.2f, 18.2f, 9.8f, 6, PAINT_DARK);
        bm(g, 14.5f, 6.8f, -6, 18.2f, 9.8f, -5.2f, PAINT_DARK);
        tailLights(g, -17.6f, 10, 12.5f);
        tongue(g, 14.4f, 30.4f, 6.4f, 11);
    }

    // ===================================================================== camper trailer
    // A small travel trailer: white box with a body-colour band, windows on every side, a door on the kerb side
    // (-x) that swings out on its front hinge, and inside a rear bed, a kitchen (right) and a dinette (left).

    private static final float W = 17.6f, R = -35.2f, F = 25.6f, FL = 12, TOP = 45f;

    private static void camper(Gfx g, float door) {
        b(g, -10, 8, R + 1, 10, FL, F - 1, UNDER);                                     // chassis
        b(g, -W, FL, R, W, FL + 1, F, WOOD);                                           // floor
        b(g, -W, TOP, R, W, TOP + 1, F, WHITE);                                        // roof
        b(g, -8, TOP + 1, -14, 8, TOP + 4, -2, SILVER);                                // roof vent / AC
        b(g, -7, TOP + 4, -13, 7, TOP + 4.4f, -3, GRILLE);

        // left wall (+x), window z -14..2, y 24..33
        wall(g, 1, R, F, -14, 2);
        // right wall (-x): door z -6..10 (a block wide, tall enough to walk through), window z -26..-12
        b(g, -W, FL + 1, R, -W + 1, TOP, -26, WHITE);
        b(g, -W, FL + 1, -26, -W + 1, 24, -12, WHITE);
        b(g, -W, 33, -26, -W + 1, TOP, -12, WHITE);
        b(g, -W, FL + 1, -12, -W + 1, TOP, -6, WHITE);
        b(g, -W, 43, -6, -W + 1, TOP, 10, WHITE);                                      // over the door
        b(g, -W, FL + 1, 10, -W + 1, TOP, F, WHITE);
        glass(g, new float[]{-W + 0.5f, 24, -12}, new float[]{-W + 0.5f, 24, -26}, new float[]{-W + 0.5f, 33, -26}, new float[]{-W + 0.5f, 33, -12});
        // front wall, window x -10..10 y 26..33, a black stone guard below
        b(g, -W, FL + 1, F - 1, W, 26, F, WHITE);
        b(g, -W, 33, F - 1, W, TOP, F, WHITE);
        bm(g, 10, 26, F - 1, W, 33, F, WHITE);
        glass(g, new float[]{10, 26, F - 0.5f}, new float[]{-10, 26, F - 0.5f}, new float[]{-10, 33, F - 0.5f}, new float[]{10, 33, F - 0.5f});
        b(g, -W, FL, F, W, 22, F + 0.6f, GLOSS_BLACK);
        // rear wall, window x -8..8 y 27..33
        b(g, -W, FL + 1, R, W, 27, R + 1, WHITE);
        b(g, -W, 33, R, W, TOP, R + 1, WHITE);
        bm(g, 8, 27, R, W, 33, R + 1, WHITE);
        glass(g, new float[]{-8, 27, R + 0.5f}, new float[]{8, 27, R + 0.5f}, new float[]{8, 33, R + 0.5f}, new float[]{-8, 33, R + 0.5f});
        tailLights(g, R, 15, 16.5f);

        // body-colour band and skirt
        bm(g, W, 18, R, W + 0.4f, 20.5f, F, PAINT);
        b(g, -W - 0.4f, 18, R, -W, 20.5f, -6, PAINT);
        b(g, -W - 0.4f, 18, 10, -W, 20.5f, F, PAINT);
        b(g, -W, 18, F + 0.6f, W, 20.5f, F + 1, PAINT);
        b(g, -W, 18, R - 0.4f, W, 20.5f, R, PAINT);
        bm(g, W - 1, 9, -7, W, FL, 7, GLOSS_BLACK);                                    // wheel-arch skirts behind the tyres

        // inside: bed across the back
        b(g, -W + 1, FL + 1, R + 1, W - 1, 19, -20, WOOD);
        b(g, -W + 1.5f, 19, R + 1.5f, W - 1.5f, 22, -21, HEADLINER);
        b(g, -W + 1.5f, 22, -30, W - 1.5f, 22.5f, -21, PAINT);                        // blanket
        b(g, -14, 22, R + 2, -2, 23.5f, R + 5, WHITE);                                 // pillows
        b(g, 2, 22, R + 2, 14, 23.5f, R + 5, WHITE);
        // kitchen, front right
        b(g, -W + 1, FL + 1, 12, -8, 25, F - 1, WOOD);
        b(g, -W + 1, 25, 12, -7.5f, 25.6f, F - 1, SILVER);
        b(g, -15, 25.6f, 18, -10, 25.8f, 23, GLOSS_BLACK);                             // hob
        b(g, -15, 25.2f, 13, -11, 25.7f, 16.5f, CHROME);                               // sink
        b(g, -W + 1, 34, 12, -11, TOP, F - 1, WOOD);                                   // cupboards
        // dinette, front left: two benches facing each other and a table
        b(g, 6, FL + 1, 19.5f, W - 1, 18, F - 1, LEATHER);
        b(g, 6, 18, 22.5f, W - 1, 28, F - 1, LEATHER);
        b(g, 6, FL + 1, 0, W - 1, 18, 5, LEATHER);
        b(g, 6, 18, 0, W - 1, 28, 1.6f, LEATHER);
        b(g, 6, 21, 8, W - 1, 22, 17, WOOD);
        b(g, 10.5f, FL + 1, 11.5f, 12.5f, 21, 13.5f, SILVER);
        b(g, -W + 1, TOP - 0.4f, R + 1, W - 1, TOP, F - 1, HEADLINER);                // ceiling
        for (float z : new float[]{-24, -6, 14}) {
            b(g, -2, TOP - 0.8f, z, 2, TOP - 0.4f, z + 3, LENS);
        }

        // the door, hinged on its front edge, swinging out to the kerb
        b(g, -W - 3, 6, -5, -W, 7, 9, TREAD);                                         // entry step
        b(g, -W - 1, 7, -5, -W, FL, -4, UNDER);
        b(g, -W - 1, 7, 8, -W, FL, 9, UNDER);
        MatrixStack ms = g.stack();
        ms.push();
        ms.translate(-W / 16f, 0, 10 / 16f);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(door * 80f));
        ms.translate(W / 16f, 0, -10 / 16f);
        b(g, -W, FL + 1, -6, -W + 1, 43, 10, WHITE);
        b(g, -W - 0.4f, 18, -6, -W, 20.5f, 10, PAINT);
        b(g, -W + 1, 24, -5, -W + 1.3f, 25, -3, CHROME);                               // inside handle
        b(g, -W - 0.5f, 25, -5, -W, 26, -3, CHROME);                                   // outside handle
        b(g, -W - 0.2f, 30, -4, -W + 1.2f, 31, 8, WHITE);                              // window frame
        b(g, -W - 0.2f, 37, -4, -W + 1.2f, 38, 8, WHITE);
        glass(g, new float[]{-W + 0.5f, 31, 8}, new float[]{-W + 0.5f, 31, -4}, new float[]{-W + 0.5f, 37, -4}, new float[]{-W + 0.5f, 37, 8});
        ms.pop();

        b(g, -4, 9.5f, F + 3, 4, 16, F + 8, WHITE);                                    // propane bottles on the tongue
        b(g, -3, 16, F + 4, 3, 17, F + 7, SILVER);
        tongue(g, F, 41.6f, 7.5f, 12);
    }

    /** A plain side wall at x = side * W, with one window between z0 and z1. */
    private static void wall(Gfx g, int side, float r, float f, float z0, float z1) {
        float xo = side * W, xi = side * (W - 1);
        float x0 = Math.min(xo, xi), x1 = Math.max(xo, xi);
        b(g, x0, FL + 1, r, x1, TOP, z0, WHITE);
        b(g, x0, FL + 1, z0, x1, 24, z1, WHITE);
        b(g, x0, 33, z0, x1, TOP, z1, WHITE);
        b(g, x0, FL + 1, z1, x1, TOP, f, WHITE);
        float xg = side * (W - 0.5f);
        glass(g, new float[]{xg, 24, z0}, new float[]{xg, 24, z1}, new float[]{xg, 33, z1}, new float[]{xg, 33, z0});
    }

    // ===================================================================== car hauler
    // Flat deck on tandem axles: steel frame rails in paint, wooden deck boards, a headboard, stowed ramps at the back.

    private static void hauler(Gfx g) {
        float r = -48, f = 25.6f;
        b(g, -13, 7, r + 0.5f, 13, 9.4f, f - 0.5f, UNDER);                                           // chassis
        bm(g, 15.4f, 9.5f, r, 18.4f, 12, f, PAINT);                                    // frame rails
        b(g, -15.4f, 9.5f, r + 2, 15.4f, 11.5f, f - 2, WOOD);                                  // deck boards
        b(g, -18.4f, 9.5f, r, 18.4f, 12, r + 2, PAINT);                                // rear cross rail
        b(g, -18.4f, 9.5f, f - 2, 18.4f, 12, f, PAINT);
        b(g, -18.4f, 12, f - 1.6f, 18.4f, 22, f, PAINT);                               // headboard
        b(g, -18.4f, 22, f - 1.6f, 18.4f, 23, f, PAINT_DARK);
        bm(g, 8, 12, r, 14, 24, r + 1.5f, SILVER);                                     // ramps, stowed upright
        bm(g, 8, 23, r + 1.5f, 14, 24, r + 2.5f, SILVER);
        bm(g, 15.4f, 8, -2, 18.4f, 9.5f, 2, PAINT_DARK);                            // spring hangers over the tandem
        tailLights(g, r, 9.8f, 18);
        tongue(g, f, 41.6f, 6.9f, 12.5f);
    }
}
