package com.motorworks.client;

import static com.motorworks.client.CarModels.U;
import static com.motorworks.client.CarModels.b;
import static com.motorworks.client.CarModels.bm;
import static com.motorworks.client.CarModels.glass;
import static com.motorworks.client.CarModels.taper;
import static com.motorworks.client.Gfx.*;

import com.motorworks.CarType;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Quaternionf;

/**
 * Motorcycles, in pixels (+x left, +y up, +z forward), origin on the ground between the tyres. The front end (fork,
 * wheel, fender, bars) turns about the raked steering head; the side stand folds up when someone gets on; the fuel
 * cap on the tank flips open for filling.
 */
public final class BikeModels {
    private BikeModels() {
    }

    /** Per bike: front and rear axle z, wheel radius (px); steering head (y, z) and fork foot (y, z). */
    public record Geo(float fz, float rz, float r, float headY, float headZ, float footY, float footZ, float tyreW) {
    }

    public static Geo geo(CarType t) {
        if (t == CarType.CRUISER) {
            return new Geo(15, -11.4f, 4.64f, 17.5f, 8, 4.64f, 15, 2.6f);
        } else if (t == CarType.DIRT_BIKE) {
            return new Geo(12, -12, 4.96f, 20, 8, 4.96f, 12, 2f);
        }
        return new Geo(11.5f, -11.5f, 4.32f, 16, 8.5f, 4.32f, 11.5f, 2.4f);
    }

    public static void draw(Gfx g, CarType t, float steer, float spin, float stand, float capOpen, boolean lamps) {
        Geo k = geo(t);
        // rear wheel and swingarm
        wheel(g, k.rz, k.r, k.tyreW, spin, t == CarType.CRUISER ? CHROME : t == CarType.DIRT_BIKE ? SILVER : PAINT_DARK);
        float pivotZ = t == CarType.CRUISER ? -2 : -3, pivotY = t == CarType.DIRT_BIKE ? 8 : 7;
        for (int s = 1; s >= -1; s -= 2) {
            g.bar(s * 2.4f * U, pivotY * U, pivotZ * U, s * 2.4f * U, k.r * U, k.rz * U, 1.2f * U, 1.6f * U, t == CarType.CRUISER ? CHROME : SILVER);
        }
        // the steering assembly turns about the head-tube axis
        MatrixStack ms = g.stack();
        ms.push();
        float ax = 0, ay = k.headY - k.footY, az = k.headZ - k.footZ;
        float len = (float) Math.sqrt(ay * ay + az * az);
        ms.translate(0, k.headY * U, k.headZ * U);
        ms.multiply(new Quaternionf().rotationAxis((float) Math.toRadians(steer), ax, ay / len, az / len));
        ms.translate(0, -k.headY * U, -k.headZ * U);
        front(g, t, k, spin, lamps);
        ms.pop();

        switch (t.id) {
            case "cruiser" -> cruiser(g, k, lamps);
            case "dirt_bike" -> dirt(g, k, lamps);
            default -> sport(g, k, lamps);
        }
        kickstand(g, t, stand);
        tankCap(g, t, capOpen);
    }

