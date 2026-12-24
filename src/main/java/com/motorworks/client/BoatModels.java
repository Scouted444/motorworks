package com.motorworks.client;

import static com.motorworks.client.CarModels.U;
import static com.motorworks.client.CarModels.b;
import static com.motorworks.client.CarModels.bm;
import static com.motorworks.client.CarModels.glass;
import static com.motorworks.client.CarModels.prismZ;
import static com.motorworks.client.CarModels.taper;
import static com.motorworks.client.Gfx.*;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/**
 * Boats, in pixels (+x left, +y up, +z forward), origin on the keel. Hulls are flat panels: a V-bottom, flared
 * topsides and a bow that narrows to a stem, so no curves. The waterline sits at the type's draft.
 */
public final class BoatModels {
    private BoatModels() {
    }

    /** A hull: V-bottom (keel half-width kw at y 0, chine at cy), flared sides up to the sheer, bow from zb to the stem. */
    private static void hull(Gfx g, float zr, float zb, float zs, float chineX, float cy, float sheerX, float sy, float kw,
                             float stemY, int bottomMat, int sideMat, float wall) {
        // bottom: chine to keel, the length of the boat, then narrowing to the stem
        prismZ(g, zr, zb, new float[][]{{-chineX, cy}, {chineX, cy}, {kw, 0}, {-kw, 0}}, bottomMat);
        taper(g, zb, new float[][]{{-chineX, cy}, {chineX, cy}, {kw, 0}, {-kw, 0}},
                zs, new float[][]{{-0.8f, stemY - 6}, {0.8f, stemY - 6}, {0.4f, stemY - 8}, {-0.4f, stemY - 8}}, bottomMat);
        // topsides: one flared wall each side (open inside, for the cockpit), solid in the bow
        for (int s = 1; s >= -1; s -= 2) {
            float ci = chineX - wall, si = sheerX - wall;
            prismZ(g, zr, zb, s > 0
                    ? new float[][]{{ci, cy}, {chineX, cy}, {sheerX, sy}, {si, sy}}
                    : new float[][]{{-chineX, cy}, {-ci, cy}, {-si, sy}, {-sheerX, sy}}, sideMat);
        }
        taper(g, zb, new float[][]{{-chineX, cy}, {chineX, cy}, {sheerX, sy}, {-sheerX, sy}},
                zs, new float[][]{{-0.8f, stemY - 6}, {0.8f, stemY - 6}, {1f, stemY}, {-1f, stemY}}, sideMat);
    }

    // ===================================================================== speedboat
    // 80 px long (z -40..40), beam 34, sheer 15, waterline 6. Helm on the left, windscreen, rear bench, stern drive.

