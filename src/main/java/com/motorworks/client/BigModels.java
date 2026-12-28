package com.motorworks.client;

import static com.motorworks.client.CarModels.U;
import static com.motorworks.client.CarModels.archCorners;
import static com.motorworks.client.CarModels.archTrimM;
import static com.motorworks.client.CarModels.b;
import static com.motorworks.client.CarModels.bm;
import static com.motorworks.client.CarModels.glass;
import static com.motorworks.client.CarModels.glassM;
import static com.motorworks.client.CarModels.postM;
import static com.motorworks.client.CarModels.prismZ;
import static com.motorworks.client.CarModels.taper;
import static com.motorworks.client.CarModels.xpM;
import static com.motorworks.client.CarModels.yp;
import static com.motorworks.client.CarModels.zp;
import static com.motorworks.client.CarModels.zpM;
import static com.motorworks.client.Gfx.*;

import com.motorworks.CarType;

/**
 * The second family of bodies: a two-door coupe, a six-seat minivan, a box truck, a school bus and a class-C motorhome.
 * Same rules as CarModels: pixels (1/16 block), +x left, +y up, +z forward, straight edges only.
 */
final class BigModels {
    private BigModels() {
    }

    // ===================================================================== coupe
    // A long-bonnet two-door hardtop: the sedan's nose and tail, a lower pillarless glasshouse with a wide sloping
    // C-pillar and a small quarter light, and one long door each side. Belt 15, roof 23..24.5.

    static void coupe(Gfx g) {
        CarModels.sedanNose(g, 2);
        b(g, -15, 12, -30, 15, 15.5f, -14, PAINT);
        b(g, -15, 3, -30, 15, 12, -28, PAINT);
        taper(g, -30, new float[][]{{-15, 3}, {15, 3}, {15, 15.5f}, {-15, 15.5f}}, -33.5f, new float[][]{{-14, 3.5f}, {14, 3.5f}, {14, 14}, {-14, 14}}, PAINT);
        b(g, -9.9f, 3.1f, -28, 9.9f, 11.9f, -14, UNDER);
        archCorners(g, -21, 7, 12, 2.5f, 10, 15, PAINT);
        bm(g, 10, 3, -14, 12, 12, -13.5f, PAINT);
        bm(g, 12, 3, -14, 15, 15, 14, PAINT);

        prismZ(g, -11, 4, new float[][]{{-11.5f, 23}, {11.5f, 23}, {10.5f, 24.5f}, {-10.5f, 24.5f}}, PAINT);
        postM(g, new float[]{12.5f, 15, 14}, new float[]{11, 23, 4}, 2, 1.5f, PAINT);                // A
        postM(g, new float[]{12.5f, 15.5f, -17.5f}, new float[]{11, 23, -8.5f}, 2, 2.5f, PAINT);      // wide C

        coupeTails(g);
        Dress.rearPlate(g, -33.5f, 0, 6.6f, 3);
        zp(g, -33.5f, -1, -1, 13.2f, 1, 14, BADGE, 0);
        yp(g, 15.5f, -12, -19, 12, -14, DOORCARD, 0);

        xpM(g, 15, -9.25f, 4.5f, -8.75f, 14.5f, PAINT_DARK, 0);
        xpM(g, 15, -14, 14.5f, 14, 15, CHROME, 0);

        CarModels.Cab c = new CarModels.Cab();
        c.z0 = -14 * U; c.z1 = 14 * U;
        c.yFloor = 5 * U; c.yBelt = 15 * U; c.w = 12 * U;
        c.yHead = 23 * U; c.hz0 = -0.66f; c.hz1 = 0.22f; c.hw = 0.66f;
        c.dashTop = 0.97f; c.cushionTop = 0.32f;
        c.seatX = new float[]{0.41f, -0.41f}; c.seatRows = new float[]{-0.05f, -0.62f};
        c.steerX = 0.41f; c.steerY = 0.97f; c.steerZ = 0.31f; c.tilt = 28f; c.shelf = false;
        CarModels.cabin(g, c);

        glass(g, new float[]{-12.3f, 15.2f, 13.8f}, new float[]{12.3f, 15.2f, 13.8f}, new float[]{10.6f, 23, 4}, new float[]{-10.6f, 23, 4});
        glass(g, new float[]{-10.6f, 23, -11}, new float[]{10.6f, 23, -11}, new float[]{12, 15.6f, -19.5f}, new float[]{-12, 15.6f, -19.5f});
        glassM(g, new float[]{12.5f, 15, 14}, new float[]{11, 23, 4}, new float[]{11, 23, -7}, new float[]{12.5f, 15, -7});
        glassM(g, new float[]{12.5f, 15, -8}, new float[]{11, 23, -8}, new float[]{11, 23, -8.6f}, new float[]{12.55f, 15.4f, -15.4f});
    }