    private static void wheel(Gfx g, float z, float r, float w, float spin, int rim) {
        MatrixStack ms = g.stack();
        for (int side = 1; side >= -1; side -= 2) {
            ms.push();
            ms.translate(side * w / 4f * U, r * U, z * U);
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(spin));
            g.blockWheel(side, r * U, w / 2f * U, 5, rim);
            ms.pop();
        }
    }

    /** Fork legs from the axle up to the top clamp, the front wheel and fender, the bars and the grips. */
    private static void front(Gfx g, CarType t, Geo k, float spin, boolean lamps) {
        wheel(g, k.fz, k.r, k.tyreW, spin, t == CarType.CRUISER ? CHROME : t == CarType.DIRT_BIKE ? SILVER : PAINT_DARK);
        int lower = t == CarType.CRUISER ? CHROME : t == CarType.DIRT_BIKE ? AMBER : GLOSS_BLACK;
        float midY = (k.footY + k.headY) / 2f, midZ = (k.footZ + k.headZ) / 2f;
        for (int s = 1; s >= -1; s -= 2) {
            float x = s * (k.tyreW / 2f + 1.1f);
            g.bar(x * U, k.footY * U, k.footZ * U, x * U, midY * U, midZ * U, 1.6f * U, 1.6f * U, lower);
            g.bar(x * U, midY * U, midZ * U, x * U, (k.headY + 1) * U, (k.headZ - 0.25f) * U, 1.2f * U, 1.2f * U, SILVER);
        }
        float cw = k.tyreW / 2f + 1.9f;
        b(g, -cw, k.headY + 0.4f, k.headZ - 2, cw, k.headY + 1.6f, k.headZ + 1.2f, SILVER);          // top clamp
        switch (t.id) {
            case "cruiser" -> {
                b(g, -cw + 0.6f, k.r * 2 + 0.5f, k.fz - 3.4f, cw - 0.6f, k.r * 2 + 1.5f, k.fz + 2.6f, PAINT);   // front fender
                b(g, -cw + 0.6f, k.r + 2.4f, k.fz + 2.6f, cw - 0.6f, k.r * 2 + 1.5f, k.fz + 3.6f, PAINT);
                b(g, -cw + 0.6f, k.r + 2.4f, k.fz - 4.4f, cw - 0.6f, k.r * 2 + 1.5f, k.fz - 3.4f, PAINT);
                b(g, -2.6f, 13.6f, 9.6f, 2.6f, 17.2f, 12.6f, CHROME);                        // big headlamp
                b(g, -2, 14.2f, 12.6f, 2, 16.6f, 12.9f, lamps ? HEADLIGHT : LENS);
                b(g, -1, 18.6f, 7, 1, 20.4f, 8.6f, CHROME);                                   // risers
                g.bar(1 * U, 20 * U, 7.8f * U, 6 * U, 19.6f * U, 5.6f * U, 1.2f * U, 1.2f * U, CHROME);   // pulled-back bars
                g.bar(-1 * U, 20 * U, 7.8f * U, -6 * U, 19.6f * U, 5.6f * U, 1.2f * U, 1.2f * U, CHROME);
                bm(g, 6, 15, 5, 9.4f, 16.4f, 6.4f, GLOSS_BLACK);                              // grips
                g.bar(6 * U, 19.6f * U, 5.6f * U, 7 * U, 15.7f * U, 5.7f * U, 1.2f * U, 1.2f * U, CHROME);
                g.bar(-6 * U, 19.6f * U, 5.6f * U, -7 * U, 15.7f * U, 5.7f * U, 1.2f * U, 1.2f * U, CHROME);
                bm(g, 6.6f, 18.4f, 7.2f, 8.4f, 20, 8.2f, MIRROR);                              // mirrors
                bm(g, 6.8f, 16.4f, 7.4f, 7.4f, 18.4f, 8, CHROME);
            }
            case "dirt_bike" -> {
                b(g, -3, 14.6f, k.fz - 4, 3, 15.6f, k.fz + 6, PAINT);                        // high beak fender
                b(g, -3.6f, 16, 9.6f, 3.6f, 21, 10.6f, WHITE);                                // number plate
                b(g, -1.6f, 18, 10.6f, 1.6f, 19.6f, 10.9f, lamps ? HEADLIGHT : LENS);
                b(g, -7.6f, 21.4f, 7.2f, 7.6f, 22.4f, 8.4f, SILVER);                          // straight bar
                b(g, -1.6f, 22.4f, 7.2f, 1.6f, 23, 8.4f, PAINT);                              // bar pad
                bm(g, 5.4f, 21.1f, 7, 8.2f, 22.7f, 8.6f, GLOSS_BLACK);                        // grips
                bm(g, 6.5f, 22, 8.6f, 7.5f, 22.6f, 10.6f, SILVER);                            // levers
            }
            default -> {
                b(g, -2.4f, k.r * 2 + 0.4f, k.fz - 4, 2.4f, k.r * 2 + 1.2f, k.fz + 3, PAINT_DARK);   // hugger
                bm(g, 3.4f, 13.1f, 6.8f, 6.8f, 14.3f, 8.2f, GLOSS_BLACK);                     // clip-on grips
                bm(g, 2, 13.4f, 7.2f, 3.4f, 14, 7.8f, SILVER);
                bm(g, 4.6f, 14.3f, 8, 5.6f, 14.7f, 9.6f, SILVER);                             // levers
            }
        }
    }

    // ===================================================================== sport bike (Vantera Strada)

    private static void sport(Gfx g, Geo k, boolean lamps) {
        // twin-spar frame, engine, belly pan
        for (int s = 1; s >= -1; s -= 2) {
            g.bar(s * 3.2f * U, 15 * U, 7 * U, s * 3.4f * U, 8 * U, -3 * U, 1.4f * U, 2.4f * U, SILVER);
        }
        b(g, -3.4f, 4, -3, 3.4f, 11, 6, GLOSS_BLACK);                                  // engine
        b(g, -2.8f, 11, -1, 2.8f, 13, 5, UNDER);
        taper(g, -3, new float[][]{{-4, 3}, {4, 3}, {4.4f, 7}, {-4.4f, 7}}, 8, new float[][]{{-2.4f, 4}, {2.4f, 4}, {4.6f, 10}, {-4.6f, 10}}, PAINT);   // belly pan
        // tank, seat, tail
        taper(g, -1.5f, new float[][]{{-4.6f, 11}, {4.6f, 11}, {4, 14.8f}, {-4, 14.8f}}, 7.5f, new float[][]{{-3.6f, 12}, {3.6f, 12}, {3, 15.4f}, {-3, 15.4f}}, PAINT);
        b(g, -3.6f, 9, -8.6f, 3.6f, 10.6f, -1.5f, SEAT);                               // rider seat
        taper(g, -8.6f, new float[][]{{-3.8f, 7.5f}, {3.8f, 7.5f}, {3.8f, 10.8f}, {-3.8f, 10.8f}},
                -17.5f, new float[][]{{-1.6f, 10.6f}, {1.6f, 10.6f}, {1.6f, 12.6f}, {-1.6f, 12.6f}}, PAINT);   // tail unit
        b(g, -3, 10.8f, -13, 3, 12, -8.6f, SEAT);                                      // pillion pad
        b(g, -1.4f, 10.8f, -17.9f, 1.4f, 12.2f, -17.4f, TAILLIGHT);
        b(g, -1.6f, 6.4f, -19, 1.6f, 7.2f, -15, PAINT_DARK);                           // plate hanger
        b(g, -1.6f, 4.4f, -19.2f, 1.6f, 6.4f, -18.8f, PLATE);
        // front fairing and screen (fixed to the frame)
        taper(g, 6, new float[][]{{-5, 10}, {5, 10}, {4.6f, 17}, {-4.6f, 17}}, 14.5f, new float[][]{{-2.4f, 11.6f}, {2.4f, 11.6f}, {1.8f, 15.4f}, {-1.8f, 15.4f}}, PAINT);
        bm(g, 0.6f, 12.4f, 14.2f, 2.2f, 14, 14.7f, lamps ? HEADLIGHT : LENS);
        glass(g, new float[]{-4, 17, 9}, new float[]{4, 17, 9}, new float[]{2.4f, 19.6f, 6}, new float[]{-2.4f, 19.6f, 6});
        bm(g, 4.4f, 16, 7.6f, 6.4f, 17, 9, MIRROR);                                    // mirrors on the fairing
        // exhaust under the tail, pegs and their hangers
        g.bar(-2 * U, 4 * U, 0, -3 * U, 9 * U, -14 * U, 2.4f * U, 2.4f * U, EXHAUST);
        b(g, -4.6f, 8, -17, -2, 10.6f, -10, EXHAUST);
        pegs(g, 3.2f, 5.2f, -6, 3.2f, 6.2f, -10);
    }

    // ===================================================================== cruiser (Halden Ranger)

    private static void cruiser(Gfx g, Geo k, boolean lamps) {
        for (int s = 1; s >= -1; s -= 2) {
            g.bar(s * 2 * U, 16 * U, 7 * U, s * 2.6f * U, 5 * U, -1 * U, 1.4f * U, 1.4f * U, GLOSS_BLACK);   // down tubes
            g.bar(s * 2.4f * U, 14 * U, 4 * U, s * 2.6f * U, 9 * U, -9 * U, 1.2f * U, 1.2f * U, GLOSS_BLACK); // backbone
        }
        // V-twin: two finned cylinders in a V, a fat crankcase, chrome covers
        b(g, -3.4f, 3.6f, -3, 3.4f, 7.6f, 6, SILVER);
        for (int c = 0; c < 2; c++) {
            MatrixStack ms = g.stack();
            ms.push();
            ms.translate(0, 7 * U, (c == 0 ? 4.3f : -1.3f) * U);
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(c == 0 ? -25 : 25));
            for (int f = 0; f < 4; f++) {
                b(g, -2.8f, f * 1.4f, -1.8f, 2.8f, f * 1.4f + 0.8f, 1.8f, CHROME);
                b(g, -2.2f, f * 1.4f + 0.7f, -1.3f, 2.2f, f * 1.4f + 1.5f, 1.3f, GLOSS_BLACK);
            }
            ms.pop();
        }
        bm(g, 3.4f, 4.4f, -1, 3.8f, 7, 3, CHROME);                                     // primary cover
        // teardrop tank with a chrome cap, low saddle, pillion pad and sissy bar
        taper(g, -1, new float[][]{{-4.4f, 11.6f}, {4.4f, 11.6f}, {3.6f, 15}, {-3.6f, 15}}, 8.5f, new float[][]{{-2.8f, 12.6f}, {2.8f, 12.6f}, {2.2f, 15.6f}, {-2.2f, 15.6f}}, PAINT);
        b(g, -0.6f, 15, 1, 0.6f, 15.2f, 7, CHROME);                                    // tank strip
        b(g, -4.6f, 7, -9, 4.6f, 9, -1, LEATHER);                                      // saddle
        b(g, -4.6f, 9, -9, 4.6f, 10, -7.6f, LEATHER);
        b(g, -3.6f, 9, -14, 3.6f, 10.6f, -9, LEATHER);                                 // pillion pad
        bm(g, 3, 10.6f, -15.4f, 3.8f, 20, -14.6f, CHROME);                             // sissy bar
        b(g, -3.8f, 18.6f, -15.4f, 3.8f, 20, -14.6f, CHROME);
        b(g, -3, 13, -15.2f, 3, 18.6f, -14.8f, LEATHER);
        // deep rear fender over the wheel, tail light, saddlebags
        b(g, -3.4f, 9.8f, -16.6f, 3.4f, 10.8f, -6, PAINT);
        b(g, -3.4f, 5, -17.2f, 3.4f, 10.8f, -16.2f, PAINT);
        b(g, -1.4f, 8, -17.6f, 1.4f, 9.4f, -17.2f, TAILLIGHT);
        bm(g, 4.4f, 5.4f, -16, 7.6f, 10.4f, -8, LEATHER);
        bm(g, 7.6f, 8, -14, 7.9f, 9.2f, -10, CHROME);                                  // bag buckles
        // long chrome pipes along the right, forward floorboards
        g.bar(-2.6f * U, 6 * U, 4 * U, -4.2f * U, 4.2f * U, -2 * U, 1.6f * U, 1.6f * U, CHROME);
        g.bar(-4.2f * U, 4.2f * U, -2 * U, -4.6f * U, 4.8f * U, -18 * U, 1.8f * U, 1.8f * U, CHROME);
        g.bar(-2.6f * U, 9 * U, 0, -5 * U, 6.4f * U, -3 * U, 1.6f * U, 1.6f * U, CHROME);
        g.bar(-5 * U, 6.4f * U, -3 * U, -5.4f * U, 7 * U, -18.4f * U, 1.8f * U, 1.8f * U, CHROME);
        bm(g, 3.6f, 3.6f, 5.6f, 8.4f, 4.2f, 9.6f, TREAD);                              // floorboards
        bm(g, 3.4f, 3.2f, 6.6f, 4, 3.6f, 8.6f, SILVER);
        bm(g, 3.2f, 5.4f, -7.4f, 5.6f, 6, -6.4f, SILVER);                               // passenger pegs
    }

    // ===================================================================== dirt bike (Ironside Trail)

    private static void dirt(Gfx g, Geo k, boolean lamps) {
        for (int s = 1; s >= -1; s -= 2) {
            g.bar(s * 2.2f * U, 19 * U, 7 * U, s * 2.6f * U, 6 * U, 0, 1.2f * U, 1.2f * U, SILVER);
            g.bar(s * 2.6f * U, 13 * U, 0, s * 2.6f * U, 11 * U, -12 * U, 1.2f * U, 1.2f * U, SILVER);
        }
        b(g, -2.8f, 5, -3, 2.8f, 11, 4, GLOSS_BLACK);                                  // engine
        b(g, -2.4f, 11, -1, 2.4f, 13, 3, SILVER);
        b(g, -3, 3.4f, -2, 3, 5, 4, SILVER);                                           // skid plate
        // tank and radiator shrouds, long flat seat, high tail
        taper(g, -2, new float[][]{{-3.6f, 13}, {3.6f, 13}, {3, 16.6f}, {-3, 16.6f}}, 7.5f, new float[][]{{-3, 14.6f}, {3, 14.6f}, {2.4f, 18}, {-2.4f, 18}}, PAINT);
        bm(g, 3, 10.6f, 2.6f, 4.6f, 16.4f, 8.6f, PAINT);
        bm(g, 3.4f, 11.4f, 4, 4.8f, 15.4f, 8, GRILLE);
        b(g, -3, 11, -13, 3, 12.6f, 3, SEAT);
        taper(g, -13, new float[][]{{-2.6f, 11.4f}, {2.6f, 11.4f}, {2.6f, 12.8f}, {-2.6f, 12.8f}}, -21, new float[][]{{-1.6f, 12.6f}, {1.6f, 12.6f}, {1.6f, 13.6f}, {-1.6f, 13.6f}}, PAINT);
        bm(g, 2.6f, 8, -12, 3.6f, 12.4f, -4, PAINT);                                   // side panels
        b(g, -1.2f, 12.6f, -21.4f, 1.2f, 13.4f, -21, TAILLIGHT);
        // high pipe on the right
        g.bar(-1.6f * U, 8 * U, 3 * U, -3.2f * U, 10 * U, -6 * U, 1.6f * U, 1.6f * U, EXHAUST);
        b(g, -4.6f, 9.4f, -16, -2.6f, 11.8f, -6, SILVER);
        pegs(g, 3, 5.8f, -3, 3, 5.8f, -3);
    }

    private static void pegs(Gfx g, float x, float y, float z, float px, float py, float pz) {
        bm(g, x, y, z - 0.5f, x + 2.4f, y + 0.8f, z + 0.5f, SILVER);
        if (pz != z || py != y) {
            bm(g, px, py, pz - 0.5f, px + 2.2f, py + 0.8f, pz + 0.5f, SILVER);
        }
    }

    /** Side stand on the left, pivoting under the engine: down (1) when parked, folded back along the frame when ridden. */
    private static void kickstand(Gfx g, CarType t, float down) {
        float y = t == CarType.DIRT_BIKE ? 6 : t == CarType.CRUISER ? 4.2f : 5.2f, z = -1.5f, x = 3.6f;
        float leg = y + 1.2f;
        MatrixStack ms = g.stack();
        ms.push();
        ms.translate(x * U, y * U, z * U);
        // folded: pointing back, tucked up; down: reaching to the ground, splayed out a little to the side
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-95f + 85f * down));
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(22f * down));
        b(g, -0.5f, -leg, -0.5f, 0.5f, 0, 0.5f, GLOSS_BLACK);
        b(g, -0.9f, -leg - 0.4f, -1, 0.9f, -leg + 0.4f, 1, GLOSS_BLACK);               // foot
        ms.pop();
    }

    /** The fuel cap on top of the tank: a chrome disc on a hinge at its front, flipping up to fill. */
    private static void tankCap(Gfx g, CarType t, float open) {
        float[] c = t.fuelCap();
        MatrixStack ms = g.stack();
        ms.push();
        ms.translate(c[0], c[1], c[2] + 1.2f * U);
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-open * 100f));
        b(g, -1.2f, -0.05f, -2.4f, 1.2f, 0.45f, 0, CHROME);
        ms.pop();
        if (open > 0.3f) {
            b(g, -0.7f, c[1] / U - 0.3f, c[2] / U - 1.9f, 0.7f, c[1] / U - 0.05f, c[2] / U - 0.5f, GLOSS_BLACK);
        }
    }
}