    public static void speedboat(Gfx g, float steer, float spin, boolean lamps) {
        hull(g, -40, 14, 40, 15.1f, 7, 17, 15, 3, 17, WHITE, PAINT, 1.6f);
        b(g, -13.6f, 6.9f, -39.9f, 13.6f, 7.6f, 14, WOOD);                                // teak cockpit sole
        bm(g, 15.3f, 15, -40, 17.3f, 15.6f, 14, WHITE);                                // gunwale caps
        b(g, -16, 7, -40.6f, 16, 15, -40, WHITE);                                      // transom
        b(g, -15.5f, 13, -40, 15.5f, 15.4f, -31, WHITE);                               // engine hatch / sun pad
        b(g, -14, 15.4f, -39, 14, 16.4f, -32, LEATHER);
        b(g, -15, 5.5f, -45, 15, 6.5f, -40.6f, WOOD);                                  // swim platform
        // stern drive and its propeller (spins with the engine)
        b(g, -2, 0.5f, -46, 2, 7, -42, GLOSS_BLACK);
        b(g, -0.6f, 2, -46.6f, 0.6f, 3.2f, -46, SILVER);
        prop(g, 0, 2.6f, -47, 3.2f, spin * 3f);
        // console, windscreen, wheel and throttle
        b(g, -13.6f, 7.6f, 11, 13.6f, 19, 15, DASH);
        b(g, -13.6f, 19, 11, 13.6f, 19.6f, 15, DASHPAD);
        b(g, 5, 18.2f, 11.6f, 10, 19.3f, 13, GAUGE);
        b(g, -1.2f, 19.6f, 8.6f, 1.2f, 20.6f, 9.8f, GLOSS_BLACK);                     // throttle lever
        b(g, -0.6f, 20.6f, 8.8f, 0.6f, 22, 9.6f, CHROME);
        g.bar(14 * U, 15.4f * U, 15 * U, 12.5f * U, 23 * U, 11 * U, 1.2f * U, 1.2f * U, CHROME);
        g.bar(-14 * U, 15.4f * U, 15 * U, -12.5f * U, 23 * U, 11 * U, 1.2f * U, 1.2f * U, CHROME);
        glass(g, new float[]{-14, 15.4f, 15}, new float[]{14, 15.4f, 15}, new float[]{12.5f, 23, 11}, new float[]{-12.5f, 23, 11});
        g.steeringWheel(0.45f, 1.36f, 0.62f, 30f, steer);
        b(g, 6.6f, 17, 10, 7.8f, 21.4f, 11, GLOSS_BLACK);                              // wheel column
        // helm and companion seats, rear bench
        for (int s = 1; s >= -1; s -= 2) {
            float x0 = s > 0 ? 3 : -11.5f, x1 = s > 0 ? 11.5f : -3;
            b(g, x0 + 1, 7.6f, 1.5f, x1 - 1, 9.5f, 7.5f, GLOSS_BLACK);                // pedestal
            b(g, x0, 9.5f, 0.5f, x1, 12, 8.5f, LEATHER);
            b(g, x0, 12, -0.5f, x1, 20, 1.5f, LEATHER);
        }
        b(g, -13.6f, 7.6f, -27, 13.6f, 12, -17, LEATHER);
        b(g, -13.6f, 12, -30, 13.6f, 19, -27, LEATHER);
        // deck hardware and lights
        bm(g, 15.8f, 15.6f, -36, 16.8f, 16.4f, -32, CHROME);                           // cleats
        bm(g, 15.8f, 15.6f, 6, 16.8f, 16.4f, 10, CHROME);
        b(g, -0.8f, 17, 36, 0.8f, 18.6f, 38, lamps ? HEADLIGHT : LENS);               // bow light
        b(g, 16.9f, 13.6f, 9, 17.4f, 14.6f, 12, TAILLIGHT);                            // port (red)
        b(g, -17.4f, 13.6f, 9, -16.9f, 14.6f, 12, LENS);                               // starboard
        b(g, -0.6f, 19, -40.8f, 0.6f, 25, -40, SILVER);                                // stern light pole
        b(g, -1, 25, -41.2f, 1, 26.4f, -39.6f, lamps ? HEADLIGHT : LENS);
    }