    /** The coupe's full-width tail, one design per model year. */
    private static void coupeTails(Gfx g) {
        float z = -33.5f;
        switch (g.era()) {
            case 3 -> {                                                  // two rounds a side in a dark panel
                zp(g, z, -1, -13.6f, 9.9f, 13.6f, 13.1f, GLOSS_BLACK, 0);
                for (int s = 1; s >= -1; s -= 2) {
                    for (float x : new float[]{11.8f, 8.4f}) {
                        StudioModels.pod(g, s * x, 11.5f, 1.55f, z + 0.3f, 1.55f, z - 0.7f, CHROME);
                        StudioModels.octZ(g, s * x, 11.5f, 1.2f, z - 0.7f, -1, TAIL, 0);
                    }
                }
                zpM(g, z, -1, 4.6f, 10.6f, 6.2f, 12.4f, REVERSE, 1);
            }
            case 0 -> {                                                  // a ribbed band right across
                Dress.frame(g, z, -1, -13.7f, 9.8f, 13.7f, 13.2f, 0.35f, 0.5f, GLOSS_BLACK);
                zp(g, z, -1, -13.35f, 10.15f, 13.35f, 12.85f, TAIL_DARK, 0);
                for (int i = 0; i < 4; i++) {
                    zpM(g, z, -1, 5.6f + i * 1.95f, 10.4f, 7.3f + i * 1.95f, 12.6f, i == 3 ? AMBER : TAIL, 1);
                }
                zpM(g, z, -1, 3.2f, 10.4f, 5.2f, 12.6f, REVERSE, 1);
            }
            case 1 -> {                                                  // swept lamps with a bright bar between
                for (int s = 1; s >= -1; s -= 2) {
                    CarModels.taper(g, z + 0.2f, new float[][]{{s * 6.4f, 10.6f}, {s * 13.8f, 9.6f}, {s * 13.8f, 13.4f}, {s * 6.4f, 13}},
                            z - 0.6f, new float[][]{{s * 6.8f, 10.9f}, {s * 13.4f, 10}, {s * 13.4f, 13}, {s * 6.8f, 12.7f}}, TAIL_DARK);
                }
                zpM(g, z - 0.6f, -1, 9.2f, 10.8f, 13.1f, 12.6f, TAIL, 0);
                zpM(g, z - 0.6f, -1, 7.2f, 11.2f, 8.9f, 12.5f, REVERSE, 0);
                CarModels.b(g, -6.2f, 12, z - 0.4f, 6.2f, 12.7f, z + 0.1f, CHROME);
            }
            default -> {                                                 // a light bar that turns down at the ends
                CarModels.b(g, -13.8f, 10.9f, z - 0.45f, 13.8f, 13.2f, z + 0.1f, GLOSS_BLACK);
                CarModels.b(g, 9.4f, 9.4f, z - 0.45f, 13.8f, 10.9f, z + 0.1f, GLOSS_BLACK);
                CarModels.b(g, -13.8f, 9.4f, z - 0.45f, -9.4f, 10.9f, z + 0.1f, GLOSS_BLACK);
                zp(g, z - 0.45f, -1, -13.5f, 12.3f, 13.5f, 12.9f, TAIL, 0);
                zpM(g, z - 0.45f, -1, 12.8f, 9.7f, 13.5f, 12.3f, TAIL, 0);
                zpM(g, z - 0.45f, -1, 9.7f, 9.7f, 12.8f, 10.2f, TAIL, 0);
                zpM(g, z - 0.45f, -1, 7.4f, 11.3f, 9.4f, 12, REVERSE, 0);
            }
        }
    }

    // ===================================================================== minivan
    // The van's nose and lower body with a full glasshouse: posts A..D, sliding rear doors both sides, three rows.

    static void minivan(Gfx g) {
        CarModels.pickupNose(g, 2);
        bm(g, 13, 6, -13, 16, 20, 14, PAINT);
        bm(g, 13, 15, -31, 16, 20, -13, PAINT);
        bm(g, 13, 6, -38, 16, 20, -31, PAINT);
        archCorners(g, -22, 9, 15, 3, 13, 16, PAINT);
        bm(g, 10.5f, 6, -31, 12.9f, 15, -13, UNDER);
        b(g, -13, 6, -38, 13, 20, -37, PAINT);

        postM(g, new float[]{13.5f, 20, 13}, new float[]{12.5f, 28, 6}, 2, 1.5f, PAINT);          // A
        postM(g, new float[]{13.5f, 20, 1}, new float[]{12.49f, 28.1f, 1}, 2, 2, GLOSS_BLACK);        // B
        postM(g, new float[]{13.5f, 20, -11.5f}, new float[]{12.49f, 28.1f, -11.5f}, 2, 2, GLOSS_BLACK); // C
        postM(g, new float[]{13.5f, 20, -35.5f}, new float[]{12.5f, 28, -35}, 2, 2.5f, PAINT);   // D
        prismZ(g, -38, 6, new float[][]{{-13, 28}, {13, 28}, {12, 30}, {-12, 30}}, PAINT);
        b(g, -13, 20, -38, 13, 21, -37, PAINT);
        bm(g, 11.6f, 21, -38, 13, 28, -37, PAINT);

        Dress.uprightTails(g, -38, 13.2f, 11, 15.7f, 19.5f);
        Dress.rearPlate(g, -38, 0, 12.6f, 3);
        zp(g, -38, -1, -1, 16.5f, 1, 17.5f, BADGE, 0);
        zp(g, -40, -1, -12, 5.5f, -10, 6.5f, EXHAUST, 0);

        xpM(g, 16, 12.5f, 7, 13, 19.5f, PAINT_DARK, 0);
        xpM(g, 16, -1.25f, 7, -0.75f, 19.5f, PAINT_DARK, 0);
        xpM(g, 16, -11.75f, 7, -11.25f, 19.5f, PAINT_DARK, 0);
        xpM(g, 16, -30, 17.5f, -12, 18, GLOSS_BLACK, 0);                                         // sliding door track

        CarModels.Cab c = new CarModels.Cab();
        c.z0 = -37 * U; c.z1 = 0.78f;
        c.yFloor = 0.46f; c.yBelt = 20 * U; c.w = 13 * U;
        c.yHead = 28 * U; c.hz0 = -2.25f; c.hz1 = 0.33f; c.hw = 0.74f;
        c.dashTop = 1.30f; c.cushionTop = 0.50f;
        c.seatX = new float[]{0.41f, -0.41f}; c.seatRows = new float[]{-0.05f, -0.80f, -1.55f};
        c.steerX = 0.41f; c.steerY = 1.14f; c.steerZ = 0.34f; c.tilt = 28f; c.shelf = false;
        c.seatMat = SEAT;
        CarModels.cabin(g, c);

        glass(g, new float[]{-13, 20.2f, 12.8f}, new float[]{13, 20.2f, 12.8f}, new float[]{12, 28, 6}, new float[]{-12, 28, 6});
        glassM(g, new float[]{13.5f, 20, 13}, new float[]{12.5f, 28, 6}, new float[]{12.5f, 28, 1}, new float[]{13.5f, 20, 1});
        glassM(g, new float[]{13.5f, 20, -1.5f}, new float[]{12.5f, 28, -1.5f}, new float[]{12.5f, 28, -11.5f}, new float[]{13.5f, 20, -11.5f});
        glassM(g, new float[]{13.5f, 20, -13.5f}, new float[]{12.5f, 28, -13.5f}, new float[]{12.5f, 28, -35}, new float[]{13.5f, 20, -35.5f});
        glass(g, new float[]{11.6f, 21, -37.5f}, new float[]{-11.6f, 21, -37.5f}, new float[]{-11.6f, 27.5f, -37.5f}, new float[]{11.6f, 27.5f, -37.5f});
    }

    // ===================================================================== box truck
    // A cab-forward delivery truck: the pickup's nose and cab moved 13 px forward, saddle fuel tanks, and a tall
    // white cargo box (with a stripe in the body colour) on the chassis behind. The rear roll-up door opens the cargo
    // hold. Front axle 36, rear axle -35, box z -50..2, y 17..52.

    static void boxTruck(Gfx g) {
        g.stack().pushPose();
        g.stack().translate(0f, 0f, 13 * U);
        g.cutDz = 13 * U;
        CarModels.pickupNose(g);
        // cab: door walls, back wall, glasshouse
        bm(g, 13, 6, -9, 16, 20, 14, PAINT);
        b(g, -16, 6, -10, 16, 29, -9, PAINT);
        postM(g, new float[]{13.5f, 20, 13}, new float[]{12.5f, 28, 6}, 2, 1.5f, PAINT);         // A
        postM(g, new float[]{13.5f, 20, -7}, new float[]{12.5f, 28, -7}, 2, 2, PAINT);          // B
        prismZ(g, -10, 6, new float[][]{{-13, 28}, {13, 28}, {12, 29.5f}, {-12, 29.5f}}, PAINT);
        b(g, -13, 20, -9, 13, 28, -8.5f, PAINT);
        xpM(g, 16, 12.5f, 7, 13, 19.5f, PAINT_DARK, 0);
        xpM(g, 16, -8.5f, 7, -8, 19.5f, PAINT_DARK, 0);
        xpM(g, 16, -6, 16.5f, -4, 17.25f, CHROME, 0);
        xpM(g, 16, -8, 6, 13, 7, GLOSS_BLACK, 0);
        archTrimM(g, 16, 23, 9, 3, 6, 15, GLOSS_BLACK);

        CarModels.Cab c = new CarModels.Cab();
        c.z0 = -8.5f * U; c.z1 = 0.78f;
        c.yFloor = 0.46f; c.yBelt = 20 * U; c.w = 13 * U;
        c.yHead = 28 * U; c.hz0 = -0.50f; c.hz1 = 0.33f; c.hw = 0.74f;
        c.dashTop = 1.30f; c.cushionTop = 0.50f;
        c.seatX = new float[]{0.41f, -0.41f}; c.seatRows = new float[]{-0.05f};
        c.steerX = 0.41f; c.steerY = 1.14f; c.steerZ = 0.34f; c.tilt = 28f; c.shelf = false;
        c.seatMat = SEAT;
        CarModels.cabin(g, c);
        glass(g, new float[]{-13, 20.2f, 12.8f}, new float[]{13, 20.2f, 12.8f}, new float[]{12, 28, 6}, new float[]{-12, 28, 6});
        glassM(g, new float[]{13.5f, 20, 13}, new float[]{12.5f, 28, 6}, new float[]{12.5f, 28, -7}, new float[]{13.5f, 20, -7});
        g.stack().popPose();
        g.cutDz = 0;

        // chassis rails and saddle tanks (the filler is on the right-hand tank)
        bm(g, 8, 5, -52, 11, 8, 4, UNDER);
        bm(g, 11, 5, -14, 16, 11, 2, CHROME);
        bm(g, 15.9f, 6, -13, 16.2f, 10, 1, GLOSS_BLACK);
        // cargo box
        b(g, -19, 17, -50, 19, 52, 2, WHITE);
        bm(g, 18.5f, 51.5f, -50.5f, 19.5f, 52.5f, 2.5f, SILVER);
        bm(g, 18.5f, 16.5f, -50.5f, 19.5f, 17.5f, 2.5f, SILVER);
        bm(g, 18.5f, 17, 1.5f, 19.5f, 52, 2.5f, SILVER);
        bm(g, 18.5f, 17, -50.5f, 19.5f, 52, -49.5f, SILVER);
        xpM(g, 19, -48, 22, 0, 26, PAINT, 0);                                                     // livery stripe
        xpM(g, 19, -48, 27, 0, 28, PAINT_DARK, 0);
        xpM(g, 19, 0, 50, 1, 51, AMBER, 0);
        xpM(g, 19, -49, 50, -48, 51, RED_LENS, 0);
        zpM(g, 2, 1, 17, 50, 18.5f, 51, AMBER, 0);
        // rear: roll-up door with slats, handle, lights, step bumper
        zp(g, -50, -1, -17, 18, 17, 50.5f, WHITE, 0);
        for (float y = 20; y < 50; y += 3.5f) {
            zp(g, -50, -1, -17, y, 17, y + 0.5f, TRIM, 1);
        }
        zp(g, -50, -1, -3, 19, 3, 20.5f, CHROME, 2);
        zpM(g, -50, -1, 17.2f, 20, 18.8f, 26, TAILLIGHT, 0);
        zpM(g, -50, -1, 17.2f, 18, 18.8f, 20, REVERSE, 0);
        b(g, -18, 9, -52, 18, 12, -50, GLOSS_BLACK);
        zp(g, -52, -1, -3, 9.5f, 3, 11.8f, PLATE, 0);
        zp(g, -52, -1, -2, 10.2f, 2, 11, PLATE_TEXT, 1);
        // rear wheel arches in the box skirt
        b(g, -19, 15, -44, 19, 17, -26, GLOSS_BLACK);
        bm(g, 11, 17.1f, -44, 18.9f, 18, -26, UNDER);
    }