    /** A two-bladed propeller at (x, y, z) px, radius r px, turned by spin degrees. */
    private static void prop(Gfx g, float x, float y, float z, float r, float spin) {
        MatrixStack ms = g.stack();
        ms.push();
        ms.translate(x * U, y * U, z * U);
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(spin));
        b(g, -0.7f, -r, -0.4f, 0.7f, r, 0.4f, SILVER);
        b(g, -r * 0.7f, -0.6f, -0.3f, r * 0.7f, 0.6f, 0.3f, SILVER);
        b(g, -0.8f, -0.8f, -0.8f, 0.8f, 0.8f, 0.6f, GLOSS_BLACK);
        ms.pop();
    }

    // ===================================================================== sailboat
    // 88 px long (z -44..44), beam 36, sheer 14, waterline 9. Fin keel, cockpit aft, cabin trunk, mast at z 12.

    public static void sailboat(Gfx g, float steer, float boomDeg, boolean jibLeft, float vaneDeg, float draw, boolean lamps) {
        hull(g, -44, 18, 44, 16, 6, 18, 14, 4, 15.5f, WHITE, PAINT, 1.4f);
        b(g, -1.5f, 0, -12, 1.5f, 4.5f, 6, PAINT_DARK);                           // fin keel (dips below the hull)
        b(g, -2.5f, -0.8f, -14, 2.5f, 1.5f, 8, GLOSS_BLACK);                          // ballast bulb
        b(g, -0.8f, 1, -47, 0.8f, 9, -43, PAINT_DARK);                                 // rudder
        b(g, -14.6f, 5.9f, -43.9f, 14.6f, 8.5f, -12, WOOD);                               // cockpit sole
        b(g, -16, 6, -44.6f, 16, 14, -44, WHITE);                                      // transom
        bm(g, 14.6f, 14, -44, 16.6f, 14.6f, 18, WHITE);                                // gunwale caps
        // cockpit benches with cushions
        bm(g, 9, 8.5f, -36, 14.6f, 12.5f, -8, WHITE);
        bm(g, 9.4f, 12.5f, -35.6f, 14.4f, 13.4f, -8.4f, LEATHER);
        b(g, -7, 8.5f, -40, 7, 12.5f, -33, WHITE);                                     // helm seat
        b(g, -6.6f, 12.5f, -39.6f, 6.6f, 13.4f, -33.4f, LEATHER);
        // wheel on its pedestal
        b(g, -1, 8.5f, -30, 1, 19, -28, SILVER);
        g.steeringWheel(0f, 1.30f, -1.85f, 80f, steer);
        // cabin trunk with portlights, side decks either side of it
        b(g, -12, 6, -12, 12, 21, 17, WHITE);
        b(g, -12.5f, 21, -12.5f, 12.5f, 22, 17.5f, WOOD);                             // teak top
        bm(g, 12, 6, -12, 14.6f, 14, 18, WHITE);
        for (float z : new float[]{-6, 2, 10}) {
            CarModels.xpM(g, 12, z - 2.5f, 15, z + 2.5f, 18, GLASS, 1);
        }
        CarModels.zp(g, 17, 1, -8, 15, 8, 19, GLASS, 1);
        b(g, -4, 14, -12.6f, 4, 21, -12, PAINT_DARK);                                  // companionway hatch
        // mast and boom (the boom swings out to leeward as the sail fills)
        b(g, -1, 22, 11, 1, 120, 13, SILVER);
        b(g, -1.6f, 120, 10.4f, 1.6f, 121, 13.6f, GLOSS_BLACK);
        MatrixStack ms = g.stack();
        ms.push();
        ms.translate(0, 121 * U, 12 * U);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(vaneDeg));
        b(g, -0.3f, 0, -4, 0.3f, 1.4f, 2, AMBER);                                      // masthead wind vane
        b(g, -0.6f, 0, -4.6f, 0.6f, 2.4f, -3.4f, AMBER);
        ms.pop();
        ms.push();
        ms.translate(0, 30 * U, 11 * U);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(boomDeg));
        b(g, -0.8f, -1, -48, 0.8f, 1, 0, SILVER);                                      // boom
        sail(g, new float[]{0, 1.2f, -0.5f}, new float[]{0, 89, -0.5f}, new float[]{0, 1.2f, -47}, draw);
        ms.pop();
        // jib: from the stemhead up the forestay, its clew sheeted to the leeward side deck
        float cx = jibLeft ? 9 : -9;
        sail(g, new float[]{0, 16, 42}, new float[]{0, 104, 13.5f}, new float[]{cx * (0.4f + 0.6f * draw), 18, 15}, draw);
        g.bar(0, 15.5f * U, 43 * U, 0, 112 * U, 13 * U, 0.5f * U, 0.5f * U, SILVER);   // forestay
        // lights
        b(g, -0.8f, 15.5f, 40, 0.8f, 17, 42, lamps ? HEADLIGHT : LENS);
        b(g, -1, 112, 13, 1, 113.4f, 14.4f, lamps ? HEADLIGHT : LENS);                 // steaming light
    }

    /** A flat triangular sail (both faces), corners tack, head, clew in px; it bellies out a touch as it draws. */
    private static void sail(Gfx g, float[] tack, float[] head, float[] clew, float draw) {
        float[] mid = {(tack[0] + head[0] + clew[0]) / 3f, (tack[1] + head[1] + clew[1]) / 3f, (tack[2] + head[2] + clew[2]) / 3f};
        float belly = 1.5f + 3.5f * draw;
        // the belly: the middle of the sail pushed out sideways (a shallow pyramid, still flat faces)
        float side = clew[0] >= 0 ? 1 : -1;
        if (Math.abs(clew[0]) < 0.5f) {
            side = 1;
        }
        float[] m = {mid[0] + side * belly, mid[1], mid[2]};
        tri(g, tack, head, m);
        tri(g, head, clew, m);
        tri(g, clew, tack, m);
    }

    private static void tri(Gfx g, float[] a, float[] b, float[] c) {
        float[][] v = {{a[0] * U, a[1] * U, a[2] * U}, {b[0] * U, b[1] * U, b[2] * U}, {c[0] * U, c[1] * U, c[2] * U}, {c[0] * U, c[1] * U, c[2] * U}};
        float ux = v[1][0] - v[0][0], uy = v[1][1] - v[0][1], uz = v[1][2] - v[0][2];
        float wx = v[2][0] - v[0][0], wy = v[2][1] - v[0][1], wz = v[2][2] - v[0][2];
        float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-6f) {
            return;
        }
        float[] n = {nx / len, ny / len, nz / len}, nb = {-n[0], -n[1], -n[2]};
        g.quadN(WHITE, v, new float[][]{n, n, n, n});
        float[][] back = {v[0], v[2], v[1], v[1]};
        g.quadN(WHITE, back, new float[][]{nb, nb, nb, nb});
    }

    // ===================================================================== small motor yacht
    // 128 px long (z -64..64), beam 52, main deck at 20 with bulwarks to 24 and rails to 30, raised foredeck at 24,
    // a cabin (z -22..26) with the helm inside, aft deck benches, swim platform and boarding steps at the stern.

    public static void yacht(Gfx g, float steer, float door, boolean lamps) {
        hull(g, -64, 30, 64, 24, 12, 26, 24, 6, 26, WHITE, WHITE, 1.4f);
        b(g, -22.6f, 12, -64, 22.6f, 20, 30, WHITE);                                   // fill up to the main deck
        CarModels.yp(g, 20, -22.6f, -64, 22.6f, -22, WOOD, 1);                          // teak aft deck
        b(g, -22.6f, 12, 30, 22.6f, 24, 48, WHITE);                                    // raised foredeck
        b(g, -14, 12, 48, 14, 24, 58, WHITE);
        b(g, -22.6f, 20, 28, 22.6f, 24, 30, WHITE);                                    // step up to it
        bm(g, 24.6f, 23, -63.9f, 26.4f, 24.6f, 30, PAINT);                                // painted sheer stripe / caps
        prismZ(g, -64, 30, new float[][]{{25.2f, 17}, {25.9f, 17}, {26.1f, 19}, {25.4f, 19}}, PAINT);   // boot top stripe (left)
        prismZ(g, -64, 30, new float[][]{{-25.9f, 17}, {-25.2f, 17}, {-25.4f, 19}, {-26.1f, 19}}, PAINT);
        b(g, -24, 12, -64.6f, 24, 24, -64, WHITE);                                     // transom
        // transom gate, boarding steps and swim platform
        b(g, -26, 20, -64, -8, 24, -62, WHITE);
        b(g, 8, 20, -64, 26, 24, -62, WHITE);
        b(g, -8, 9, -68, 8, 13, -66, WOOD);
        b(g, -8, 9, -66, 8, 17, -64, WOOD);
        b(g, -18, 7, -72, 18, 9, -64, WOOD);
        // rails: posts and a top rail round the main deck and the bow
        for (int s = 1; s >= -1; s -= 2) {
            for (float z = -60; z <= 28; z += 11) {
                b(g, s * 25.6f - 0.6f, 24, z, s * 25.6f + 0.6f, 30, z + 1.2f, SILVER);
            }
            b(g, s * 25.6f - 0.7f, 29.4f, -62, s * 25.6f + 0.7f, 30.4f, 30, SILVER);
            g.bar(s * 25.6f * U, 30 * U, 30 * U, s * 20 * U, 34 * U, 48 * U, 1.2f * U, 1.2f * U, SILVER);
            g.bar(s * 20 * U, 34 * U, 48 * U, s * 6 * U, 34 * U, 62 * U, 1.2f * U, 1.2f * U, SILVER);
            g.bar(s * 6 * U, 34 * U, 62 * U, 0, 34 * U, 64 * U, 1.2f * U, 1.2f * U, SILVER);
            b(g, s * 8 - 0.7f, 24, -62.6f, s * 8 + 0.7f, 30.4f, -61.4f, SILVER);        // gate posts
            b(g, Math.min(s * 8, s * 25.6f), 29.4f, -62.6f, Math.max(s * 8, s * 25.6f), 30.4f, -61.4f, SILVER);
        }
        b(g, -12, 24, 34, 12, 28, 50, LEATHER);                                        // foredeck sun pad
        b(g, -1.2f, 24, 56, 1.2f, 26, 62, SILVER);                                     // anchor roller
        // cabin: walls, big side windows, windscreen, roof with an overhang; door in the back wall
        b(g, 14, 20, -22, 15, 52, 26, WHITE);
        b(g, -15, 20, -22, -14, 52, 26, WHITE);
        b(g, -15, 20, 25, 15, 34, 26, WHITE);
        b(g, -15, 48, 25, 15, 52, 26, WHITE);
        bm(g, 13, 34, 25, 15, 48, 26, WHITE);
        glass(g, new float[]{13, 34, 25.5f}, new float[]{-13, 34, 25.5f}, new float[]{-13, 48, 25.5f}, new float[]{13, 48, 25.5f});
        CarModels.xpM(g, 15, -16, 34, 20, 46, GLASS, 1);
        b(g, -15, 20, -22, -8, 52, -21, WHITE);
        b(g, 8, 20, -22, 15, 52, -21, WHITE);
        b(g, -8, 50, -22, 8, 52, -21, WHITE);
        b(g, -16, 52, -26, 16, 54, 28, WHITE);                                         // roof
        b(g, -3, 54, 4, 3, 64, 7, SILVER);                                             // radar mast
        b(g, -6, 64, 2, 6, 65.4f, 9, GLOSS_BLACK);
        b(g, -1, 65.4f, 4.5f, 1, 67, 6.5f, lamps ? HEADLIGHT : LENS);
        // the cabin door: hinged on its left edge, swinging out onto the aft deck
        MatrixStack ms = g.stack();
        ms.push();
        ms.translate(8 * U, 0, -22 * U);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-door * 95f));
        ms.translate(-8 * U, 0, 22 * U);
        b(g, -8, 20, -22, 8, 50, -21, WHITE);
        glass(g, new float[]{-6, 34, -22.05f}, new float[]{6, 34, -22.05f}, new float[]{6, 47, -22.05f}, new float[]{-6, 47, -22.05f});
        b(g, -6.5f, 33, -22.6f, -5, 34, -22, CHROME);                                  // handle
        ms.pop();
        // inside: dash across the front, helm and companion seats, settee on the right
        b(g, -13, 20, 22, 13, 35, 25, DASH);
        b(g, -13, 35, 21, 13, 36, 25, DASHPAD);
        b(g, 2.4f, 33.5f, 21.4f, 10.4f, 35, 22, GAUGE);
        g.steeringWheel(0.40f, 2.38f, 1.31f, 30f, steer);
        for (int s = 1; s >= -1; s -= 2) {
            float x0 = s > 0 ? 2 : -10.8f, x1 = s > 0 ? 10.8f : -2;
            b(g, x0 + 1, 20, 12, x1 - 1, 23.5f, 18, GLOSS_BLACK);
            b(g, x0, 23.5f, 11, x1, 27.3f, 19, LEATHER);
            b(g, x0, 27.3f, 10, x1, 36, 12, LEATHER);
        }
        b(g, -14, 20, -18, -3, 24, 4, WOOD);                                           // settee
        b(g, -14, 24, -18, -3, 27.3f, 4, LEATHER);
        b(g, -14, 27.3f, -18, -12.5f, 36, 4, LEATHER);
        b(g, -14, 20, -21, 14, 20.4f, 21, CARPET);
        b(g, -14, 51.6f, -21, 14, 52, 25, HEADLINER);
        // aft deck benches either side of the walkway
        for (int s = 1; s >= -1; s -= 2) {
            float x0 = s > 0 ? 6 : -22.6f, x1 = s > 0 ? 22.6f : -6;
            b(g, x0, 20, -58, x1, 27.3f, -46, LEATHER);
            b(g, x0, 27.3f, -60, x1, 36, -58, LEATHER);
        }
        // side lights and the stern light
        b(g, 26.2f, 22, 22, 26.8f, 23.4f, 27, TAILLIGHT);
        b(g, -26.8f, 22, 22, -26.2f, 23.4f, 27, LENS);
        b(g, -1, 24, -64.8f, 1, 25.4f, -64.2f, lamps ? HEADLIGHT : LENS);
        // twin props and rudders under the stern
        for (int s = 1; s >= -1; s -= 2) {
            b(g, s * 8 - 0.8f, 0.5f, -66, s * 8 + 0.8f, 6, -61, PAINT_DARK);
            prop(g, s * 8, 3, -60, 3.5f, 0);
        }
    }

    // ===================================================================== jet ski
    // 34 px long (z -17..17), hull 20 wide, deck 8, seat top 13, bars at 17 (they turn with the steering).

    public static void jetSki(Gfx g, float steer, boolean lamps) {
        prismZ(g, -17, 6, new float[][]{{-10, 4}, {10, 4}, {3, 0}, {-3, 0}}, WHITE);
        taper(g, 6, new float[][]{{-10, 4}, {10, 4}, {3, 0}, {-3, 0}}, 18, new float[][]{{-1, 7}, {1, 7}, {0.5f, 5}, {-0.5f, 5}}, WHITE);
        prismZ(g, -17, 6, new float[][]{{-10, 4}, {10, 4}, {10, 8}, {-10, 8}}, PAINT);
        taper(g, 6, new float[][]{{-10, 4}, {10, 4}, {9, 11}, {-9, 11}}, 18, new float[][]{{-1, 7}, {1, 7}, {1, 9.5f}, {-1, 9.5f}}, PAINT);
        bm(g, 7.5f, 8, -16, 10, 9.5f, 6, PAINT_DARK);                                  // footwell gunwales
        b(g, -7.5f, 7.9f, -16, 7.5f, 8.2f, 5, FLOOR_MAT);                              // footwell mats
        b(g, -3.5f, 8, -15, 3.5f, 11.5f, 4, PAINT);                                    // seat column
        b(g, -3, 11.5f, -14, 3, 13, 2, SEAT);
        b(g, -3.6f, 9, -17.4f, 3.6f, 12, -15, PAINT_DARK);                             // grab handle at the back
        b(g, -1.5f, 1, -18.2f, 1.5f, 3.5f, -16.6f, GLOSS_BLACK);                       // jet nozzle
        // handlebar pod turns with the steering
        b(g, -3, 8, 2, 3, 12, 6, PAINT_DARK);
        MatrixStack ms = g.stack();
        ms.push();
        ms.translate(0, 0, 5 * U);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(steer * 0.8f));
        ms.translate(0, 0, -5 * U);
        b(g, -2, 12, 3, 2, 15.5f, 7, GLOSS_BLACK);
        b(g, -7, 16.2f, 6.2f, 7, 17.2f, 7.4f, SILVER);                                 // bar
        bm(g, 5.2f, 15.9f, 6, 7.8f, 17.5f, 7.6f, GLOSS_BLACK);                         // grips
        b(g, -1.6f, 15.5f, 6.4f, 1.6f, 17, 8.4f, GAUGE);
        ms.pop();
        b(g, -2, 11, 10, 2, 11.6f, 14, lamps ? HEADLIGHT : LENS);
    }
}