    // ===================================================================== school bus
    // A conventional (bonneted) school bus: a long hood and fenders up front, then a tall box with a row of windows,
    // black rub rails, a lettered SCHOOL BUS board front and back, flashing lamps, a stop arm on the driver's side and a
    // folding door on the kerb side. Front axle 40, rear axle -36, body z -64..30, belt 30, windows 30..42, roof 48..50.

    private static final float[] BUS_POSTS = {28, 16, 4, -8, -20, -32, -44, -56};

    static void bus(Gfx g) {
        // hood, fenders, grille, bumper
        taper(g, 30, new float[][]{{-13, 12}, {13, 12}, {13, 27}, {-13, 27}}, 47, new float[][]{{-12, 12}, {12, 12}, {12, 24}, {-12, 24}}, PAINT);
        bm(g, 13, 8, 31, 19, 18, 46, PAINT);
        taper(g, 46, new float[][]{{13, 8}, {19, 8}, {19, 18}, {13, 18}}, 49, new float[][]{{13, 8}, {17, 8}, {17, 15}, {13, 15}}, PAINT);
        taper(g, 46, new float[][]{{-19, 8}, {-13, 8}, {-13, 18}, {-19, 18}}, 49, new float[][]{{-17, 8}, {-13, 8}, {-13, 15}, {-17, 15}}, PAINT);
        archCorners(g, 40, 9.5f, 18, 3, 13, 19, PAINT);
        b(g, -12, 9, 30, 12, 12, 47, UNDER);
        zp(g, 47, 1, -10, 13, 10, 23, CHROME, 0);
        zp(g, 47, 1, -9, 14, 9, 22, GRILLE, 1);
        zp(g, 47, 1, -1.5f, 17, 1.5f, 19, BADGE, 2);
        zpM(g, 49, 1, 13.5f, 12, 16.5f, 14.5f, HEADLIGHT, 0);
        zpM(g, 49, 1, 13.5f, 9.5f, 16.5f, 11.5f, AMBER, 0);
        b(g, -20, 6, 49, 20, 10, 51, GLOSS_BLACK);
        zp(g, 51, 1, -3, 6.7f, 3, 9.2f, PLATE, 0);
        zp(g, 51, 1, -2, 7.4f, 2, 8.4f, PLATE_TEXT, 1);
        // floor and walls (a shell, so the seats show through the windows)
        b(g, -19.85f, 8, -63.9f, 19.85f, 10, 30, UNDER);
        bm(g, 18, 10, -64, 20, 30, -47, PAINT);                                                   // lower walls, around the rear wheel
        bm(g, 18, 18.5f, -47, 20, 30, -25, PAINT);
        bm(g, 18, 10, -25, 20, 30, 18, PAINT);
        b(g, 18, 10, 18, 20, 30, 30, PAINT);                                                       // driver's side, ahead of the door
        b(g, -20, 10, 28, -18, 30, 30, PAINT);                                                     // door post
        b(g, -20, 10, 18, -18, 30, 28, PAINT);                                                     // the door (lower)
        b(g, -20, 30, 16, -18, 42, 18, PAINT);                                                     // filler behind it
        bm(g, 18, 42, -64, 20, 48, 30, PAINT);                                                     // above the windows
        for (float z : BUS_POSTS) {
            bm(g, 18, 30, z - 2, 20, 42, z, PAINT);
        }
        bm(g, 18, 30, -64, 20, 42, -58, PAINT);
        b(g, -20, 30, 28, -18, 42, 30, PAINT);
        prismZ(g, -64, 30, new float[][]{{-20, 48}, {20, 48}, {19, 50}, {-19, 50}}, PAINT);
        b(g, -20, 10, -64, 20, 30, -62, PAINT);                                                    // rear wall
        bm(g, 6, 30, -64, 20, 48, -62, PAINT);
        b(g, -6, 44, -64, 6, 48, -62, PAINT);
        b(g, -20, 10, 29, 20, 26, 30, PAINT);                                                      // front wall under the windscreen
        b(g, -20, 44, 29, 20, 48, 30, PAINT);                                                      // sign board header
        b(g, -0.75f, 26, 29, 0.75f, 44, 30, GLOSS_BLACK);                                          // windscreen divider
        // rub rails, lettering boards, lamps, stop arm, mirrors
        for (float y : new float[]{14, 21, 29}) {
            if (y < 18) {                                                                          // the low one stops at the wheel arch
                xpM(g, 20, -64, y, -47, y + 0.8f, GLOSS_BLACK, 1);
                xpM(g, 20, -25, y, 30, y + 0.8f, GLOSS_BLACK, 1);
            } else {
                xpM(g, 20, -64, y, 30, y + 0.8f, GLOSS_BLACK, 1);
            }
            zp(g, -64, -1, -20, y, 20, y + 0.8f, GLOSS_BLACK, 0);
        }
        zp(g, 30, 1, -11, 44.5f, 11, 47.5f, SIGN, 0);
        zp(g, -64, -1, -11, 44.5f, 11, 47.5f, SIGN, 0);
        zpM(g, 30, 1, 12, 44.5f, 15, 47.5f, TAILLIGHT, 0);
        zpM(g, 30, 1, 16, 44.5f, 19, 47.5f, AMBER, 0);
        zpM(g, -64, -1, 12, 44.5f, 15, 47.5f, TAILLIGHT, 0);
        zpM(g, -64, -1, 16, 44.5f, 19, 47.5f, AMBER, 0);
        zpM(g, -64, -1, 14, 14, 18, 22, TAILLIGHT, 1);
        zp(g, -64, -1, -4, 22, 4, 25, PLATE, 1);
        zp(g, -64, -1, -3, 22.8f, 3, 23.8f, PLATE_TEXT, 2);
        b(g, 20, 31, 22, 20.6f, 36, 27, TAILLIGHT);                                                // stop arm (folded)
        b(g, 20.6f, 32, 23, 20.9f, 35, 26, WHITE);
        b(g, -24, 30, 31, -20, 31, 32, GLOSS_BLACK);
        b(g, -25, 26, 30.5f, -24, 33, 32.5f, MIRROR);
        b(g, 20, 30, 31, 24, 31, 32, GLOSS_BLACK);
        b(g, 24, 26, 30.5f, 25, 33, 32.5f, MIRROR);
        archTrimM(g, 20, -36, 11, 3, 10, 18.5f, GLOSS_BLACK);
        archCorners(g, -36, 11, 18.5f, 3, 18, 20, PAINT);

        // interior: rubber floor, driver's dash and seat, two rows of benches with a centre aisle
        b(g, -18, 10, -62, 18, 10.4f, 29, FLOOR_MAT);
        b(g, -17.8f, 18, 25, 17.8f, 26, 29, DASH);
        b(g, -18, 25.8f, 25, 18, 26.2f, 29, DASHPAD);
        busSeat(g, 12, 23, true);
        bm(g, 12.8f, 10.4f, -47, 13.3f, 18.5f, -25, UNDER);                                        // wheel tubs, open to the outside
        bm(g, 13.3f, 18, -47, 18.05f, 18.5f, -25, UNDER);
        bm(g, 13.3f, 10, -47.02f, 19.9f, 18, -46.5f, UNDER);
        bm(g, 13.3f, 10, -25.5f, 19.9f, 18, -24.98f, UNDER);
        for (int row = 0; row < 6; row++) {
            float z = 14 - 14 * row;
            for (int s = 1; s >= -1; s -= 2) {
                if (row == 3 || row == 4) {                                                         // over the rear wheels: up on the tubs
                    g.stack().pushPose();
                    g.stack().translate(0f, CarType.OVER_WHEEL * U, 0f);
                    b(g, s > 0 ? 6 : -12.8f, 7, z - 3, s > 0 ? 12.8f : -6, 15.5f, z + 4, TRIM);
                    busCushion(g, 12 * s, z);
                    g.stack().popPose();
                } else {
                    busSeat(g, 12 * s, z, false);
                }
            }
        }
        b(g, -18, 30, -62, -17.6f, 31, 18, SILVER);                                                // grab rails
        bm(g, 17.6f, 30, -62, 18, 31, 18, SILVER);
        b(g, -18, 47.5f, -62, 18, 48, 29, HEADLINER);

        // glass: windscreen, side windows between the posts, door, rear windows
        glass(g, new float[]{-19.5f, 26.2f, 30.2f}, new float[]{-0.8f, 26.2f, 30.2f}, new float[]{-0.8f, 43.8f, 30.2f}, new float[]{-19.5f, 43.8f, 30.2f});
        glass(g, new float[]{0.8f, 26.2f, 30.2f}, new float[]{19.5f, 26.2f, 30.2f}, new float[]{19.5f, 43.8f, 30.2f}, new float[]{0.8f, 43.8f, 30.2f});
        for (int i = 0; i < BUS_POSTS.length; i++) {
            float zf = BUS_POSTS[i] - 2, zr = i + 1 < BUS_POSTS.length ? BUS_POSTS[i + 1] : -58;
            for (int s = -1; s <= 1; s += 2) {
                if (s < 0 && i == 0) {
                    continue;                                   // the kerb side has the door here
                }
                float x = s * 19.6f;
                glass(g, new float[]{x, 30.2f, zr}, new float[]{x, 30.2f, zf}, new float[]{x, 41.8f, zf}, new float[]{x, 41.8f, zr});
            }
        }
        glass(g, new float[]{-19.6f, 30.2f, 18.5f}, new float[]{-19.6f, 30.2f, 27.5f}, new float[]{-19.6f, 41.8f, 27.5f}, new float[]{-19.6f, 41.8f, 18.5f});
        glass(g, new float[]{6, 30.2f, -64.2f}, new float[]{-6, 30.2f, -64.2f}, new float[]{-6, 43.8f, -64.2f}, new float[]{6, 43.8f, -64.2f});
    }

    /** A green vinyl bench (or the driver's seat) at x (pixels, centre of the cushion), z the cushion's middle. */
    private static void busSeat(Gfx g, float x, float z, boolean driver) {
        float half = driver ? 5 : 6;
        int m = driver ? SEAT : BUS_SEAT;
        b(g, x - half, 10.4f, z - 3, x + half, 15.5f, z + 4, TRIM);                                // frame
        b(g, x - half, 15.5f, z - 3, x + half, 17, z + 4, m);                                      // cushion
        b(g, x - half, 15.5f, z - 5, x + half, driver ? 26 : 28, z - 3, m);                        // back
        b(g, x - half + 0.5f, driver ? 26 : 28, z - 4.8f, x + half - 0.5f, driver ? 26.5f : 28.6f, z - 3.2f, m);
    }

    /** The cushion and back of a bench, without its frame. */
    private static void busCushion(Gfx g, float x, float z) {
        b(g, x - 6, 15.5f, z - 3, x + 6, 17, z + 4, BUS_SEAT);
        b(g, x - 6, 15.5f, z - 5, x + 6, 28, z - 3, BUS_SEAT);
        b(g, x - 5.5f, 28, z - 4.8f, x + 5.5f, 28.6f, z - 3.2f, BUS_SEAT);
    }

    // ===================================================================== motorhome
    // A class-C motorhome: the van cab (moved 32 px forward) under an over-cab bunk, then a white camper box with a
    // body-colour swoosh, an entry door on the kerb side, a dinette, a kitchen, a rear bed, a roof AC unit and a ladder.
    // Front axle 55, rear axle -34, camper z -60..26, y 10..48.

    static void rv(Gfx g) {
        g.stack().pushPose();
        g.stack().translate(0f, 0f, 32 * U);
        g.cutDz = 32 * U;
        CarModels.pickupNose(g);
        bm(g, 13, 6, -6, 16, 20, 14, PAINT);
        postM(g, new float[]{13.5f, 20, 13}, new float[]{12.5f, 28, 6}, 2, 1.5f, PAINT);         // A
        bm(g, 12.3f, 20, -6, 16, 28, -4, PAINT);                                                  // B, up against the camper
        b(g, -16, 28, -6, 16, 30, 6, PAINT);                                                      // cab roof
        xpM(g, 16, 12.5f, 7, 13, 19.5f, PAINT_DARK, 0);
        xpM(g, 16, -4, 16.5f, -2, 17.25f, CHROME, 0);
        archTrimM(g, 16, 23, 9, 3, 6, 15, GLOSS_BLACK);
        CarModels.Cab c = new CarModels.Cab();
        c.z0 = -5.5f * U; c.z1 = 0.78f;
        c.yFloor = 0.46f; c.yBelt = 20 * U; c.w = 13 * U;
        c.yHead = 0; c.dashTop = 1.30f; c.cushionTop = 0.50f;
        c.seatX = new float[]{0.41f, -0.41f}; c.seatRows = new float[]{-0.05f};
        c.steerX = 0.41f; c.steerY = 1.14f; c.steerZ = 0.34f; c.tilt = 28f; c.shelf = false;
        c.seatMat = SEAT;
        CarModels.cabin(g, c);
        glass(g, new float[]{-12.6f, 20.2f, 12.8f}, new float[]{12.6f, 20.2f, 12.8f}, new float[]{11.7f, 28, 6}, new float[]{-11.7f, 28, 6});
        glassM(g, new float[]{13.5f, 20, 13}, new float[]{12.5f, 28, 6}, new float[]{12.5f, 28, -5}, new float[]{13.5f, 20, -5});
        g.stack().popPose();
        g.cutDz = 0;

        // over-cab bunk
        b(g, -20, 30, 26, 20, 32, 44, WHITE);
        for (int s = 1; s >= -1; s -= 2) {
            windowWall(g, s, 26, 44, 32, 46, 30, 40, 37, 42);
        }
        b(g, -20, 46, 26, 20, 48, 44, WHITE);
        taper(g, 44, new float[][]{{-20, 30}, {20, 30}, {20, 48}, {-20, 48}}, 49, new float[][]{{-19, 33}, {19, 33}, {19, 46}, {-19, 46}}, WHITE);
        zp(g, 49, 1, -14, 36, 14, 42, GLOSS_BLACK, 0);
        // camper walls (a shell), floor, roof, rear wall, steps between cab and camper
        b(g, -20, 8, -60, 20, 10, -44, UNDER);                                                      // underfloor, stopping
        b(g, -12, 8, -44, 12, 10, -24, UNDER);                                                      //  short of the
        b(g, -20, 8, -24, 20, 10, 26, UNDER);                                                       //  rear wheel arches
        bm(g, 16, 10, 25, 20, 30, 26, WHITE);
        boolean shut = g.cuts.stream().noneMatch(o -> o[0] < 0 && o[4] < 0.1f);                    // the entry door
        for (int s = 1; s >= -1; s -= 2) {
            side(g, s, -60, -50, 10, 48);
            side(g, s, -50, -44, 10, 30);                                                          // window over the bed
            side(g, s, -44, -38, 18.5f, 30);
            side(g, s, -50, -38, 40, 48);
            pane(g, s, -50, -38, 30, 40);
            side(g, s, -38, -24, 18.5f, 48);
            if (s > 0) {
                side(g, s, -24, 2, 10, 48);
            } else {
                side(g, s, -24, -16, 10, 48);
                side(g, s, -16, 0, 10, 10.4f);
                side(g, s, -16, 0, 44.02f, 48);
                if (shut) {                                                                        // the shut door, with its window
                    windowWall(g, s, -16, 0, 10.4f, 44, -12, -4, 30, 40);
                }
                side(g, s, 0, 2, 10, 48);
            }
            windowWall(g, s, 2, 18, 10, 48, 2, 18, 30, 40);                                        // window by the dinette
            side(g, s, 18, 26, 10, 48);
        }
        b(g, -20, 48, -60, 20, 50, 26, WHITE);
        b(g, -18, 10, -60, 18, 30, -58, WHITE);
        b(g, -18, 40, -60, 18, 48, -58, WHITE);
        bm(g, 8, 30, -60, 18, 40, -58, WHITE);
        glass(g, new float[]{8, 30, -59}, new float[]{-8, 30, -59}, new float[]{-8, 40, -59}, new float[]{8, 40, -59});
        b(g, -8.6f, 29.4f, -60.2f, 8.6f, 30.1f, -57.8f, SILVER);
        b(g, -8.6f, 39.9f, -60.2f, 8.6f, 40.6f, -57.8f, SILVER);
        bm(g, 7.9f, 30.1f, -60.2f, 8.6f, 39.9f, -57.8f, SILVER);
        // swoosh, windows, lamps
        xpM(g, 20, -58, 21, 24, 23.5f, PAINT, 1);
        xpM(g, 20, -58, 24.5f, 18, 25.5f, PAINT_DARK, 1);
        zpM(g, -60, -1, 15, 14, 18.5f, 28, TAILLIGHT, 0);
        zpM(g, -60, -1, 15, 12, 18.5f, 14, REVERSE, 0);
        b(g, -20, 7, -62, 20, 10, -60, GLOSS_BLACK);
        zp(g, -62, -1, -3, 7.5f, 3, 9.8f, PLATE, 0);
        zp(g, -62, -1, -2, 8.2f, 2, 9, PLATE_TEXT, 1);
        xpM(g, 20, 24, 46, 25, 47, AMBER, 0);
        xpM(g, 20, -59, 46, -58, 47, RED_LENS, 0);
        // entry door frame, step and awning rail (kerb side)
        if (shut) {                                                                                // its outline and handle
            b(g, -20.12f, 10.4f, -16, -19.9f, 44, -15.6f, GLOSS_BLACK);
            b(g, -20.12f, 10.4f, -0.4f, -19.9f, 44, 0, GLOSS_BLACK);
            b(g, -20.12f, 43.6f, -15.6f, -19.9f, 44, -0.4f, GLOSS_BLACK);
            b(g, -20.5f, 25.5f, -14.6f, -20, 26.7f, -12.6f, CHROME);
        }
        b(g, -23, 4.5f, -15, -20, 5.5f, -1, TREAD);                                                // entry step
        b(g, -21, 5.5f, -15, -20, 8, -14, UNDER);
        b(g, -21, 5.5f, -2, -20, 8, -1, UNDER);
        b(g, -20.6f, 45.5f, -56, -20, 46.5f, 20, SILVER);
        // roof AC and ladder
        b(g, -7, 50, -30, 7, 54, -18, WHITE);
        b(g, -6, 54, -29, 6, 54.5f, -19, LINER);
        for (float x : new float[]{-16, -10}) {
            b(g, x, 12, -61, x + 1, 50, -60, SILVER);
        }
        for (float y = 16; y < 50; y += 5) {
            b(g, -16, y, -61, -9, y + 0.8f, -60.4f, SILVER);
        }
        archTrimM(g, 20, -34, 10, 3, 10, 18.5f, GLOSS_BLACK);
        archCorners(g, -34, 10, 18.5f, 3, 18, 20, WHITE);

        // interior: floor, wheel tubs, dinette (left), kitchen (right), rear bed, over-cab mattress, lights
        b(g, -18.05f, 10, -58, 18.05f, 10.4f, -44, WOOD);                                             // (narrower between the wheel arches)
        b(g, -12, 10, -44, 12, 10.4f, -24, WOOD);
        b(g, -18.05f, 10, -24, 18.05f, 10.4f, 25, WOOD);
        // wheel tubs: hollow, open to the outside, so the wheels sit in them
        bm(g, 11.2f, 10.4f, -44, 11.8f, 19, -24, UNDER);
        bm(g, 11.8f, 18.5f, -44, 18.05f, 19, -24, UNDER);
        bm(g, 11.8f, 10, -44.02f, 19.9f, 15.5f, -43.4f, UNDER);
        bm(g, 11.8f, 10, -24.6f, 19.9f, 15.5f, -23.98f, UNDER);
        bm(g, 11.8f, 15.5f, -44, 18.05f, 18.5f, -43.4f, UNDER);
        bm(g, 11.8f, 15.5f, -24.6f, 18.05f, 18.5f, -24, UNDER);
        bm(g, 10.9f, 10.4f, -44, 11.2f, 19.3f, -23.7f, WHITE);                                            //   boxed in, inside
        bm(g, 11.2f, 10.4f, -23.98f, 18.02f, 19.3f, -23.7f, WHITE);
        bm(g, 11.2f, 19, -44, 18.02f, 19.3f, -23.98f, WHITE);
        b(g, 6, 10.4f, 15, 17.9f, 15.5f, 20, LEATHER);                                                // dinette: front bench
        b(g, 6, 15.5f, 15, 17.9f, 24, 17, LEATHER);
        b(g, 6, 18.8f, 2, 17.9f, 19.6f, 11, WOOD);                                                    // table
        b(g, 11, 10.4f, 5.5f, 13, 18.8f, 7.5f, SILVER);
        b(g, 6, 10.4f, -5, 17.9f, 15.5f, 0, LEATHER);                                                 // rear bench
        b(g, 6, 15.5f, -7, 17.9f, 24, -5, LEATHER);
        b(g, -10.9f, 10.4f, -40, -10, 19.3f, -26, WOOD);                                              // kitchen counter, over the wheel tub
        b(g, -17.8f, 19.3f, -40, -10, 24, -26, WOOD);
        b(g, -17.8f, 24, -40, -9.5f, 24.6f, -26, SILVER);
        b(g, -16, 24.6f, -38, -12, 24.8f, -34, GLOSS_BLACK);                                       // hob
        b(g, -16, 24.2f, -31, -12, 24.7f, -28, CHROME);                                            // sink
        b(g, -17.9f, 36, -40, -13, 46, -26, WOOD);                                                    // cupboards
        b(g, -17.9f, 10.4f, -58, 17.9f, 18, -44, WOOD);                                                  // bed
        b(g, -17, 18, -57, 17, 21.5f, -45, HEADLINER);
        b(g, -17, 21.5f, -52, 17, 22, -45, PAINT);                                                 // blanket
        b(g, -15, 21.5f, -57, -3, 23, -54, WHITE);
        b(g, 3, 21.5f, -57, 15, 23, -54, WHITE);
        b(g, -17, 32, 27, 17, 35, 43, HEADLINER);
        b(g, -17.9f, 47.6f, -58, 17.9f, 48, 25, HEADLINER);
        for (float z : new float[]{-50, -30, -10, 10}) {
            b(g, -2, 47.2f, z, 2, 47.6f, z + 3, LENS);
        }

    }

    /** A piece of the camper's side wall, two pixels thick. */
    private static void side(Gfx g, int s, float z0, float z1, float y0, float y1) {
        b(g, s > 0 ? 18 : -20, y0, z0, s > 0 ? 20 : -18, y1, z1, WHITE);
    }

    /** Side wall from z0 to z1 and y0 to y1 with a framed window in it. */
    private static void windowWall(Gfx g, int s, float z0, float z1, float y0, float y1, float wz0, float wz1, float wy0, float wy1) {
        side(g, s, z0, z1, y0, wy0);
        side(g, s, z0, z1, wy1, y1);
        if (wz0 > z0) {
            side(g, s, z0, wz0, wy0, wy1);
        }
        if (z1 > wz1) {
            side(g, s, wz1, z1, wy0, wy1);
        }
        pane(g, s, wz0, wz1, wy0, wy1);
    }

    /** The glass of a side window and the frame round it, which stands just proud of the wall inside and out. */
    private static void pane(Gfx g, int s, float z0, float z1, float y0, float y1) {
        float xa = s > 0 ? 17.8f : -20.2f, xb = s > 0 ? 20.2f : -17.8f, x = 19 * s;
        b(g, xa, y0 - 0.6f, z0 - 0.6f, xb, y0 + 0.1f, z1 + 0.6f, SILVER);
        b(g, xa, y1 - 0.1f, z0 - 0.6f, xb, y1 + 0.6f, z1 + 0.6f, SILVER);
        b(g, xa, y0 + 0.1f, z0 - 0.6f, xb, y1 - 0.1f, z0 + 0.1f, SILVER);
        b(g, xa, y0 + 0.1f, z1 - 0.1f, xb, y1 - 0.1f, z1 + 0.6f, SILVER);
        glass(g, new float[]{x, y0, z0}, new float[]{x, y0, z1}, new float[]{x, y1, z1}, new float[]{x, y1, z0});
    }
}
