package com.motorworks.client;

import com.motorworks.CarType;

import static com.motorworks.client.Gfx.*;

/**
 * The three built-in cars, in a blocky Minecraft-like style made of flat, straight-edged solids: boxes, wedges,
 * tapered blocks, trapezoid prisms, 45-degree corner pieces and octagonal wheels. Nothing is curved. Lamps, grilles,
 * door lines, handles and badges are flat colour plates laid a hair in front of the faces (on sloped faces too), so
 * they read as flush detail and never stick out.
 *
 * Units in the builders are pixels (1/16 block). Model space: +Z forward, +X the car's left, Y up, origin on the ground
 * at the car's centre.
 */
final class CarModels {
    private CarModels() {
    }

    static final float U = 1f / 16f;

    // ===================================================================== wheels

    /** Wheel layout per car (blocks): radius, width, hub x, front z, rear z, spokes, rim material, caliper material. */
    static float[] wheelSpec(CarType type) {
        if (type.design != null) {
            return StudioModels.wheelSpec(type.design);
        }
        if (type == CarType.SEDAN) {
            return new float[]{0.36f, 5 * U, 12.5f * U, 21 * U, -21 * U, 5, RIM, DISC};
        } else if (type == CarType.SPORTS) {
            return new float[]{0.36f, 6 * U, 12 * U, 20 * U, -19.5f * U, 5, SILVER, DISC};
        } else if (type == CarType.HATCH) {
            return new float[]{0.36f, 5 * U, 12.5f * U, 21 * U, -15 * U, 5, SILVER, DISC};
        } else if (type == CarType.TAXI || type == CarType.WAGON) {
            return new float[]{0.36f, 5 * U, 12.5f * U, 21 * U, -21 * U, 5, SILVER, DISC};
        } else if (type == CarType.POLICE) {
            return new float[]{0.36f, 5 * U, 12.5f * U, 21 * U, -21 * U, 6, GRILLE, DISC};
        } else if (type == CarType.OFFROAD) {
            return new float[]{0.50f, 6 * U, 13.5f * U, 23 * U, -22 * U, 6, SILVER, UNDER};
        } else if (type == CarType.ARC) {
            return new float[]{0.36f, 5 * U, 12.5f * U, 20 * U, -20 * U, 10, GRILLE, DISC};
        } else if (type == CarType.APEX) {
            return new float[]{0.37f, 6 * U, 12 * U, 20 * U, -21 * U, 10, GRILLE, CALIPER};
        } else if (type == CarType.COUPE) {
            return new float[]{0.36f, 5 * U, 12.5f * U, 21 * U, -21 * U, 5, CHROME, DISC};
        } else if (type == CarType.BOX_TRUCK) {
            return new float[]{0.50f, 6 * U, 14.5f * U, 36 * U, -35 * U, 8, SILVER, UNDER};
        } else if (type == CarType.BUS) {
            return new float[]{0.55f, 7 * U, 17 * U, 40 * U, -36 * U, 8, SILVER, UNDER};
        } else if (type == CarType.RV) {
            return new float[]{0.50f, 6 * U, 15 * U, 55 * U, -34 * U, 8, SILVER, UNDER};
        }
        return new float[]{0.44f, 6 * U, 13 * U, 23 * U, -22 * U, 6, SILVER, UNDER};   // pickup, SUV, minivan
    }

    /**
     * The fuel filler door on the right-hand rear quarter: a small painted flap with a dark seam, hinged at its front
     * edge. Open (0..1) swings it out to show the black filler cap (hidden while a pump nozzle is in it).
     */
    static void fuelCap(Gfx g, CarType type, float open, boolean nozzleIn) {
        float[] c = type.fuelCap();
        float sx = c[0], y = c[1], z = c[2], h = 0.07f;
        g.box(sx - 0.004f, y - h - 0.01f, z - h - 0.01f, sx, y + h + 0.01f, z + h + 0.01f, Gfx.TRIM);       // seam / recess
        if (open > 0.25f && !nozzleIn) {
            g.box(sx - 0.022f, y - 0.035f, z - 0.035f, sx - 0.004f, y + 0.035f, z + 0.035f, Gfx.GLOSS_BLACK);  // filler cap
            g.box(sx - 0.026f, y - 0.008f, z - 0.03f, sx - 0.022f, y + 0.008f, z + 0.03f, Gfx.TRIM);           // its grip
        }
        net.minecraft.client.util.math.MatrixStack ms = g.stack();
        ms.push();
        ms.translate(sx - 0.0085f, y, z + h);
        ms.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(open * 105f));
        g.box(-0.0035f, -h, -2 * h, 0.0035f, h, 0f, Gfx.PAINT);                                            // the door
        g.box(-0.0055f, -0.012f, -2 * h + 0.012f, -0.0035f, 0.012f, -2 * h + 0.03f, Gfx.TRIM);              // finger notch
        ms.pop();
    }

    static void wheels(Gfx g, CarType type, float steer, float spin) {
        wheels(g, type, -1, steer, spin);
    }

    /** {@code fitted}: a wheel design put on with the rim wrench, or -1 for the car's own. */
    static void wheels(Gfx g, CarType type, int fitted, float steer, float spin) {
        if (type.design != null) {
            StudioModels.wheels(g, type.design, fitted, steer, spin);
            return;
        }
        float[] w = wheelSpec(type);
        for (int k = 0; k < 4; k++) {
            int side = (k & 1) == 0 ? 1 : -1;
            boolean front = k < 2;
            net.minecraft.client.util.math.MatrixStack ms = g.stack();
            ms.push();
            ms.translate(side * w[2], w[0], front ? w[3] : w[4]);
            if (front && steer != 0f) {
                ms.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(steer));
            }
            g.caliper(side, w[0], w[1], (int) w[7]);
            ms.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(spin));
            // model years: classic steel wheels with plain hubcaps, modern dark ten-spoke alloys
            int spokes = (int) w[5], rimMat = (int) w[6];
            if (g.era() == 3 && type != CarType.OFFROAD) {
                spokes = 0;
                rimMat = PAINT;                         // 70s: body-coloured steel wheels, chrome cap, whitewalls
            } else if (g.era() == 0 && type != CarType.OFFROAD) {
                spokes = 0;
                rimMat = SILVER;
            } else if (g.era() == 2 && type != CarType.OFFROAD) {
                spokes = 10;
                rimMat = GRILLE;
            }
            if (fitted >= 0) {
                g.wheel(side, w[0], w[1], fitted, g.era() == 2 ? GRILLE : SILVER);
            } else {
                g.blockWheel(side, w[0], w[1], spokes, rimMat);
            }
            ms.pop();
        }
    }

    // ======================================================================= body

    static void body(Gfx g, CarType type, float steer) {
        body(g, type, steer, null);
    }

    /** The body with its doors: door[i] is how far door i is open (i = 2 * door number + 0 left / 1 right). */
    static void body(Gfx g, CarType type, float steer, float[] door) {
        if (type == CarType.OFFROAD) {
            // lift kit: the whole body (and its cabin) sits two pixels higher on bigger wheels
            g.stack().push();
            g.stack().translate(0f, LIFT, 0f);
            openings(g, type, door);
            offroader(g);
            Dress.all(g, type);
            live(g, type, steer);
            doors(g, type, door);
            g.stack().pop();
            return;
        }
        openings(g, type, door);
        bodyOnly(g, type, steer);
        doors(g, type, door);
    }

    /** Cut the body away where doors are open (Gfx drops or splits everything inside the opening). */
    private static void openings(Gfx g, CarType type, float[] door) {
        g.cuts.clear();
        if (door == null) {
            return;
        }
        CarType.Door[] ds = type.doors();
        for (int i = 0; i < ds.length * 2 && i < door.length; i++) {
            if (door[i] > 0.002f && ds[i / 2].on(i % 2)) {
                CarType.Door d = ds[i / 2];
                float s = i % 2 == 0 ? 1f : -1f;
                g.cuts.add(new float[]{s, d.xin, d.xo + 0.06f, d.zr, d.zf, d.sill, d.belt});
                if (d.window) {
                    g.cuts.add(new float[]{s, d.xin, d.xo + 0.06f, d.uzr, d.uzf, d.belt, d.top, 1});
                }
            }
        }
    }

    /** Open doors, swung out on their front hinges (or slid back), with jambs round the openings. */
    private static void doors(Gfx g, CarType type, float[] door) {
        g.cuts.clear();
        if (door == null) {
            return;
        }
        CarType.Door[] ds = type.doors();
        net.minecraft.client.util.math.MatrixStack ms = g.stack();
        for (int i = 0; i < ds.length * 2 && i < door.length; i++) {
            float open = door[i];
            if (open <= 0.002f || !ds[i / 2].on(i % 2)) {
                continue;
            }
            CarType.Door d = ds[i / 2];
            float s = i % 2 == 0 ? 1f : -1f;
            // jambs: the painted edges of the opening
            float xi = Math.min(s * d.xin, s * (d.xo - 0.004f)), xa = Math.max(s * d.xin, s * (d.xo - 0.004f));
            g.box(xi, d.sill + 0.02f, d.zr, xa, d.belt, d.zr + 0.02f, d.white ? WHITE : PAINT);
            g.box(xi, d.sill + 0.02f, d.zf - 0.02f, xa, d.belt, d.zf, d.white ? WHITE : PAINT);
            float xc = s * (d.xin + 0.102f), xe = s * (d.xo - 0.004f);                // (the cabin floor carries on from its inner edge)
            g.box(Math.min(xc, xe), d.sill + 0.002f, d.zr + 0.003f, Math.max(xc, xe), d.sill + 0.0268f, d.zf - 0.003f, SILVER);                                     // scuff plate
            ms.push();
            if (d.sliding) {
                // out past the body side first, then back along it
                ms.translate(s * (d.xo - d.xin + 0.02f) * Math.min(1f, open * 4f), 0f, d.zf - open * (d.zf - d.zr) * 0.95f);
            } else {
                ms.translate(s * d.xo, 0f, d.zf);
                ms.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(-s * open * 68f));
                ms.translate(-s * d.xo, 0f, -d.zf);
                ms.translate(0f, 0f, 0f);
            }
            if (d.sliding) {
                ms.translate(0f, 0f, -d.zf);
            }
            boolean dressed = Dress.leaf(g, type, d, s);
            drawDoor(g, d, s, dressed);
            ms.pop();
        }
    }

    /** One door panel in place (as if shut), at model coordinates. */
    private static void drawDoor(Gfx g, CarType.Door d, float s, boolean dressed) {
        float x0 = s * (d.xo - 0.06f), x1 = s * d.xo, xc = s * d.xin;
        int skin = d.white ? WHITE : PAINT;
        float h = d.belt - d.sill, len = d.zf - d.zr;
        if (d.white) {                                                                                        // the camper's door: a window in it
            float wy0 = d.belt - 14 * U, wy1 = d.belt - 4 * U, wz0 = d.zr + 4 * U, wz1 = d.zf - 4 * U, f = 0.6f * U;
            ring(g, x0, x1, d.sill, d.belt, d.zr, d.zf, wy0, wy1, wz0, wz1, skin);
            ring(g, xc, x0, d.sill + 0.03f, d.belt - 0.02f, d.zr + 0.01f, d.zf - 0.01f, wy0, wy1, wz0, wz1, DOORCARD);
            ring(g, xc - s * 0.012f, x1 + s * 0.012f, wy0 - f, wy1 + f, wz0 - f, wz1 + f,
                    wy0 + 0.006f, wy1 - 0.006f, wz0 + 0.006f, wz1 - 0.006f, SILVER);
            float xg = (xc + x1) / 2f;
            g.quadN(GLASS, new float[][]{{xg, wy0, wz0}, {xg, wy0, wz1}, {xg, wy1, wz1}, {xg, wy1, wz0}},
                    new float[][]{{s, 0, 0}, {s, 0, 0}, {s, 0, 0}, {s, 0, 0}});
        } else {
            g.box(Math.min(x0, x1), d.sill, d.zr, Math.max(x0, x1), d.belt, d.zf, skin);                      // skin
            g.box(Math.min(xc, x0), d.sill + 0.03f, d.zr + 0.01f, Math.max(xc, x0), d.belt - 0.02f, d.zf - 0.01f, DOORCARD);
        }
        float ya = d.belt - 0.30f * Math.min(1f, h / 0.65f);
        float xr = xc - s * 0.002f;
        g.box(Math.min(xr, xr - s * 0.05f), ya, d.zr + 0.06f, Math.max(xr, xr - s * 0.05f), ya + 0.05f, d.zf - 0.08f, DASHPAD); // armrest
        if (h > 0.4f) {
            float py = d.sill + 0.06f, pt = py + Math.min(0.14f, h * 0.25f);
            float xp = xc - s * 0.002f;
            g.box(Math.min(xp, xp - s * 0.04f), py, d.zr + 0.08f, Math.max(xp, xp - s * 0.04f), pt, d.zr + len * 0.55f, DASHPAD); // map pocket
            if (len > 0.6f) {
                g.box(Math.min(xp, xp - s * 0.01f), py + 0.01f, d.zf - 0.30f, Math.max(xp, xp - s * 0.01f), py + 0.15f, d.zf - 0.12f, GRILLE); // speaker
            }
        }
        float xh = xc - s * 0.002f;
        g.box(Math.min(xh, xh - s * 0.012f), ya + 0.09f, d.zf - 0.24f, Math.max(xh, xh - s * 0.012f), ya + 0.13f, d.zf - 0.13f, CHROME); // inside handle
        g.box(Math.min(xc, x0), d.belt - 0.02f, d.zr + 0.003f, Math.max(xc, x0), d.belt + 0.003f, d.zf - 0.003f, SILVER);                  // belt trim
        float hz = d.handleZ();
        if (!dressed)
            g.box(Math.min(x1, x1 + s * 0.012f), d.belt - 0.10f, hz - 0.07f, Math.max(x1, x1 + s * 0.012f), d.belt - 0.06f, hz + 0.07f, CHROME);
        // hinges, tucked behind the front edge
        float hx0 = s * (d.xo - 0.10f), hx1 = s * (d.xo - 0.065f);
        for (float hy : new float[]{d.sill + Math.min(0.12f, h * 0.2f), d.belt - Math.min(0.20f, h * 0.3f)}) {
            g.box(Math.min(hx0, hx1), hy, d.zf - 0.04f, Math.max(hx0, hx1), hy + 0.07f, d.zf - 0.005f, GLOSS_BLACK);
        }
        if (d.window) {
            float xb = s * d.xb, xt = s * d.xt;
            g.bar(xb, d.belt, d.bzr, xt, d.top, d.tzr, 0.04f, 0.04f, skin);                                     // rear upright
            g.bar(xb, d.belt, d.bzf, xt, d.top, d.tzf, 0.04f, 0.04f, skin);                                     // front, along the A-pillar
            g.box(Math.min(xt - s * 0.02f, xt + s * 0.02f), d.top - 0.04f, d.tzr, Math.max(xt - s * 0.02f, xt + s * 0.02f), d.top, d.tzf, skin);
            g.quadN(GLASS, new float[][]{{xb, d.belt, d.bzr}, {xb, d.belt, d.bzf}, {xt, d.top - 0.04f, d.tzf}, {xt, d.top - 0.04f, d.tzr}},
                    new float[][]{{s, 0, 0}, {s, 0, 0}, {s, 0, 0}, {s, 0, 0}});
        }
    }

    /** A slab between x = xa and xb with a rectangular hole through it. */
    private static void ring(Gfx g, float xa, float xb, float y0, float y1, float z0, float z1, float hy0, float hy1, float hz0, float hz1, int m) {
        float a = Math.min(xa, xb), c = Math.max(xa, xb);
        g.box(a, y0, z0, c, hy0, z1, m);
        g.box(a, hy1, z0, c, y1, z1, m);
        g.box(a, hy0, z0, c, hy1, hz0, m);
        g.box(a, hy0, hz1, c, hy1, z1, m);
    }

    private static void bodyOnly(Gfx g, CarType type, float steer) {
        if (type.design != null) {
            StudioModels.draw(g, type.design, steer);
            return;
        }
        if (type == CarType.SEDAN) {
            sedan(g);
        } else if (type == CarType.SPORTS) {
            sports(g);
        } else if (type == CarType.PICKUP) {
            pickup(g);
        } else if (type == CarType.HATCH) {
            hatch(g);
        } else if (type == CarType.SUV) {
            suv(g);
        } else if (type == CarType.TAXI) {
            sedan(g);
            taxiKit(g);
        } else if (type == CarType.POLICE) {
            sedan(g);
            policeKit(g);
        } else if (type == CarType.WAGON) {
            wagon(g);
        } else if (type == CarType.VAN) {
            van(g);
        } else if (type == CarType.ARC) {
            arc(g);
        } else if (type == CarType.APEX) {
            apex(g);
        } else if (type == CarType.COUPE) {
            BigModels.coupe(g);
        } else if (type == CarType.MINIVAN) {
            BigModels.minivan(g);
        } else if (type == CarType.BOX_TRUCK) {
            BigModels.boxTruck(g);
        } else if (type == CarType.BUS) {
            BigModels.bus(g);
        } else if (type == CarType.RV) {
            BigModels.rv(g);
        }
        if (Dress.of(type) != null) {
            Dress.all(g, type);
        }
        live(g, type, steer);
    }

    /**
     * Where the driver's controls are, in the car's model space (blocks, before any lift): steering wheel hub
     * {x, y, z}, column tilt (degrees), then the shifter knob {y, z} on the centre line. The driver's arms aim at these.
     */
    static float[] controls(CarType type) {
        if (type.design != null) {
            return StudioModels.controls(type.design);
        }
        if (type == CarType.SPEEDBOAT) {
            return new float[]{0.45f, 1.36f, 0.62f, 30f, 1.34f, 0.575f};
        } else if (type == CarType.SAILBOAT) {
            return new float[]{0f, 1.30f, -1.85f, 80f, 1.0f, -1.9f};
        } else if (type == CarType.YACHT) {
            return new float[]{0.40f, 2.38f, 1.31f, 30f, 2.2f, 1.35f};
        } else if (type == CarType.SPORTS) {
            return new float[]{0.36f, 0.80f, 0.22f, 25f, 0.16f + 0.41f, 0.76f - 0.54f};
        } else if (type == CarType.ARC) {
            return new float[]{0.40f, 0.92f, 0.26f, 26f, 0.25f + 0.41f, 0.75f - 0.54f};
        } else if (type == CarType.APEX) {
            return new float[]{0.36f, 0.72f, 0.22f, 24f, 0.14f + 0.41f, 0.76f - 0.54f};
        } else if (type == CarType.HATCH) {
            return new float[]{0.38f, 0.97f, 0.31f, 28f, 5 * U + 0.41f, 14 * U - 0.54f};
        } else if (type == CarType.BOX_TRUCK) {
            return new float[]{0.41f, 1.14f, 0.34f + 13 * U, 28f, 0.46f + 0.41f, 0.78f - 0.54f + 13 * U};
        } else if (type == CarType.RV) {
            return new float[]{0.41f, 1.14f, 0.34f + 2f, 28f, 0.46f + 0.41f, 0.78f - 0.54f + 2f};
        } else if (type == CarType.BUS) {
            return new float[]{0.75f, 1.55f, 1.68f, 38f, 1.10f, 1.60f};
        } else if (type == CarType.PICKUP || type == CarType.SUV || type == CarType.VAN || type == CarType.OFFROAD || type == CarType.MINIVAN) {
            return new float[]{0.41f, 1.14f, 0.34f, 28f, 0.46f + 0.41f, 0.78f - 0.54f};
        }
        return new float[]{0.41f, 0.97f, 0.31f, 28f, 5 * U + 0.41f, 14 * U - 0.54f};   // sedan family
    }

    /** Police cars: the laptop tray's centre (x, y, z) and the way it turns to face the driver (degrees about +y). */
    static final float[] LAPTOP_TRAY = {-0.01f, 0.69f, 0.03f, -30f};

    /** A square rod from a to b (block units, car frame). */
    private static void rod(Gfx g, float ax, float ay, float az, float bx, float by, float bz, float half, int mat) {
        float dx = bx - ax, dy = by - ay, dz = bz - az;
        float h = (float) Math.sqrt(dx * dx + dz * dz), len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        net.minecraft.client.util.math.MatrixStack ms = g.stack();
        ms.push();
        ms.translate(ax, ay, az);
        ms.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees((float) Math.toDegrees(Math.atan2(dx, dz))));
        ms.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees((float) Math.toDegrees(Math.atan2(h, dy))));
        g.box(-half, 0f, -half, half, len, half, mat);
        ms.pop();
    }

    /**
     * Police cars: a boom-arm laptop mount. A pedestal on the console beside the gear lever, a short post, two arm
     * segments with knuckle joints that reach back over the console, and a tray with a grab handle on the driver's side
     * for swinging it round. With {@code rugged}, the Police Laptop's own rugged model sits on the tray; otherwise the
     * car renderer puts the Devices Mod laptop it was made from there.
     */
    static void policeLaptop(Gfx g, boolean rugged) {
        float[] post = {-0.17f, 0.25f, 0.24f}, top = {-0.17f, 0.60f, 0.24f}, elbow = {-0.11f, 0.64f, 0.12f};
        float[] t = LAPTOP_TRAY;
        g.box(post[0] - 0.06f, post[1], post[2] - 0.06f, post[0] + 0.06f, post[1] + 0.025f, post[2] + 0.06f, GLOSS_BLACK);   // pedestal
        rod(g, post[0], post[1] + 0.025f, post[2], top[0], top[1], top[2], 0.018f, SILVER);                                // post
        g.box(top[0] - 0.026f, top[1] - 0.02f, top[2] - 0.026f, top[0] + 0.026f, top[1] + 0.02f, top[2] + 0.026f, GLOSS_BLACK);  // knuckle
        rod(g, top[0], top[1], top[2], elbow[0], elbow[1], elbow[2], 0.015f, SILVER);                                    // boom
        g.box(elbow[0] - 0.024f, elbow[1] - 0.02f, elbow[2] - 0.024f, elbow[0] + 0.024f, elbow[1] + 0.02f, elbow[2] + 0.024f, GLOSS_BLACK);  // elbow
        rod(g, elbow[0], elbow[1], elbow[2], t[0], t[1] - 0.045f, t[2], 0.013f, SILVER);                              // forearm
        g.box(t[0] - 0.02f, t[1] - 0.05f, t[2] - 0.02f, t[0] + 0.02f, t[1] - 0.035f, t[2] + 0.02f, GLOSS_BLACK);        // tilt head
        net.minecraft.client.util.math.MatrixStack ms = g.stack();
        ms.push();
        ms.translate(t[0], t[1], t[2]);
        ms.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(t[3]));
        g.box(-0.13f, -0.035f, -0.10f, 0.13f, -0.02f, 0.10f, GLOSS_BLACK);                       // tray
        g.box(-0.13f, -0.02f, -0.10f, 0.13f, -0.008f, -0.09f, GLOSS_BLACK);                      // tray lip (driver's side)
        // grab handle sticking out of the tray's driver-side corner, for swinging the arm round
        g.box(0.13f, -0.03f, -0.075f, 0.175f, -0.02f, -0.065f, SILVER);
        g.box(0.13f, -0.03f, -0.015f, 0.175f, -0.02f, -0.005f, SILVER);
        g.box(0.165f, -0.032f, -0.078f, 0.18f, -0.018f, -0.002f, GLOSS_BLACK);
        if (rugged) {
            g.box(-0.11f, -0.02f, -0.085f, 0.11f, -0.002f, 0.075f, DASHPAD);                     // base
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    float cx = sx * 0.105f, cz = sz > 0 ? 0.07f : -0.08f;
                    g.box(cx - 0.012f, -0.022f, cz - 0.012f, cx + 0.012f, 0.0f, cz + 0.012f, GLOSS_BLACK);
                }
            }
            g.box(-0.09f, -0.002f, -0.025f, 0.09f, 0.0f, 0.06f, GRILLE);                         // keyboard
            g.box(-0.03f, -0.002f, -0.07f, 0.03f, 0.0f, -0.04f, GLOSS_BLACK);                    // trackpad
            ms.push();
            ms.translate(0f, -0.002f, 0.075f);                                                   // hinge at the far edge
            ms.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(14f));  // lid leaned back
            g.box(-0.11f, 0f, 0f, 0.11f, 0.135f, 0.016f, DASHPAD);                               // lid
            g.box(-0.095f, 0.012f, -0.002f, 0.095f, 0.123f, 0f, SCREEN);                          // screen, facing the driver
            g.box(-0.02f, 0.11f, 0.016f, 0.02f, 0.125f, 0.0175f, BADGE);                         // badge on the back
            ms.pop();
        }
        ms.pop();
    }

    private static void steering(Gfx g, CarType type, float steer) {
        float[] c = controls(type);
        g.steeringWheel(c[0], c[1], c[2], c[3], steer);
    }

    /** How far the off-roader's body is lifted (blocks). */
    static final float LIFT = 2 * U;

    /** Steering wheel (turns with the steering) and the flat, toed-in wing mirrors. */
    private static void live(Gfx g, CarType type, float steer) {
        if (type == CarType.SEDAN) {
            steering(g, type, steer);
            g.mirrors(15 * U, 15.5f * U, 13 * U, 0.12f, 0.05f, 0.20f, 0.12f, 0.035f, 24f, PAINT);
        } else if (type == CarType.SPORTS) {
            steering(g, type, steer);
            g.mirrors(15 * U, 14 * U, 11.5f * U, 0.10f, 0.04f, 0.17f, 0.10f, 0.03f, 24f, PAINT);
        } else if (type == CarType.PICKUP) {
            steering(g, type, steer);
            g.mirrors(16 * U, 20.5f * U, 12 * U, 0.18f, 0.06f, 0.16f, 0.26f, 0.04f, 22f, GLOSS_BLACK);
        } else if (type == CarType.HATCH) {
            steering(g, type, steer);
            g.mirrors(15 * U, 15.5f * U, 13 * U, 0.12f, 0.05f, 0.20f, 0.12f, 0.035f, 24f, PAINT);
        } else if (type == CarType.SUV) {
            steering(g, type, steer);
            g.mirrors(16 * U, 20.5f * U, 12 * U, 0.16f, 0.06f, 0.18f, 0.22f, 0.04f, 22f, PAINT);
        } else if (type == CarType.TAXI || type == CarType.POLICE || type == CarType.WAGON) {
            steering(g, type, steer);
            g.mirrors(15 * U, 15.5f * U, 13 * U, 0.12f, 0.05f, 0.20f, 0.12f, 0.035f, 24f, type == CarType.POLICE ? GLOSS_BLACK : PAINT);
        } else if (type == CarType.VAN) {
            steering(g, type, steer);
            g.mirrors(16 * U, 20.5f * U, 12 * U, 0.18f, 0.06f, 0.16f, 0.26f, 0.04f, 22f, GLOSS_BLACK);
        } else if (type == CarType.OFFROAD) {
            steering(g, type, steer);
            g.mirrors(16 * U, 20.5f * U, 12 * U, 0.16f, 0.06f, 0.16f, 0.20f, 0.04f, 22f, GLOSS_BLACK);
        } else if (type == CarType.ARC) {
            steering(g, type, steer);
            g.mirrors(15 * U, 14 * U, 11.5f * U, 0.10f, 0.04f, 0.17f, 0.10f, 0.03f, 24f, GLOSS_BLACK);
        } else if (type == CarType.APEX) {
            steering(g, type, steer);
            g.mirrors(15 * U, 11 * U, 11 * U, 0.10f, 0.04f, 0.16f, 0.09f, 0.03f, 24f, PAINT);
        } else if (type == CarType.COUPE) {
            steering(g, type, steer);
            g.mirrors(15 * U, 15.5f * U, 13 * U, 0.12f, 0.05f, 0.20f, 0.12f, 0.035f, 24f, CHROME);
        } else if (type == CarType.MINIVAN) {
            steering(g, type, steer);
            g.mirrors(16 * U, 20.5f * U, 12 * U, 0.16f, 0.06f, 0.18f, 0.22f, 0.04f, 22f, PAINT);
        } else if (type == CarType.BOX_TRUCK) {
            steering(g, type, steer);
            g.mirrors(16 * U, 20.5f * U, 25 * U, 0.26f, 0.06f, 0.16f, 0.30f, 0.04f, 18f, GLOSS_BLACK);
        } else if (type == CarType.RV) {
            steering(g, type, steer);
            g.mirrors(16 * U, 20.5f * U, 44 * U, 0.30f, 0.06f, 0.16f, 0.30f, 0.04f, 18f, GLOSS_BLACK);
        } else if (type == CarType.BUS) {
            steering(g, type, steer);
        }
    }

    // ============================================================ pixel helpers

    /** Box in pixels. */
    static void b(Gfx g, float x0, float y0, float z0, float x1, float y1, float z1, int m) {
        g.box(x0 * U, y0 * U, z0 * U, x1 * U, y1 * U, z1 * U, m);
    }

    /** Box in pixels plus its mirror image across the centre line (x0..x1 given for the +X side). */
    static void bm(Gfx g, float x0, float y0, float z0, float x1, float y1, float z1, int m) {
        b(g, x0, y0, z0, x1, y1, z1, m);
        b(g, -x1, y0, z0, -x0, y1, z1, m);
    }

    /** Straight slanted bar in pixels, mirrored: from (x, ya, za) to (x, yb, zb), w wide in X, t thick. */
    static void barM(Gfx g, float x, float ya, float za, float yb, float zb, float w, float t, int m) {
        g.bar(x * U, ya * U, za * U, x * U, yb * U, zb * U, w * U, t * U, m);
        g.bar(-x * U, ya * U, za * U, -x * U, yb * U, zb * U, w * U, t * U, m);
    }

    /** Height of plate layer n above the face it sits on, in blocks: well under a pixel, enough for the depth buffer. */
    private static float lift(int layer) {
        return 0.010f + 0.005f * layer;
    }

    private static void quad(Gfx g, int m, float[] n, float[]... v) {
        g.quadN(m, v, new float[][]{n, n, n, n});
    }

    /** Flat plate on a face at z (pixels) facing dir (+1 front, -1 back); x0..x1, y0..y1 in pixels. */
    static void zp(Gfx g, float z, int dir, float x0, float y0, float x1, float y1, int m, int layer) {
        float zz = z * U + dir * lift(layer);
        quad(g, m, new float[]{0, 0, dir}, new float[]{x0 * U, y0 * U, zz}, new float[]{x1 * U, y0 * U, zz},
                new float[]{x1 * U, y1 * U, zz}, new float[]{x0 * U, y1 * U, zz});
    }

    /** zp on both sides of the centre line (x0..x1 for the +X side). */
    static void zpM(Gfx g, float z, int dir, float x0, float y0, float x1, float y1, int m, int layer) {
        zp(g, z, dir, x0, y0, x1, y1, m, layer);
        zp(g, z, dir, -x1, y0, -x0, y1, m, layer);
    }

    /** Flat plate on both side faces at x = +-x (pixels), facing outwards; z0..z1, y0..y1 in pixels. */
    static void xpM(Gfx g, float x, float z0, float y0, float z1, float y1, int m, int layer) {
        for (int s = 1; s >= -1; s -= 2) {
            float xx = s * (x * U + lift(layer));
            quad(g, m, new float[]{s, 0, 0}, new float[]{xx, y0 * U, z0 * U}, new float[]{xx, y1 * U, z0 * U},
                    new float[]{xx, y1 * U, z1 * U}, new float[]{xx, y0 * U, z1 * U});
        }
    }

    /** Flat plate on both inner faces at x = +-x (pixels), facing the centre line (a truck bed's walls). */
    static void xpInM(Gfx g, float x, float z0, float y0, float z1, float y1, int m, int layer) {
        for (int s = 1; s >= -1; s -= 2) {
            float xx = s * (x * U - lift(layer));
            quad(g, m, new float[]{-s, 0, 0}, new float[]{xx, y0 * U, z0 * U}, new float[]{xx, y1 * U, z0 * U},
                    new float[]{xx, y1 * U, z1 * U}, new float[]{xx, y0 * U, z1 * U});
        }
    }

    /** Flat plate on a top face at y (pixels); x0..x1, z0..z1 in pixels. */
    static void yp(Gfx g, float y, float x0, float z0, float x1, float z1, int m, int layer) {
        float yy = y * U + lift(layer);
        quad(g, m, new float[]{0, 1, 0}, new float[]{x0 * U, yy, z0 * U}, new float[]{x1 * U, yy, z0 * U},
                new float[]{x1 * U, yy, z1 * U}, new float[]{x0 * U, yy, z1 * U});
    }

    static void ypM(Gfx g, float y, float x0, float z0, float x1, float z1, int m, int layer) {
        yp(g, y, x0, z0, x1, z1, m, layer);
        yp(g, y, -x1, z0, -x0, z1, m, layer);
    }

    /** A window pane through four points (pixels). */
    static void glass(Gfx g, float[] a, float[] b, float[] c, float[] d) {
        float[][] v = {{a[0] * U, a[1] * U, a[2] * U}, {b[0] * U, b[1] * U, b[2] * U}, {c[0] * U, c[1] * U, c[2] * U}, {d[0] * U, d[1] * U, d[2] * U}};
        float[] n = newell(v);
        if (n != null) {
            g.quadN(GLASS, v, new float[][]{n, n, n, n});
        }
    }

    // ------------------------------------------------------------ solids

    private static float[] px(float x, float y, float z) {
        return new float[]{x * U, y * U, z * U};
    }

    /**
     * Any six-sided solid with flat faces, in pixels: a[0..3] is one end loop, b[0..3] the other, a[i] joined to b[i].
     * Each loop is given as {x, y} pairs at its z (za, zb). Gives wedges, tapered blocks and trapezoid prisms.
     */
    static void taper(Gfx g, float za, float[][] a, float zb, float[][] b, int m) {
        g.hull(new float[][]{px(a[0][0], a[0][1], za), px(a[1][0], a[1][1], za), px(a[2][0], a[2][1], za), px(a[3][0], a[3][1], za),
                px(b[0][0], b[0][1], zb), px(b[1][0], b[1][1], zb), px(b[2][0], b[2][1], zb), px(b[3][0], b[3][1], zb)}, m);
    }

    /** Solid whose cross-section is the quad zy ({z, y} pairs) in the side view, extruded from x0 to x1 (pixels). */
    static void prismX(Gfx g, float x0, float x1, float[][] zy, int m) {
        g.hull(new float[][]{px(x0, zy[0][1], zy[0][0]), px(x0, zy[1][1], zy[1][0]), px(x0, zy[2][1], zy[2][0]), px(x0, zy[3][1], zy[3][0]),
                px(x1, zy[0][1], zy[0][0]), px(x1, zy[1][1], zy[1][0]), px(x1, zy[2][1], zy[2][0]), px(x1, zy[3][1], zy[3][0])}, m);
    }

    static void prismXM(Gfx g, float x0, float x1, float[][] zy, int m) {
        prismX(g, x0, x1, zy, m);
        prismX(g, -x1, -x0, zy, m);
    }

    /** Solid whose cross-section is the quad xy ({x, y} pairs) in the front view, extruded from z0 to z1 (pixels). */
    static void prismZ(Gfx g, float z0, float z1, float[][] xy, int m) {
        taper(g, z0, xy, z1, xy, m);
    }

    /**
     * A straight post (pillar, strut) from a bottom point to a top point, both sides of the car: w pixels wide in X,
     * t pixels deep in Z (reaching back from the given z). The ends are level, the sides slant.
     */
    static void postM(Gfx g, float[] bot, float[] top, float w, float t, int m) {
        for (int s = 1; s >= -1; s -= 2) {
            float xb = s * bot[0], xt = s * top[0], h = w / 2f;
            g.hull(new float[][]{px(xb - h, bot[1], bot[2] - t), px(xb + h, bot[1], bot[2] - t), px(xb + h, bot[1], bot[2]), px(xb - h, bot[1], bot[2]),
                    px(xt - h, top[1], top[2] - t), px(xt + h, top[1], top[2] - t), px(xt + h, top[1], top[2]), px(xt - h, top[1], top[2])}, m);
        }
    }

    /**
     * Wheel arch with 45-degree cut corners: a triangular corner piece at each top corner of the opening, which is
     * centred on z = zc, half-length {@code half}, top at y = top; corners are {@code c} pixels; the arch wall spans x = xi..xo.
     */
    static void archCorners(Gfx g, float zc, float half, float top, float c, float xi, float xo, int m) {
        prismXM(g, xi, xo, new float[][]{{zc - half, top - c}, {zc - half, top}, {zc - half + c, top}, {zc - half, top - c}}, m);
        prismXM(g, xi, xo, new float[][]{{zc + half, top - c}, {zc + half, top}, {zc + half - c, top}, {zc + half, top - c}}, m);
    }

    /** Quad in the side planes x = +-x (pixels), corners as {z, y}, facing outwards, at plate layer n. */
    static void sideQuadM(Gfx g, float x, int layer, int m, float[]... zy) {
        for (int s = 1; s >= -1; s -= 2) {
            float xx = s * (x * U + lift(layer));
            float[][] v = new float[4][];
            for (int i = 0; i < 4; i++) {
                v[i] = new float[]{xx, zy[i][1] * U, zy[i][0] * U};
            }
            quad(g, m, new float[]{s, 0, 0}, v);
        }
    }

    /** One-pixel trim band round a chamfered arch, on the side face x = +-x: the two legs, the 45-degree corners and the top. */
    static void archTrimM(Gfx g, float x, float zc, float half, float c, float bottom, float top, int m) {
        float k = 0.4142f;                         // tan(22.5): mitres the band at the corners
        for (int e = -1; e <= 1; e += 2) {
            float zo = zc + e * half;              // outer edge of the opening at this end
            float in = -e;                         // direction into the opening along z
            sideQuadM(g, x, 0, m, new float[]{zo - in, bottom}, new float[]{zo, bottom}, new float[]{zo, top - c}, new float[]{zo - in, top - c + k});
            sideQuadM(g, x, 0, m, new float[]{zo, top - c}, new float[]{zo - in, top - c + k}, new float[]{zo + in * (c - k), top + 1},
                    new float[]{zo + in * c, top});
        }
        sideQuadM(g, x, 0, m, new float[]{zc - half + c, top}, new float[]{zc - half + c - k, top + 1}, new float[]{zc + half - c + k, top + 1},
                new float[]{zc + half - c, top});
    }

    /** Flat plate on any flat face through four points (pixels), lifted along the face normal; {@code out} says which side is outside. */
    static void facePlate(Gfx g, int m, int layer, float[] out, float[]... p) {
        float[][] v = new float[4][];
        for (int i = 0; i < 4; i++) {
            v[i] = px(p[i][0], p[i][1], p[i][2]);
        }
        float[] n = newell(v);
        if (n == null) {
            return;
        }
        if (n[0] * out[0] + n[1] * out[1] + n[2] * out[2] < 0) {
            n[0] = -n[0];
            n[1] = -n[1];
            n[2] = -n[2];
        }
        float l = lift(layer);
        for (float[] q : v) {
            q[0] += n[0] * l;
            q[1] += n[1] * l;
            q[2] += n[2] * l;
        }
        g.quadN(m, v, new float[][]{n, n, n, n});
    }

    /** Window pane through four points (pixels) on both sides of the car (x mirrored). */
    static void glassM(Gfx g, float[] a, float[] b, float[] c, float[] d) {
        glass(g, a, b, c, d);
        glass(g, new float[]{-a[0], a[1], a[2]}, new float[]{-b[0], b[1], b[2]}, new float[]{-c[0], c[1], c[2]}, new float[]{-d[0], d[1], d[2]});
    }

    /** Two wiper arms parked along the bottom of the screen. */
    static void wipers(Gfx g, float z, float y, float len) {
        g.bar(-0.05f - len, y, z - 0.015f, -0.05f, y + 0.012f, z, 0.018f, 0.012f, WIPER);
        g.bar(0.05f, y, z - 0.015f, 0.05f + len, y + 0.012f, z, 0.018f, 0.012f, WIPER);
    }

    // ================================================================= cabin kit
    // A real hollow cabin: carpeted floor, tunnel and console, firewall and dash with gauges, door cards, headliner and
    // bucket seats sized to the rider. Rider hips sit at (cushionTop + 0.17); feet at (cushionTop - 0.58).

    static final class Cab {
        float z0, z1;                      // interior runs z0 (rear bulkhead) .. z1 (firewall)
        float yFloor, yBelt;               // carpet height; door-card top
        float w;                           // inner half width (door cards)
        float yHead, hz0, hz1, hw;         // headliner height, z range, half width
        float dashTop;
        float cushionTop;
        float[] seatX, seatRows;
        float steerX, steerY, steerZ, tilt;
        boolean shelf;
        int seatMat = LEATHER, accent = SILVER;
        /** Head restraints on the seats; a painted metal dash with no soft top (cars before the seventies). */
        boolean headrests = true, painted;
    }

    /** The space a seat may use: kept clear of the floor, headliner, bulkhead, the seat in front, doors and console. */
    private static final class SeatBox {
        float x, sign, kOut, kIn, yMin, yMax, zMin, zMax;
    }

    /** One seat part: x offsets are from the seat centre (scaled to fit), y and z absolute; clamped into the seat's space. */
    private static void sp(Gfx g, SeatBox b, float o0, float y0, float z0, float o1, float y1, float z1, int mat) {
        float a = b.x + o0 * (o0 * b.sign > 0 ? b.kOut : b.kIn), d = b.x + o1 * (o1 * b.sign > 0 ? b.kOut : b.kIn);
        y0 = Math.max(y0, b.yMin);
        y1 = Math.min(y1, b.yMax);
        z0 = Math.max(z0, b.zMin);
        z1 = Math.min(z1, b.zMax);
        if (y1 - y0 < 0.004f || z1 - z0 < 0.004f || Math.abs(d - a) < 0.004f) {
            return;
        }
        g.box(Math.min(a, d), y0, z0, Math.max(a, d), y1, z1, mat);
    }

    private static void seat(Gfx g, Cab c, float x, float z, float zFront, boolean rear) {
        int partBefore = harnessPart;
        harnessPart = 2 + (harnessSeat++);
        // A seated player's thighs rest just above cushionTop, so the cushion surface is lifted a little to meet them.
        float top = c.cushionTop + 0.03f;
        int m = c.seatMat;
        SeatBox b = new SeatBox();
        b.x = x;
        b.sign = x >= 0 ? 1f : -1f;
        float ax = Math.abs(x);
        float outer = rear ? Math.min(c.w - 0.105f, 0.615f) : c.w - 0.105f;     // the armrest; rear seats sit between the wheel arches
        b.kOut = Math.min(1f, Math.max(0.3f, (outer - ax) / 0.255f));
        b.kIn = Math.min(1f, Math.max(0.3f, (ax - 0.135f) / 0.255f));          // clear of the console
        b.yMin = c.yFloor + 0.001f;
        b.yMax = c.yHead > 0 ? c.yHead - 0.02f : 99f;
        b.zMin = c.z0 + 0.045f;                                                  // the rear bulkhead
        b.zMax = zFront;                                                         // the seat in front, or the dash
        sp(g, b, -0.21f, top - 0.10f, z - 0.16f, 0.21f, top - 0.01f, z + 0.40f, m);             // cushion
        sp(g, b, -0.15f, top - 0.01f, z - 0.12f, 0.15f, top, z + 0.36f, DOORCARD);               // centre insert
        sp(g, b, -0.255f, top - 0.08f, z - 0.16f, -0.21f, top + 0.05f, z + 0.38f, m);           // bolsters
        sp(g, b, 0.21f, top - 0.08f, z - 0.16f, 0.255f, top + 0.05f, z + 0.38f, m);
        sp(g, b, -0.21f, top, z - 0.25f, 0.21f, top + 0.60f, z - 0.15f, m);                      // back
        sp(g, b, -0.15f, top + 0.06f, z - 0.15f, 0.15f, top + 0.52f, z - 0.14f, DOORCARD);       // back insert
        sp(g, b, -0.255f, top, z - 0.25f, -0.21f, top + 0.55f, z - 0.12f, m);                    // back bolsters
        sp(g, b, 0.21f, top, z - 0.25f, 0.255f, top + 0.55f, z - 0.12f, m);
        if (c.headrests) {
            sp(g, b, -0.11f, top + 0.66f, z - 0.24f, 0.11f, top + 0.84f, z - 0.16f, m);          // headrest
            sp(g, b, -0.02f, top + 0.60f, z - 0.22f, 0.02f, top + 0.66f, z - 0.19f, SILVER);     // headrest post
        }
        if (top - 0.10f > c.yFloor + 0.01f) {
            sp(g, b, -0.14f, top - 0.16f, z - 0.08f, 0.14f, top - 0.10f, z + 0.34f, TRIM);       // slide rail
        }
        harnessPart = partBefore;
    }

    /** Test harness only: draw the shell without the cabin (always false in game). */
    static boolean harnessNoCabin;
    /** Test harness only: 0 outside the cabin, 1 cabin, 2 a seat. */
    static int harnessPart, harnessSeat;

    static void cabin(Gfx g, Cab c) {
        if (harnessNoCabin) {
            return;
        }
        harnessPart = 1;
        if (g.era() == 3) {
            c.accent = WOOD;                            // 70s: woodgrain trim across the dash and doors
        }
        float w = c.w;
        // door cards, armrests, door-top trim, speaker grilles
        g.boxM(w - 0.06f, c.yFloor + 0.04f, c.z0 + 0.06f, w - 0.003f, c.yBelt - 0.05f, c.z1 - 0.10f, DOORCARD);
        g.boxM(w - 0.10f, c.yBelt - 0.30f, c.z0 + 0.20f, w - 0.06f, c.yBelt - 0.24f, c.z1 - 0.55f, DASHPAD);
        g.boxM(w - 0.09f, c.yBelt - 0.11f, c.z0 + 0.10f, w - 0.06f, c.yBelt - 0.05f, c.z1 - 0.18f, c.accent);
        g.boxM(w - 0.065f, c.yFloor + 0.10f, c.z1 - 0.48f, w - 0.06f, c.yFloor + 0.24f, c.z1 - 0.30f, MESH);

        // floor, tunnel, console, shifter
        g.box(-w + 0.003f, c.yFloor - 0.08f, c.z0 + 0.006f, w - 0.003f, c.yFloor - 0.02f, c.z1 - 0.006f, UNDER);
        g.box(-w + 0.003f, c.yFloor - 0.02f, c.z0 + 0.006f, w - 0.003f, c.yFloor, c.z1 - 0.006f, CARPET);
        // rubber floor mats in each footwell, clear of the tunnel and the door sills
        for (int r = 0; r < c.seatRows.length; r++) {
            float row = c.seatRows[r];
            float mz1 = c.z1 - 0.08f;
            for (float other : c.seatRows) {
                if (other > row + 0.01f) {
                    mz1 = Math.min(mz1, other - 0.28f);
                }
            }
            float mz0 = row + 0.42f;
            if (mz1 - mz0 < 0.08f) {
                continue;
            }
            for (float sx : c.seatX) {
                float a = Math.abs(sx), xi = Math.max(a - 0.19f, 0.145f), xo = Math.min(a + 0.19f, w - 0.07f);
                if (xo - xi > 0.08f) {
                    float s = Math.signum(sx);
                    g.box(Math.min(s * xi, s * xo), c.yFloor, mz0, Math.max(s * xi, s * xo), c.yFloor + 0.008f, mz1, FLOOR_MAT);
                }
            }
        }
        float cz0 = c.seatRows[0] - 0.05f, cz1 = c.z1 - 0.40f;
        g.box(-0.13f, c.yFloor, c.z0 + 0.04f, 0.13f, c.yFloor + 0.09f, c.z1 - 0.20f, CARPET);
        g.box(-0.11f, c.yFloor + 0.09f, cz0, 0.11f, c.yFloor + 0.17f, cz1, DOORCARD);
        g.box(-0.09f, c.yFloor + 0.17f, cz0 + 0.10f, 0.09f, c.yFloor + 0.185f, cz0 + 0.34f, c.accent);
        float sz = cz1 - 0.14f;
        g.box(-0.05f, c.yFloor + 0.17f, sz - 0.06f, 0.05f, c.yFloor + 0.19f, sz + 0.06f, GLOSS_BLACK);
        g.box(-0.018f, c.yFloor + 0.19f, sz - 0.018f, 0.018f, c.yFloor + 0.34f, sz + 0.018f, STEER);
        g.box(-0.034f, c.yFloor + 0.34f, sz - 0.034f, 0.034f, c.yFloor + 0.41f, sz + 0.034f, STEER);

        // firewall and dash: one sculpted soft-touch dash with flush details (no stacked boxes)
        g.box(-w, c.yFloor - 0.01f, c.z1 - 0.05f, w, c.dashTop - 0.22f, c.z1 - 0.006f, DASH);              // firewall / footwell
        float dz0 = c.z1 - 0.46f, dz1 = c.z1 - 0.04f, dt = c.dashTop, db = c.dashTop - 0.22f;
        // dash body: driver-facing face, top sloping up and away to the windscreen
        g.hull(new float[][]{{-w, db, dz0}, {-w, db, dz1}, {-w, dt, dz1}, {-w, dt - 0.04f, dz0},
                {w, db, dz0}, {w, db, dz1}, {w, dt, dz1}, {w, dt - 0.04f, dz0}}, c.painted ? PAINT : DASHPAD);
        g.box(-w, db - 0.10f, c.z1 - 0.36f, w, db, c.z1 - 0.045f, DOORCARD);                         // knee panel
        if (g.era() == 2) {
            g.box(-w, dt - 0.135f, dz0 - 0.004f, w, dt - 0.12f, dz0, c.accent);                   // one trim strip
        } else {                                                                                  // ...split around the radio
            g.box(-w, dt - 0.135f, dz0 - 0.004f, -0.17f, dt - 0.12f, dz0, c.accent);
            g.box(0.17f, dt - 0.135f, dz0 - 0.004f, w, dt - 0.12f, dz0, c.accent);
        }
        // instrument cluster under a single low hood, its face flush with the dash
        g.box(c.steerX - 0.19f, dt - 0.045f, dz0, c.steerX + 0.19f, dt + 0.035f, dz0 + 0.16f, DASHPAD);
        g.box(c.steerX - 0.17f, dt - 0.11f, dz0 - 0.004f, c.steerX + 0.17f, dt + 0.02f, dz0, CLUSTER);
        g.markCluster(c.steerX - 0.17f, dt - 0.11f, c.steerX + 0.17f, dt + 0.02f, dz0 - 0.004f);
        // flush vents at the corners
        for (int s = -1; s <= 1; s += 2) {
            float v0 = Math.max(w - 0.16f, Math.abs(c.steerX) + 0.175f), v1 = w - 0.015f;
            g.box(Math.min(s * v0, s * v1), dt - 0.11f, dz0 - 0.0055f, Math.max(s * v0, s * v1), dt - 0.06f, dz0, GRILLE);
        }
        if (g.era() == 2) {
            // modern: a slim floating touchscreen above the dash centre (live map, speed, directions, music)
            g.box(-0.20f, dt - 0.07f, dz0 + 0.02f, 0.20f, dt + 0.14f, dz0 + 0.04f, GLOSS_BLACK);
            g.box(-0.02f, dt - 0.09f, dz0 + 0.04f, 0.02f, dt - 0.03f, dz0 + 0.10f, GLOSS_BLACK);    // stand
            g.box(-0.185f, dt - 0.055f, dz0 + 0.016f, 0.185f, dt + 0.125f, dz0 + 0.02f, SCREEN_DARK);
            g.markScreen(-0.185f, dt - 0.055f, 0.185f, dt + 0.125f, dz0 + 0.016f);
        } else {
            // older cars: a radio / CD head unit flush in the centre stack
            g.box(-0.16f, dt - 0.205f, dz0 - 0.004f, 0.16f, dt - 0.115f, dz0, HEAD_UNIT);
            g.markScreen(-0.09f, dt - 0.19f, 0.09f, dt - 0.155f, dz0 - 0.006f);
        }

        // rear bulkhead (+ parcel shelf), headliner with a dome light
        g.box(-w + 0.012f, c.yFloor, c.z0 + 0.006f, w - 0.012f, c.yBelt - 0.004f, c.z0 + 0.04f, DOORCARD);
        if (c.shelf) {
            g.box(-w, c.yBelt - 0.025f, c.z0 + 0.006f, w, c.yBelt, c.z0 + 0.32f, DOORCARD);
        }
        if (c.yHead > 0) {
            g.box(-c.hw, c.yHead - 0.012f, c.hz0, c.hw, c.yHead, c.hz1, HEADLINER);
            g.box(-0.08f, c.yHead - 0.02f, c.hz1 - 0.30f, 0.08f, c.yHead - 0.012f, c.hz1 - 0.18f, LENS);
        }

        // steering column and wheel
        g.box(c.steerX - 0.028f, c.steerY - 0.15f, c.steerZ + 0.02f, c.steerX + 0.028f, c.steerY - 0.03f, c.steerZ + 0.26f, STEER);

        for (float row : c.seatRows) {
            // a rear cushion stops short of the back of the seat in front; the front row stops at the knee panel
            float zFront = c.z1 - 0.37f;
            for (float other : c.seatRows) {
                if (other > row + 0.01f) {
                    zFront = Math.min(zFront, other - 0.256f);
                }
            }
            boolean rear = row < c.seatRows[0] - 0.01f;
            for (float sx : c.seatX) {
                seat(g, c, sx, row, zFront, rear);
            }
        }
        harnessPart = 0;
    }

    // ====================================================================== sedan
    // 4.4 long, 1.9 wide, 1.7 high. A long bonnet that falls gently to a tapered nose, a tapered tail, a glasshouse
    // whose sides lean in under a bevelled roof, black B pillars and a chrome belt. Pixels: half width 15, belt y 15.

    static float sedanHood(float z) {
        return 15f - 0.5f * (z - 14f) / 16f;      // bonnet top, z 14..30
    }

    /** Sedan and hatchback front end: bonnet wedge, tapered nose, front arches, grille, lamps, bumper. */
    /** A round lamp: a bright bezel standing out of the panel, the reflector set back inside it, and the bulb. */
    private static void headlamp(Gfx g, float x, float y, float r, float z) {
        StudioModels.pod(g, x, y, r, z - 0.3f, r - 0.1f, z + 0.75f, SILVER);
        StudioModels.octZ(g, x, y, r - 0.3f, z + 0.75f, 1, LAMP, 0);
        StudioModels.octZ(g, x, y, r * 0.3f, z + 0.75f, 1, LENS, 1);
    }

    /** A round lamp in a bright ring, on both sides. */
    private static void lampsM(Gfx g, float x, float y, float r, float z) {
        for (int s = 1; s >= -1; s -= 2) {
            headlamp(g, s * x, y, r, z);
        }
    }

    /** The face of the sedan family, drawn anew for each model year. */
    private static void sedanFace(Gfx g, int style) {
        final float z = 33.5f;
        int era = g.era();
        if (era == 3) {                                                 // 70s: four round lamps either end of a wide egg-crate
            float gw = style == 1 ? 5.2f : 6.4f;
            Dress.frame(g, z, 1, -gw, 6.7f, gw, 11.9f, 0.4f, 0.6f, CHROME);
            zp(g, z, 1, -gw + 0.4f, 7.1f, gw - 0.4f, 11.5f, style == 0 ? EGG : style == 1 ? GRILLE_V : GRILLE_H, 1);
            lampsM(g, 8.4f, 9.4f, 1.6f, z);
            lampsM(g, 11.7f, 9.4f, 1.6f, z);
            zpM(g, z, 1, 10.5f, 6.5f, 13.2f, 7.4f, AMBER, 0);
            zp(g, z, 1, -0.75f, 8.5f, 0.75f, 10.1f, BADGE, 2);
        } else if (era == 0) {                                          // 80s: square sealed beams in one straight line
            zp(g, z, 1, -13.4f, 7.4f, 13.4f, 11.4f, GLOSS_BLACK, 0);
            float gw = style == 2 ? 6.6f : 5.6f;
            Dress.frame(g, z, 1, -gw, 7.6f, gw, 11.2f, 0.35f, 0.7f, CHROME);
            Dress.frameM(g, z, 1, 6.8f, 7.6f, 12.4f, 11.2f, 0.3f, 0.5f, SILVER);
            zp(g, z, 1, -gw + 0.35f, 7.95f, gw - 0.35f, 10.85f, style == 1 ? GRILLE_V : style == 2 ? EGG : GRILLE_H, 2);
            zpM(g, z, 1, 7.1f, 8, 9.5f, 10.8f, LAMP, 1);
            zpM(g, z, 1, 9.8f, 8, 12.2f, 10.8f, LAMP, 1);
            zpM(g, z, 1, 12.4f, 8, 13.3f, 10.8f, AMBER, 1);
            zp(g, z, 1, -0.7f, 8.7f, 0.7f, 10.1f, BADGE, 3);
        } else if (era == 1) {                                          // 2000s: big clear lenses, a small grille, an intake below
            Dress.frameM(g, z, 1, 6.6f, 7.8f, 13.3f, 11.8f, 0.3f, 0.45f, PAINT);
            zpM(g, z, 1, 6.9f, 8.1f, 13f, 11.5f, LENS, 1);
            for (int s = 1; s >= -1; s -= 2) {
                StudioModels.octZ(g, s * 8.6f, 9.7f, 1.25f, z, 1, LAMP, 2);
                StudioModels.octZ(g, s * 11.3f, 9.8f, 1.35f, z, 1, LAMP, 2);
            }
            zpM(g, z, 1, 12.4f, 8.1f, 13f, 9.4f, AMBER, 3);
            float gw = style == 1 ? 4.6f : 5.4f;
            Dress.frame(g, z, 1, -gw, 8.6f, gw, 11.4f, 0.3f, 0.6f, CHROME);
            zp(g, z, 1, -gw + 0.3f, 8.9f, gw - 0.3f, 11.1f, style == 2 ? HONEYCOMB : GRILLE_H, 1);
            zp(g, z, 1, -0.75f, 9.3f, 0.75f, 10.8f, BADGE, 2);
        } else {                                                        // now: slim LEDs over one big mouth
            float top = style == 1 ? 10.6f : 11.4f, wide = style == 2 ? 8.6f : 7f, narrow = style == 1 ? 7f : 4.6f;
            float[] fwd = {0, 0, 1};
            float zz = z;
            facePlate(g, GLOSS_BLACK, 0, fwd, new float[]{-narrow - 0.4f, 4.3f, zz}, new float[]{narrow + 0.4f, 4.3f, zz}, new float[]{wide + 0.4f, top + 0.3f, zz}, new float[]{-wide - 0.4f, top + 0.3f, zz});
            facePlate(g, HONEYCOMB, 1, fwd, new float[]{-narrow, 4.6f, zz}, new float[]{narrow, 4.6f, zz}, new float[]{wide, top, zz}, new float[]{-wide, top, zz});
            Dress.frameM(g, z, 1, 8f, 9.7f, 13.5f, 11.9f, 0.25f, 0.55f, GLOSS_BLACK);
            zpM(g, z, 1, 8.2f, 9.9f, 13.4f, 11.7f, GLOSS_BLACK, 2);
            zpM(g, z, 1, 8.5f, 11.2f, 13.2f, 11.5f, DRL, 3);
            zpM(g, z, 1, 8.7f, 10.1f, 10.6f, 11f, LED_LAMP, 3);
            zpM(g, z, 1, 11f, 10.1f, 12.9f, 11f, LED_LAMP, 3);
            zpM(g, z, 1, 10.4f, 5.2f, 13f, 8.2f, GLOSS_BLACK, 0);
            zpM(g, z, 1, 12.4f, 5.5f, 12.7f, 7.9f, DRL, 1);
            zp(g, z, 1, -0.9f, 8.8f, 0.9f, 10.4f, BADGE, 2);
        }
    }

    /** The face of the truck family, drawn anew for each model year. */
    private static void truckFace(Gfx g, int style) {
        final float z = 36.5f;
        int era = g.era();
        int pattern = style == 1 || style == 3 ? GRILLE_V : style == 2 ? GRILLE_H : EGG;
        if (era == 3 || style == 3) {                                   // 70s (and the off-roader, always): round lamps
            zp(g, z, 1, -15.2f, 11.6f, 15.2f, 17.2f, style == 3 ? GLOSS_BLACK : CHROME, 0);
            zp(g, z, 1, -9.8f, 12, 9.8f, 16.8f, pattern, 1);
            lampsM2(g, 12.7f, 14.4f, 2.3f, z);
            Dress.frame(g, z, 1, -15.2f, 11.6f, 15.2f, 17.2f, 0.35f, 0.5f, style == 3 ? GLOSS_BLACK : CHROME);
            zpM(g, z, 1, 11.2f, 9.8f, 14.4f, 11f, AMBER, 0);
            zp(g, z, 1, -1.5f, 13.7f, 1.5f, 15.1f, BADGE, 2);
        } else if (era == 0) {                                          // 80s: square lamps stacked in pairs
            Dress.frame(g, z, 1, -10.2f, 10.5f, 10.2f, 17.1f, 0.4f, 0.8f, CHROME);
            Dress.frameM(g, z, 1, 10.8f, 10.5f, 15.2f, 17.1f, 0.35f, 0.6f, CHROME);
            zp(g, z, 1, -9.8f, 10.9f, 9.8f, 16.7f, style == 0 ? GRILLE_H : EGG, 1);
            zp(g, z, 1, -9.8f, 13.5f, 9.8f, 14.1f, CHROME, 2);
            zpM(g, z, 1, 10.8f, 10.5f, 15.2f, 17.1f, CHROME, 0);
            zpM(g, z, 1, 11.2f, 14.4f, 14.8f, 16.8f, LAMP, 1);
            zpM(g, z, 1, 11.2f, 11.7f, 14.8f, 14.1f, LAMP, 1);
            zpM(g, z, 1, 11.2f, 10.7f, 14.8f, 11.5f, AMBER, 1);
            zp(g, z, 1, -1.5f, 13.1f, 1.5f, 14.5f, BADGE, 3);
        } else if (era == 1) {                                          // 2000s: tall clear lenses beside a crossbar grille
            Dress.frame(g, z, 1, -9.4f, 10.2f, 9.4f, 17.1f, 0.55f, 0.9f, CHROME);
            Dress.frameM(g, z, 1, 10, 10.6f, 15.3f, 17.1f, 0.3f, 0.5f, PAINT);
            zp(g, z, 1, -8.8f, 10.8f, 8.8f, 16.5f, style == 0 ? HONEYCOMB : pattern, 1);
            b(g, -8.8f, 13.2f, z, 8.8f, 14.2f, z + 0.6f, CHROME);
            b(g, -0.5f, 10.8f, z, 0.5f, 16.5f, z + 0.55f, CHROME);
            zp(g, z + 0.6f, 1, -1.5f, 13, 1.5f, 14.4f, BADGE, 1);
            zpM(g, z, 1, 10, 10.6f, 15.3f, 17.1f, GLOSS_BLACK, 0);
            zpM(g, z, 1, 10.3f, 10.9f, 15, 16.8f, LENS, 1);
            for (int s = 1; s >= -1; s -= 2) {
                StudioModels.octZ(g, s * 12.4f, 14.9f, 1.6f, z, 1, LAMP, 2);
            }
            zpM(g, z, 1, 10.5f, 11.1f, 14.8f, 12.6f, AMBER, 2);
        } else {                                                        // now: a wall of grille between C-shaped LEDs
            Dress.frame(g, z, 1, -10.4f, 9.6f, 10.4f, 17.2f, 0.4f, 0.7f, GLOSS_BLACK);
            Dress.frameM(g, z, 1, 10.8f, 10.4f, 15.4f, 17.2f, 0.3f, 0.6f, GLOSS_BLACK);
            zp(g, z, 1, -10, 10, 10, 16.8f, style == 1 ? GRILLE_V : HONEYCOMB, 1);
            if (style != 2) {
                zp(g, z, 1, -10, 13, 10, 14.6f, style == 0 ? GLOSS_BLACK : PAINT, 2);
            }
            zp(g, z, 1, -1.7f, 13, 1.7f, 14.6f, BADGE, 3);
            zpM(g, z, 1, 10.8f, 10.4f, 15.4f, 17.2f, GLOSS_BLACK, 0);
            zpM(g, z, 1, 11.1f, 16.4f, 15.1f, 16.9f, DRL, 1);
            zpM(g, z, 1, 14.6f, 11.2f, 15.1f, 16.4f, DRL, 1);
            zpM(g, z, 1, 11.1f, 10.7f, 15.1f, 11.2f, DRL, 1);
            zpM(g, z, 1, 11.3f, 14.2f, 14.2f, 15.8f, LED_LAMP, 1);
            zpM(g, z, 1, 11.3f, 12, 14.2f, 13.6f, LED_LAMP, 1);
        }
    }

    private static void lampsM2(Gfx g, float x, float y, float r, float z) {
        for (int s = 1; s >= -1; s -= 2) {
            headlamp(g, s * x, y, r, z);
        }
    }

    static void sedanNose(Gfx g) {
        sedanNose(g, 0);
    }

    /** style: whose grille it wears (0 Halden, 1 Nordvik, 2 the coupe's). */
    static void sedanNose(Gfx g, int style) {
        // ---- nose: bonnet wedge, box under it, tapered nose block
        taper(g, 14, new float[][]{{-15, 12}, {15, 12}, {15, 15}, {-15, 15}}, 30, new float[][]{{-15, 12}, {15, 12}, {15, 14.5f}, {-15, 14.5f}}, PAINT);
        b(g, -15, 3, 28, 15, 12, 30, PAINT);
        taper(g, 30, new float[][]{{-15, 3}, {15, 3}, {15, 14.5f}, {-15, 14.5f}}, 33.5f, new float[][]{{-13.5f, 3}, {13.5f, 3}, {13.5f, 12.5f}, {-13.5f, 12.5f}}, PAINT);
        b(g, -9.9f, 3.1f, 14, 9.9f, 11.9f, 28, UNDER);
        archCorners(g, 21, 7, 12, 2.5f, 10, 15, PAINT);
        bm(g, 10, 3, 13.5f, 12, 11.93f, 14, PAINT);
        // ---- front
        sedanFace(g, style);
        float[] up = {0, 1, 0};
        facePlate(g, GLOSS_BLACK, 0, up, new float[]{-15, sedanHood(14), 14}, new float[]{15, sedanHood(14), 14},
                new float[]{15, sedanHood(15), 15}, new float[]{-15, sedanHood(15), 15});                     // cowl
    }

    private static void sedan(Gfx g) {
        sedanNose(g);
        // ---- tail: boot box, box under it, tapered tail block
        b(g, -15, 12, -30, 15, 16, -14, PAINT);
        b(g, -15, 3, -30, 15, 12, -28, PAINT);
        taper(g, -30, new float[][]{{-15, 3}, {15, 3}, {15, 16}, {-15, 16}}, -33.5f, new float[][]{{-14, 3.5f}, {14, 3.5f}, {14, 14.5f}, {-14, 14.5f}}, PAINT);
        b(g, -9.9f, 3.1f, -28, 9.9f, 11.9f, -14, UNDER);
        archCorners(g, -21, 7, 12, 2.5f, 10, 15, PAINT);
        bm(g, 10, 3, -14, 12, 12, -13.5f, PAINT);
        // ---- cabin door walls (floor, dash and seats come from the interior kit)
        bm(g, 12, 3, -14, 15, 15, 14, PAINT);

        // ---- glasshouse: bevelled roof, leaning pillars
        prismZ(g, -13, 5, new float[][]{{-11.5f, 25}, {11.5f, 25}, {10.5f, 27}, {-10.5f, 27}}, PAINT);
        postM(g, new float[]{12.5f, 15, 14}, new float[]{11, 25, 5}, 2, 1.5f, PAINT);             // A
        postM(g, new float[]{12.5f, 15, -2}, new float[]{11, 25, -2}, 2, 2, GLOSS_BLACK);        // B
        postM(g, new float[]{12.5f, 16, -21}, new float[]{11, 25, -13}, 2, 2, PAINT);            // C


        // ---- rear
        Dress.rearPlate(g, -33.5f, 0, 7, 3);
        switch (g.era()) {
            case 3 -> {                                                  // three upright lamps a side
                for (int i = 0; i < 3; i++) {
                    zpM(g, -33.5f, -1, 7.4f + i * 2.1f, 9.4f, 9.2f + i * 2.1f, 13.4f, CHROME, 0);
                    zpM(g, -33.5f, -1, 7.65f + i * 2.1f, 9.65f, 8.95f + i * 2.1f, 13.15f, TAIL, 1);
                }
                zpM(g, -33.5f, -1, 7.9f, 9.65f, 8.7f, 10.4f, REVERSE, 2);
            }
            case 0 -> {                                                  // wide square units
                zpM(g, -33.5f, -1, 5.6f, 10, 13.6f, 13.2f, GLOSS_BLACK, 0);
                zpM(g, -33.5f, -1, 9, 10.3f, 11.9f, 12.9f, TAIL, 1);
                zpM(g, -33.5f, -1, 12.1f, 10.3f, 13.3f, 12.9f, AMBER, 1);
                zpM(g, -33.5f, -1, 5.9f, 10.3f, 8.8f, 12.9f, REVERSE, 1);
            }
            case 1 -> {                                                  // rounds behind a clear cover
                zpM(g, -33.5f, -1, 8, 9.6f, 13.7f, 13.4f, TAIL_DARK, 0);
                for (int s = 1; s >= -1; s -= 2) {
                    StudioModels.octZ(g, s * 9.7f, 11.6f, 1.4f, -33.5f, -1, TAIL, 1);
                    StudioModels.octZ(g, s * 12.2f, 11.6f, 1.2f, -33.5f, -1, TAIL, 1);
                }
                zpM(g, -33.5f, -1, 10.6f, 9.8f, 11.6f, 10.4f, REVERSE, 1);
            }
            default -> {                                                 // one light bar right across
                zp(g, -33.5f, -1, -13.7f, 11.2f, 13.7f, 13.2f, GLOSS_BLACK, 0);
                zp(g, -33.5f, -1, -13.4f, 12.5f, 13.4f, 12.9f, TAIL, 1);
                zpM(g, -33.5f, -1, 9, 11.5f, 13.4f, 12.5f, TAIL, 1);
                zpM(g, -33.5f, -1, 7.2f, 11.5f, 8.7f, 12.2f, REVERSE, 1);
            }
        }
        zp(g, -33.5f, -1, -1, 13, 1, 14, BADGE, 2);
        yp(g, 16, -12, -21, 12, -14, DOORCARD, 0);

        // ---- sides
        xpM(g, 15, -3.25f, 4.5f, -2.75f, 14.5f, PAINT_DARK, 0);
        xpM(g, 15, -14, 14.5f, 14, 15, CHROME, 0);

        // ---- interior
        Cab c = new Cab();
        c.z0 = -14 * U; c.z1 = 14 * U;
        c.yFloor = 5 * U; c.yBelt = 15 * U; c.w = 12 * U;
        c.yHead = 25 * U; c.hz0 = -0.78f; c.hz1 = 0.28f; c.hw = 0.66f;
        c.dashTop = 0.97f; c.cushionTop = 0.32f;
        c.seatX = new float[]{0.41f, -0.41f}; c.seatRows = new float[]{-0.05f, -0.60f};
        c.steerX = 0.41f; c.steerY = 0.97f; c.steerZ = 0.31f; c.tilt = 28f; c.shelf = false;
        cabin(g, c);

        // ---- glass (drawn last by Gfx)
        glass(g, new float[]{-12.3f, 15.2f, 13.8f}, new float[]{12.3f, 15.2f, 13.8f}, new float[]{10.6f, 25, 5}, new float[]{-10.6f, 25, 5});
        glass(g, new float[]{-10.6f, 25, -13}, new float[]{10.6f, 25, -13}, new float[]{12, 16, -21}, new float[]{-12, 16, -21});
        glassM(g, new float[]{12.5f, 15, 14}, new float[]{11, 25, 5}, new float[]{11, 25, -2}, new float[]{12.5f, 15, -2});
        glassM(g, new float[]{12.5f, 15, -4}, new float[]{11, 25, -4}, new float[]{11, 25, -13}, new float[]{12.65f, 15, -21.9f});
    }

    // ===================================================================== sports
    // 4.3 long, 1.9 wide, 1.5 high. A compact sport coupe in the spirit of a mid-2000s Chevy Cavalier coupe: sloping
    // bonnet, big swept headlamps either side of a thin grille slot over a wide lower intake, a long two-door
    // glasshouse, a short high trunk with a pedestal spoiler and wide horizontal tail lamps. Pixels: belt y 14, roof 23..24.

    private static float sportsHood(float z) {
        return 14f - 1.5f * (z - 13f) / 16f;       // bonnet top, z 13..29
    }

    private static float sportsNose(float z) {
        return 12.5f - 4.5f * (z - 29f) / 4f;      // sloped nose top, z 29..33
    }

    private static float sportsDeck(float z) {
        return 14f + 1.5f * (-12.5f - z) / 21.5f;  // rear quarters and trunk lid, z -12.5..-34
    }

    /** An octagon lying on the sports car's sloping nose, centred at (x, z). */
    private static void noseOct(Gfx g, int m, int layer, float x, float z, float r) {
        float k = r * 0.4142f, q = 1.5f;                                       // (the slope is half as long again as it looks from above)
        float[] fwd = {0, 1, 1};
        float[][] rows = {{z - r / q, k}, {z - k / q, r}, {z + k / q, r}, {z + r / q, k}};
        for (int i = 0; i < 3; i++) {
            float za = rows[i][0], zb = rows[i + 1][0], wa = rows[i][1], wb = rows[i + 1][1];
            facePlate(g, m, layer, fwd, new float[]{x - wa, sportsNose(za), za}, new float[]{x + wa, sportsNose(za), za},
                    new float[]{x + wb, sportsNose(zb), zb}, new float[]{x - wb, sportsNose(zb), zb});
        }
    }

    private static void noseQuad(Gfx g, int m, int layer, float xa0, float xb0, float z0, float xa1, float xb1, float z1) {
        facePlate(g, m, layer, new float[]{0, 1, 1}, new float[]{xa0, sportsNose(z0), z0}, new float[]{xb0, sportsNose(z0), z0},
                new float[]{xb1, sportsNose(z1), z1}, new float[]{xa1, sportsNose(z1), z1});
    }

    /** The sports car's face, one for each model year: rounds, pop-ups, big swept lenses, then slim LEDs. */
    private static void sportsFace(Gfx g) {
        final float[] fwd = {0, 1, 1};
        switch (g.era()) {
            case 3 -> {
                for (int s = -1; s <= 1; s += 2) {
                    noseOct(g, CHROME, 0, s * 11.3f, 31, 2.35f);
                    noseOct(g, LAMP, 1, s * 11.3f, 31, 1.95f);
                    noseOct(g, LENS, 2, s * 11.3f, 31, 0.6f);
                    noseOct(g, CHROME, 0, s * 7.2f, 31.2f, 1.5f);
                    noseOct(g, LAMP, 1, s * 7.2f, 31.2f, 1.15f);
                }
                noseQuad(g, BADGE, 0, -1, 1, 30.2f, -1, 1, 31.2f);
                Dress.frame(g, 33, 1, -8.4f, 5.4f, 8.4f, 7.8f, 0.3f, 0.5f, CHROME);
                zp(g, 33, 1, -8.1f, 5.7f, 8.1f, 7.5f, EGG, 0);
                zpM(g, 33, 1, 9.8f, 5.9f, 12.6f, 7.2f, AMBER, 0);
            }
            case 0 -> {
                boolean up = g.lampsOn();
                for (int s = -1; s <= 1; s += 2) {
                    float x0 = Math.min(s * 8, s * 13), x1 = Math.max(s * 8, s * 13);
                    if (up) {                                                  // popped up: a pod with the lamp in its face
                        taper(g, 25, new float[][]{{x0, sportsHood(25) - 0.3f}, {x1, sportsHood(25) - 0.3f}, {x1, sportsHood(25) + 0.1f}, {x0, sportsHood(25) + 0.1f}},
                                28.4f, new float[][]{{x0, sportsHood(28.4f) - 0.3f}, {x1, sportsHood(28.4f) - 0.3f}, {x1, sportsHood(28.4f) + 3}, {x0, sportsHood(28.4f) + 3}}, PAINT);
                        zp(g, 28.4f, 1, x0 + 0.3f, sportsHood(28.4f) + 0.2f, x1 - 0.3f, sportsHood(28.4f) + 2.7f, GLOSS_BLACK, 0);
                        zp(g, 28.4f, 1, x0 + 0.7f, sportsHood(28.4f) + 0.5f, x1 - 0.7f, sportsHood(28.4f) + 2.4f, LAMP, 1);
                    } else {                                                   // shut flush: just the outline of the lid
                        facePlate(g, PAINT_DARK, 1, new float[]{0, 1, 0}, new float[]{x0, sportsHood(25), 25}, new float[]{x1, sportsHood(25), 25},
                                new float[]{x1, sportsHood(28.4f), 28.4f}, new float[]{x0, sportsHood(28.4f), 28.4f});
                        facePlate(g, PAINT, 2, new float[]{0, 1, 0}, new float[]{x0 + 0.25f, sportsHood(25.25f), 25.25f}, new float[]{x1 - 0.25f, sportsHood(25.25f), 25.25f},
                                new float[]{x1 - 0.25f, sportsHood(28.15f), 28.15f}, new float[]{x0 + 0.25f, sportsHood(28.15f), 28.15f});
                    }
                    noseQuad(g, AMBER, 1, s * 10.4f, s * 13.4f, 31, s * 10.4f, s * 13.2f, 32.2f);
                    noseQuad(g, LENS, 1, s * 7, s * 10.1f, 31, s * 7, s * 10.1f, 32.2f);
                }
                noseQuad(g, GLOSS_BLACK, 0, -13.8f, 13.8f, 30.7f, -13.6f, 13.6f, 32.5f);
                noseQuad(g, SILVER, 1, -5.5f, 5.5f, 31.4f, -5.5f, 5.5f, 31.7f);
                noseQuad(g, BADGE, 2, -0.9f, 0.9f, 31, -0.9f, 0.9f, 32);
                zp(g, 33, 1, -9, 5.8f, 9, 7.4f, GRILLE_H, 0);
            }
            case 1 -> {
                for (int s = -1; s <= 1; s += 2) {
                    // large swept headlamp: dark housing, lamp, clear inner lens, amber corner
                    facePlate(g, GLOSS_BLACK, 0, fwd, new float[]{s * 7, sportsNose(29.2f), 29.2f}, new float[]{s * 14, sportsNose(29.2f), 29.2f},
                            new float[]{s * 13.6f, sportsNose(32.2f), 32.2f}, new float[]{s * 8.5f, sportsNose(32.2f), 32.2f});
                    facePlate(g, HEADLIGHT, 1, fwd, new float[]{s * 9.5f, sportsNose(29.5f), 29.5f}, new float[]{s * 13.5f, sportsNose(29.5f), 29.5f},
                            new float[]{s * 13.2f, sportsNose(31.9f), 31.9f}, new float[]{s * 10, sportsNose(31.9f), 31.9f});
                    facePlate(g, LENS, 2, fwd, new float[]{s * 10.5f, sportsNose(30.1f), 30.1f}, new float[]{s * 12, sportsNose(30.1f), 30.1f},
                            new float[]{s * 12, sportsNose(31.3f), 31.3f}, new float[]{s * 10.5f, sportsNose(31.3f), 31.3f});
                    facePlate(g, AMBER, 1, fwd, new float[]{s * 7.5f, sportsNose(29.5f), 29.5f}, new float[]{s * 9.2f, sportsNose(29.5f), 29.5f},
                            new float[]{s * 9.4f, sportsNose(31.9f), 31.9f}, new float[]{s * 8.6f, sportsNose(31.9f), 31.9f});
                }
                // narrow upper grille slot between the lamps with a body-colour bar and a badge
                facePlate(g, GLOSS_BLACK, 0, fwd, new float[]{-6.5f, sportsNose(30.6f), 30.6f}, new float[]{6.5f, sportsNose(30.6f), 30.6f},
                        new float[]{6.5f, sportsNose(32.2f), 32.2f}, new float[]{-6.5f, sportsNose(32.2f), 32.2f});
                facePlate(g, PAINT, 1, fwd, new float[]{-6.5f, sportsNose(31.2f), 31.2f}, new float[]{6.5f, sportsNose(31.2f), 31.2f},
                        new float[]{6.5f, sportsNose(31.6f), 31.6f}, new float[]{-6.5f, sportsNose(31.6f), 31.6f});
                facePlate(g, BADGE, 2, fwd, new float[]{-1.5f, sportsNose(30.9f), 30.9f}, new float[]{1.5f, sportsNose(30.9f), 30.9f},
                        new float[]{1.5f, sportsNose(31.9f), 31.9f}, new float[]{-1.5f, sportsNose(31.9f), 31.9f});
            }
            default -> {
                for (int s = -1; s <= 1; s += 2) {
                    noseQuad(g, GLOSS_BLACK, 0, s * 6.6f, s * 14.1f, 30, s * 8.2f, s * 13.7f, 31.9f);
                    noseQuad(g, DRL, 1, s * 7, s * 13.9f, 30.15f, s * 7.3f, s * 13.8f, 30.5f);
                    noseQuad(g, LED_LAMP, 1, s * 8.2f, s * 10.4f, 30.8f, s * 8.6f, s * 10.4f, 31.6f);
                    noseQuad(g, LED_LAMP, 1, s * 11, s * 13.4f, 30.8f, s * 11, s * 13.2f, 31.6f);
                }
                noseQuad(g, BADGE, 0, -1.3f, 1.3f, 30.4f, -1.2f, 1.2f, 31.4f);
                facePlate(g, GLOSS_BLACK, 0, new float[]{0, 0, 1}, new float[]{-10.4f, 2.8f, 33}, new float[]{10.4f, 2.8f, 33}, new float[]{8, 7.4f, 33}, new float[]{-8, 7.4f, 33});
                facePlate(g, HONEYCOMB, 1, new float[]{0, 0, 1}, new float[]{-9.8f, 3.1f, 33}, new float[]{9.8f, 3.1f, 33}, new float[]{7.7f, 7.1f, 33}, new float[]{-7.7f, 7.1f, 33});
            }
        }
    }

    private static void sportsTail(Gfx g) {
        final float z = -34;
        switch (g.era()) {
            case 3 -> {
                for (int s = 1; s >= -1; s -= 2) {
                    for (float x : new float[]{12.2f, 8.6f}) {
                        StudioModels.pod(g, s * x, 9.5f, 1.65f, z + 0.3f, 1.6f, z - 0.6f, CHROME);
                        StudioModels.octZ(g, s * x, 9.5f, 1.25f, z - 0.6f, -1, TAIL, 0);
                        StudioModels.octZ(g, s * x, 9.5f, 0.4f, z - 0.6f, -1, x > 10 ? RED_LENS : REVERSE, 1);
                    }
                }
            }
            case 0 -> {                                                        // slats over the lamps
                zpM(g, z, -1, 4.6f, 7.6f, 14.1f, 11.2f, TAIL_DARK, 0);
                zpM(g, z, -1, 7.4f, 7.9f, 12.2f, 10.9f, TAIL, 1);
                zpM(g, z, -1, 12.4f, 7.9f, 13.9f, 10.9f, AMBER, 1);
                zpM(g, z, -1, 4.9f, 7.9f, 7.2f, 10.9f, REVERSE, 1);
                for (int i = 0; i < 4; i++) {
                    b(g, 4.5f, 7.5f + i * 1.15f, z - 0.55f, 14.2f, 7.85f + i * 1.15f, z, GLOSS_BLACK);
                    b(g, -14.2f, 7.5f + i * 1.15f, z - 0.55f, -4.5f, 7.85f + i * 1.15f, z, GLOSS_BLACK);
                }
            }
            case 1 -> {
                bm(g, 5.5f, 7.9f, z - 0.5f, 14.1f, 11.3f, z + 0.1f, TAIL_DARK);
                zpM(g, z - 0.5f, -1, 9, 8.3f, 13.7f, 10.9f, TAIL, 0);
                zpM(g, z - 0.5f, -1, 6, 8.5f, 8.6f, 10.6f, REVERSE, 0);
                zpM(g, z - 0.5f, -1, 10.4f, 9.1f, 12.4f, 10.1f, RED_LENS, 1);
            }
            default -> {
                b(g, -14.2f, 9.4f, z - 0.5f, 14.2f, 11.2f, z + 0.1f, GLOSS_BLACK);
                zp(g, z - 0.5f, -1, -13.9f, 10.4f, 13.9f, 10.9f, TAIL, 0);
                zpM(g, z - 0.5f, -1, 9.4f, 9.6f, 13.9f, 10, TAIL, 0);
                zpM(g, z - 0.5f, -1, 7, 9.6f, 9, 10.1f, REVERSE, 0);
            }
        }
    }

    private static void sports(Gfx g) {
        // ---- front: bonnet wedge over the wheels, sloped nose carrying the big swept headlamps
        taper(g, 13, new float[][]{{-15, 12}, {15, 12}, {15, 14}, {-15, 14}}, 29, new float[][]{{-15, 12}, {15, 12}, {15, 12.5f}, {-15, 12.5f}}, PAINT);
        b(g, -15, 2, 27, 15, 12, 29, PAINT);
        taper(g, 29, new float[][]{{-15, 2}, {15, 2}, {15, 12.5f}, {-15, 12.5f}}, 33, new float[][]{{-14, 2}, {14, 2}, {14, 8}, {-14, 8}}, PAINT);
        b(g, -9.5f, 2, 13, 9.5f, 12, 27, UNDER);
        archCorners(g, 20, 7, 12, 2, 9.5f, 15, PAINT);
        bm(g, 9.5f, 2, 12.5f, 12, 12, 13, PAINT);
        // ---- rear: quarters rising to a high, short trunk; box and tapered tail
        taper(g, -12.5f, new float[][]{{-15, 12}, {15, 12}, {15, 14}, {-15, 14}}, -34, new float[][]{{-15, 12}, {15, 12}, {15, 15.5f}, {-15, 15.5f}}, PAINT);
        b(g, -15, 2, -28.5f, 15, 12, -26.5f, PAINT);
        taper(g, -28.5f, new float[][]{{-15, 2}, {15, 2}, {15, 12}, {-15, 12}}, -34, new float[][]{{-14.5f, 3}, {14.5f, 3}, {14.5f, 12}, {-14.5f, 12}}, PAINT);
        b(g, -9.5f, 2, -26.5f, 9.5f, 12, -12.5f, UNDER);
        archCorners(g, -19.5f, 7, 12, 2, 9.5f, 15, PAINT);
        bm(g, 9.5f, 2, -12.5f, 12, 12, -12, PAINT);
        bm(g, 12, 2, -12.5f, 15, 14, 13, PAINT);                                                // door walls
        // pedestal spoiler on the trunk lid: two stubby legs and a flat blade
        postM(g, new float[]{9, sportsDeck(-29), -28}, new float[]{9, 17.3f, -28.5f}, 3, 2.5f, PAINT);
        prismX(g, -12.5f, 12.5f, new float[][]{{-27, 17.3f}, {-27, 17.9f}, {-31.5f, 18.4f}, {-31.5f, 17.8f}}, PAINT);

        // ---- glasshouse: three-box coupe roof, black A and B pillars, body-colour C pillars
        prismZ(g, -10, 1, new float[][]{{-11, 23}, {11, 23}, {10, 24}, {-10, 24}}, PAINT);
        postM(g, new float[]{11.5f, 14, 13}, new float[]{10.5f, 23, 1}, 2, 1.5f, GLOSS_BLACK);          // A
        postM(g, new float[]{11.6f, 14, -5}, new float[]{10.6f, 23, -5}, 1.5f, 1.5f, GLOSS_BLACK);     // B
        postM(g, new float[]{12.5f, sportsDeck(-21), -19}, new float[]{10.5f, 23, -8}, 2, 2, PAINT);     // C

        // ---- front detail
        sportsFace(g);
        // body-colour bumper face: wide lower intake, plate, round-ish fog lamps

        // ---- rear detail: wide horizontal tail lamps with clear reverse inserts, plate between them
        sportsTail(g);
        Dress.rearPlate(g, -34, 0, 6.2f, 2.8f);
        zp(g, -34, -1, -1, 11.4f, 1, 11.9f, BADGE, 0);

        // ---- sides: long coupe door, black rub strip, handle, side marker, arch trims
        xpM(g, 15, 11, 3, 11.5f, 13.5f, PAINT_DARK, 0);
        xpM(g, 15, -10.5f, 3, -10, 13.5f, PAINT_DARK, 0);

        // ---- interior
        Cab c = new Cab();
        c.z0 = -12 * U; c.z1 = 0.76f;
        c.yFloor = 0.16f; c.yBelt = 14 * U; c.w = 0.70f;
        c.yHead = 23 * U; c.hz0 = -0.59f; c.hz1 = 0.03f; c.hw = 0.62f;
        c.dashTop = 0.74f; c.cushionTop = 0.20f;
        c.seatX = new float[]{0.36f, -0.36f}; c.seatRows = new float[]{-0.25f};
        c.steerX = 0.36f; c.steerY = 0.80f; c.steerZ = 0.22f; c.tilt = 25f; c.shelf = false;
        c.seatMat = SEAT;
        cabin(g, c);

        // ---- glass
        glass(g, new float[]{-11, 14.2f, 12.3f}, new float[]{11, 14.2f, 12.3f}, new float[]{10, 23, 0.5f}, new float[]{-10, 23, 0.5f});
        glass(g, new float[]{-10, 23, -9.7f}, new float[]{10, 23, -9.7f}, new float[]{11.5f, sportsDeck(-20.7f), -20.7f}, new float[]{-11.5f, sportsDeck(-20.7f), -20.7f});
        glassM(g, new float[]{11.2f, 14, 13}, new float[]{10.2f, 23, 1}, new float[]{10.2f, 23, -5}, new float[]{11.2f, 14, -5});
        glassM(g, new float[]{11.2f, 14, -6.5f}, new float[]{10.2f, 23, -6.5f}, new float[]{10.2f, 23, -9}, new float[]{11.6f, sportsDeck(-19.5f), -19.5f});
    }

    // ===================================================================== pickup
    // 4.8 long, 2.0 wide, 1.9 high. Tall cab with leaning sides under a bevelled roof, a bonnet that falls slightly to a
    // tapered nose, a trapezoid power bulge, big chrome grille and bumpers with angled ends, black trim round the
    // chamfered arches, running boards and an open bed with liner, wheel humps and a tailgate.
    // Pixels: half width 16, belt y 20, roof y 28..30, nose z 38, bed z -38..-9.

    private static float pickupHood(float z) {
        return 19f - 0.5f * (z - 13f) / 21f;     // bonnet top, z 13..34
    }

    /** Pickup and SUV front end: bonnet with power bulge, tapered nose, chrome grille and bumper, front arches. */
    static void pickupNose(Gfx g) {
        pickupNose(g, 0);
    }

    /** style: whose grille it wears (0 Ironside, 1 Kestrel, 2 the minivan's, 3 the off-roader's). */
    static void pickupNose(Gfx g, int style) {
        // ---- front
        taper(g, 13, new float[][]{{-16, 15}, {16, 15}, {16, 19}, {-16, 19}}, 34, new float[][]{{-16, 15}, {16, 15}, {16, 18.5f}, {-16, 18.5f}}, PAINT);
        b(g, -16, 6, 32, 16, 15, 34, PAINT);
        taper(g, 34, new float[][]{{-16, 6}, {16, 6}, {16, 18.5f}, {-16, 18.5f}}, 36.5f, new float[][]{{-15.5f, 6}, {15.5f, 6}, {15.5f, 17.5f}, {-15.5f, 17.5f}}, PAINT);
        taper(g, 16, new float[][]{{-6, pickupHood(16) - 0.05f}, {6, pickupHood(16) - 0.05f}, {4.5f, pickupHood(16) + 1}, {-4.5f, pickupHood(16) + 1}},
                32, new float[][]{{-6, pickupHood(32) - 0.05f}, {6, pickupHood(32) - 0.05f}, {4.5f, pickupHood(32) + 1}, {-4.5f, pickupHood(32) + 1}}, PAINT);
        b(g, -10.5f, 6, 14, 10.5f, 15, 32, UNDER);
        archCorners(g, 23, 9, 15, 3, 10.5f, 16, PAINT);
        bm(g, 10.5f, 6, 13, 13, 15, 14, PAINT);
        // ---- front detail
        Dress.truckBumper(g, 36.5f, 1, g.era());
        zp(g, 38.5f, 1, -3, 5.8f, 3, 8, PLATE, 3);
        truckFace(g, style);
        facePlate(g, GLOSS_BLACK, 0, new float[]{0, 1, 0}, new float[]{-16, pickupHood(13), 13}, new float[]{16, pickupHood(13), 13},
                new float[]{16, pickupHood(14), 14}, new float[]{-16, pickupHood(14), 14});
    }

    private static void pickup(Gfx g) {
        pickupNose(g);
        // ---- cab
        bm(g, 13, 6, -9, 16, 20, 14, PAINT);
        b(g, -13, 6, -10, 13, 20, -9, PAINT);
        prismZ(g, -9, 6, new float[][]{{-13, 28}, {13, 28}, {12, 30}, {-12, 30}}, PAINT);
        postM(g, new float[]{13.5f, 20, 13}, new float[]{12.5f, 28, 6}, 2, 1.5f, PAINT);        // A
        postM(g, new float[]{13.5f, 20, -7}, new float[]{12.5f, 28, -7}, 2, 2, PAINT);          // C
        b(g, -12.5f, 20, -9, 12.5f, 22, -8, PAINT);
        b(g, -12.5f, 27, -9, 12.5f, 28, -8, PAINT);

        // ---- bed
        b(g, -10.5f, 6, -37, 10.5f, 10, -10, UNDER);
        b(g, -10.5f, 10, -37, 10.5f, 12, -10, LINER);
        bm(g, 10.5f, 10, -37, 13, 12, -31, LINER);
        bm(g, 10.5f, 10, -13, 13, 12, -10, LINER);
        bm(g, 9.5f, 12, -31, 10.5f, 15, -13, LINER);
        bm(g, 9.5f, 15, -31, 13, 16, -13, LINER);
        bm(g, 13, 6, -38, 16, 20, -31, PAINT);
        bm(g, 13, 6, -13, 16, 20, -10, PAINT);
        bm(g, 13, 15, -31, 16, 20, -13, PAINT);
        archCorners(g, -22, 9, 15, 3, 13, 16, PAINT);
        b(g, -13, 6, -38, 13, 20, -37, PAINT);
        xpInM(g, 13, -37, 12, -10, 20, LINER, 0);
        ypM(g, 20, 13, -38, 16, -10, PAINT_DARK, 0);

        // ---- bumpers with angled ends, running boards, hooks, hitch, exhaust
        b(g, -1, 4, -42, 1, 6, -40, TRIM);
        b(g, -12, 4, -39, -10, 5, -38, EXHAUST);

        for (float x : new float[]{-5, -2, 2, 5}) {
            yp(g, 30, x - 1, 4.5f, x + 1, 5.5f, AMBER, 0);
        }

        // ---- rear detail
        zp(g, -38, -1, -2, 17.5f, 2, 18.5f, GLOSS_BLACK, 0);
        zp(g, -38, -1, -5, 14, 5, 15.5f, BADGE, 0);
        Dress.uprightTails(g, -38, 13.3f, 11.6f, 15.7f, 19.5f);
        zp(g, -40, -1, -3, 5.8f, 3, 8, PLATE, 3);

        // ---- sides
        xpM(g, 16, 12.5f, 7, 13, 19.5f, PAINT_DARK, 0);
        xpM(g, 16, -8.5f, 7, -8, 19.5f, PAINT_DARK, 0);

        // ---- interior
        Cab c = new Cab();
        c.z0 = -8 * U; c.z1 = 0.78f;
        c.yFloor = 0.46f; c.yBelt = 20 * U; c.w = 13 * U;
        c.yHead = 28 * U; c.hz0 = -0.48f; c.hz1 = 0.33f; c.hw = 0.74f;
        c.dashTop = 1.30f; c.cushionTop = 0.50f;
        c.seatX = new float[]{0.41f, -0.41f}; c.seatRows = new float[]{-0.05f};
        c.steerX = 0.41f; c.steerY = 1.14f; c.steerZ = 0.34f; c.tilt = 28f; c.shelf = false;
        c.seatMat = SEAT;
        cabin(g, c);

        // ---- glass
        glass(g, new float[]{-13, 20.2f, 12.8f}, new float[]{13, 20.2f, 12.8f}, new float[]{12, 28, 6}, new float[]{-12, 28, 6});
        glass(g, new float[]{-12.5f, 22, -8.5f}, new float[]{12.5f, 22, -8.5f}, new float[]{12.5f, 27, -8.5f}, new float[]{-12.5f, 27, -8.5f});
        glassM(g, new float[]{13.5f, 20, 13}, new float[]{12.5f, 28, 6}, new float[]{12.5f, 28, -7}, new float[]{13.5f, 20, -7});
    }

    // ================================================================== hatchback
    // 3.8 long, 1.9 wide, 1.7 high. The sedan's front end on a shorter body that ends in a near-vertical hatch:
    // four doors, a long roof, D pillars down to a short tail. Pixels: half width 15, belt y 15, roof 25..27, tail z -27.

    private static void hatch(Gfx g) {
        sedanNose(g, 1);
        // ---- body: doors, rear quarters over the arch, hatch panel and tapered tail
        bm(g, 12, 3, -8, 15, 15, 14, PAINT);
        bm(g, 10.1f, 3.1f, -22, 11.9f, 11.93f, -8, UNDER);                                               // rear wheel houses
        archCorners(g, -15, 7, 12, 2.5f, 10, 15, PAINT);
        bm(g, 10, 3, -8, 12, 12, -7.5f, PAINT);
        bm(g, 12, 12, -24, 15, 15, -8, PAINT);
        b(g, -15, 3, -24, 15, 12, -22, PAINT);
        b(g, -12, 12, -24, 12, 15, -23.5f, PAINT);
        taper(g, -24, new float[][]{{-15, 3}, {15, 3}, {15, 15}, {-15, 15}}, -27, new float[][]{{-14, 3.5f}, {14, 3.5f}, {14, 14.5f}, {-14, 14.5f}}, PAINT);

        // ---- glasshouse
        prismZ(g, -21, 5, new float[][]{{-11.5f, 25}, {11.5f, 25}, {10.5f, 27}, {-10.5f, 27}}, PAINT);
        postM(g, new float[]{12.5f, 15, 14}, new float[]{11, 25, 5}, 2, 1.5f, PAINT);             // A
        postM(g, new float[]{12.5f, 15, -2}, new float[]{11, 25, -2}, 2, 2, GLOSS_BLACK);        // B
        postM(g, new float[]{12.5f, 15, -22}, new float[]{11, 25, -19}, 2, 2, PAINT);            // D

        // ---- rear
        Dress.rearPlate(g, -27, 0, 7, 3);
        Dress.uprightTails(g, -27, 9.8f, 8, 13.6f, 14);
        zp(g, -27, -1, -1, 11, 1, 12, BADGE, 0);

        // ---- sides
        xpM(g, 15, -3.25f, 4.5f, -2.75f, 14.5f, PAINT_DARK, 0);
        xpM(g, 15, -24, 14.5f, 14, 15, CHROME, 0);

        // ---- interior
        Cab c = new Cab();
        c.z0 = -22 * U; c.z1 = 14 * U;
        c.yFloor = 5 * U; c.yBelt = 15 * U; c.w = 12 * U;
        c.yHead = 25 * U; c.hz0 = -1.28f; c.hz1 = 0.28f; c.hw = 0.66f;
        c.dashTop = 0.97f; c.cushionTop = 0.32f;
        c.seatX = new float[]{0.38f, -0.38f}; c.seatRows = new float[]{-0.05f, -0.60f};
        c.steerX = 0.38f; c.steerY = 0.97f; c.steerZ = 0.31f; c.tilt = 28f; c.shelf = true;
        c.seatMat = SEAT;
        cabin(g, c);

        // ---- glass
        glass(g, new float[]{-12.3f, 15.2f, 13.8f}, new float[]{12.3f, 15.2f, 13.8f}, new float[]{10.6f, 25, 5}, new float[]{-10.6f, 25, 5});
        glass(g, new float[]{-10.6f, 25, -20.7f}, new float[]{10.6f, 25, -20.7f}, new float[]{12, 15, -23.7f}, new float[]{-12, 15, -23.7f});
        glassM(g, new float[]{12.5f, 15, 14}, new float[]{11, 25, 5}, new float[]{11, 25, -2}, new float[]{12.5f, 15, -2});
        glassM(g, new float[]{12.5f, 15, -4}, new float[]{11, 25, -4}, new float[]{11, 25, -19}, new float[]{12.5f, 15, -22});
    }

    // ======================================================================== SUV
    // 4.7 long, 2.0 wide, 1.9 high. The pickup's front end with a long two-row cabin under one roof, black B pillars,
    // body-colour D pillars and a square tailgate. Pixels: half width 16, belt y 20, roof y 28..30, tail z -35.

    private static void suv(Gfx g) {
        pickupNose(g, 1);
        // ---- body: doors, rear quarters round the arch, wheel houses, tailgate
        bm(g, 13, 6, -13, 16, 20, 14, PAINT);
        bm(g, 13, 15, -31, 16, 20, -13, PAINT);
        bm(g, 13, 6, -35, 16, 20, -31, PAINT);
        archCorners(g, -22, 9, 15, 3, 13, 16, PAINT);
        bm(g, 10.5f, 6, -31, 12.9f, 15, -13, UNDER);
        b(g, -13, 6, -35, 13, 20, -34, PAINT);

        // ---- glasshouse
        prismZ(g, -35, 6, new float[][]{{-13, 28}, {13, 28}, {12, 30}, {-12, 30}}, PAINT);
        postM(g, new float[]{13.5f, 20, 13}, new float[]{12.5f, 28, 6}, 2, 1.5f, PAINT);         // A
        postM(g, new float[]{13.5f, 20, 1}, new float[]{12.49f, 28.1f, 1}, 2, 2, GLOSS_BLACK);       // B
        postM(g, new float[]{13.5f, 20, -33}, new float[]{12.5f, 28, -33}, 2, 2, PAINT);         // D

        // ---- rear
        zp(g, -35, -1, -4, 17, 4, 18, BADGE, 0);
        Dress.uprightTails(g, -35, 13.2f, 11.2f, 15.7f, 19.5f);
        Dress.rearPlate(g, -35, 0, 12.4f, 3);
        zp(g, -37, -1, -11, 5.5f, -9, 6.5f, EXHAUST, 0);

        // ---- sides
        xpM(g, 16, 12.5f, 7, 13, 19.5f, PAINT_DARK, 0);
        xpM(g, 16, -0.25f, 7, 0.25f, 19.5f, PAINT_DARK, 0);
        xpM(g, 16, -11.5f, 7, -11, 19.5f, PAINT_DARK, 0);

        // ---- interior
        Cab c = new Cab();
        c.z0 = -34 * U; c.z1 = 0.78f;
        c.yFloor = 0.46f; c.yBelt = 20 * U; c.w = 13 * U;
        c.yHead = 28 * U; c.hz0 = -2.08f; c.hz1 = 0.33f; c.hw = 0.74f;
        c.dashTop = 1.30f; c.cushionTop = 0.50f;
        c.seatX = new float[]{0.41f, -0.41f}; c.seatRows = new float[]{-0.05f, -0.62f};
        c.steerX = 0.41f; c.steerY = 1.14f; c.steerZ = 0.34f; c.tilt = 28f; c.shelf = false;
        cabin(g, c);

        // ---- glass
        glass(g, new float[]{-13, 20.2f, 12.8f}, new float[]{13, 20.2f, 12.8f}, new float[]{12, 28, 6}, new float[]{-12, 28, 6});
        glass(g, new float[]{-12.4f, 20, -34.5f}, new float[]{12.4f, 20, -34.5f}, new float[]{12.4f, 28, -34.5f}, new float[]{-12.4f, 28, -34.5f});
        glassM(g, new float[]{13.5f, 20, 13}, new float[]{12.5f, 28, 6}, new float[]{12.5f, 28, 1}, new float[]{13.5f, 20, 1});
        glassM(g, new float[]{13.5f, 20, -1}, new float[]{12.5f, 28, -1}, new float[]{12.5f, 28, -33}, new float[]{13.5f, 20, -33});
    }

    // ======================================================================= taxi
    // The sedan with a lit TAXI sign on the roof and a checker band along the doors.

    private static void taxiKit(Gfx g) {
        b(g, -8, 27, -5, 8, 32.5f, -3, GLOSS_BLACK);                                           // sign housing
        zp(g, -3, 1, -7.5f, 27.25f, 7.5f, 32.25f, TAXI_SIGN, 0);                                // reads from the front
        zp(g, -5, -1, 7.5f, 27.25f, -7.5f, 32.25f, TAXI_SIGN, 0);                               // ...and from behind
        xpM(g, 15, -13, 8, 13, 10, CHECKER, 1);                                                 // checker band
        xpM(g, 15, -3.25f, 4.5f, -2.75f, 14.5f, PAINT_DARK, 2);                                 // door seam over the band
    }

    // ===================================================================== police
    // The sedan in black and white: white doors, a red/blue light bar that flashes while someone is driving,
    // black mirrors and a star badge on each front door.

    private static void policeKit(Gfx g) {
        b(g, -9, 27, -4.5f, 9, 28, -1.5f, TRIM);                                                // light bar base
        b(g, 0.5f, 28, -4.5f, 9, 29.5f, -1.5f, BAR_RED);                                        // left half (red)
        b(g, -9, 28, -4.5f, -0.5f, 29.5f, -1.5f, BAR_BLUE);                                     // right half (blue)
        b(g, -0.5f, 28, -4.5f, 0.5f, 29.5f, -1.5f, TRIM);
        xpM(g, 15, -13, 4.5f, 13, 14.5f, WHITE, 1);                                             // white doors
        xpM(g, 15, -3.25f, 4.5f, -2.75f, 14.5f, TRIM, 2);
        xpM(g, 15, 4, 7, 7, 10, BADGE, 2);                                                      // door star
        xpM(g, 15, 4.75f, 7.75f, 6.25f, 9.25f, AMBER, 3);
    }

    // ================================================================== station wagon
    // 4.2 long. The sedan's front end, four doors and a long roof that runs to a near-vertical tailgate, with wood
    // panels on the doors. Pixels: half width 15, belt y 15, roof 25..27, tail z -33.5.

    private static void wagon(Gfx g) {
        sedanNose(g, 1);
        bm(g, 12, 3, -14, 15, 15, 14, PAINT);
        bm(g, 10.1f, 3.1f, -28, 11.9f, 11.93f, -14, UNDER);
        archCorners(g, -21, 7, 12, 2.5f, 10, 15, PAINT);
        bm(g, 10, 3, -14, 12, 12, -13.5f, PAINT);
        bm(g, 12, 12, -30, 15, 15, -14, PAINT);
        b(g, -15, 3, -30, 15, 12, -28, PAINT);
        b(g, -12, 12, -30, 12, 15, -29.5f, PAINT);
        taper(g, -30, new float[][]{{-15, 3}, {15, 3}, {15, 15}, {-15, 15}}, -33.5f, new float[][]{{-14, 3.5f}, {14, 3.5f}, {14, 14.5f}, {-14, 14.5f}}, PAINT);

        prismZ(g, -27, 5, new float[][]{{-11.5f, 25}, {11.5f, 25}, {10.5f, 27}, {-10.5f, 27}}, PAINT);
        postM(g, new float[]{12.5f, 15, 14}, new float[]{11, 25, 5}, 2, 1.5f, PAINT);             // A
        postM(g, new float[]{12.5f, 15, -2}, new float[]{11, 25, -2}, 2, 2, GLOSS_BLACK);        // B
        postM(g, new float[]{12.5f, 15, -12.5f}, new float[]{11, 25, -12.5f}, 2, 1.5f, GLOSS_BLACK); // C
        postM(g, new float[]{12.5f, 15, -28}, new float[]{11, 25, -25}, 2, 2, PAINT);            // D

        // rear
        Dress.rearPlate(g, -33.5f, 0, 7, 3);
        Dress.uprightTails(g, -33.5f, 10.4f, 7.6f, 13.6f, 14.2f);
        zp(g, -33.5f, -1, -1, 11, 1, 12, BADGE, 0);

        // sides: sill, wood door panels framed by the seams, handles, chrome belt, arch trims
        xpM(g, 15, -12.5f, 5.5f, 12.5f, 11, WOOD, 0);
        xpM(g, 15, -3.25f, 4.5f, -2.75f, 14.5f, PAINT_DARK, 1);
        xpM(g, 15, -12.75f, 4.5f, -12.25f, 14.5f, PAINT_DARK, 1);
        xpM(g, 15, -30, 14.5f, 14, 15, CHROME, 0);

        Cab c = new Cab();
        c.z0 = -29 * U; c.z1 = 14 * U;
        c.yFloor = 5 * U; c.yBelt = 15 * U; c.w = 12 * U;
        c.yHead = 25 * U; c.hz0 = -1.68f; c.hz1 = 0.28f; c.hw = 0.66f;
        c.dashTop = 0.97f; c.cushionTop = 0.32f;
        c.seatX = new float[]{0.41f, -0.41f}; c.seatRows = new float[]{-0.05f, -0.60f};
        c.steerX = 0.41f; c.steerY = 0.97f; c.steerZ = 0.31f; c.tilt = 28f; c.shelf = false;
        c.seatMat = SEAT;
        cabin(g, c);

        glass(g, new float[]{-12.3f, 15.2f, 13.8f}, new float[]{12.3f, 15.2f, 13.8f}, new float[]{10.6f, 25, 5}, new float[]{-10.6f, 25, 5});
        glass(g, new float[]{-10.6f, 25, -26.7f}, new float[]{10.6f, 25, -26.7f}, new float[]{12, 15, -29.7f}, new float[]{-12, 15, -29.7f});
        glassM(g, new float[]{12.5f, 15, 14}, new float[]{11, 25, 5}, new float[]{11, 25, -2}, new float[]{12.5f, 15, -2});
        glassM(g, new float[]{12.5f, 15, -4}, new float[]{11, 25, -4}, new float[]{11, 25, -12.5f}, new float[]{12.5f, 15, -12.5f});
        glassM(g, new float[]{12.5f, 15, -14}, new float[]{11, 25, -14}, new float[]{11, 25, -25}, new float[]{12.5f, 15, -28});
    }

    // ===================================================================== panel van
    // 4.9 long, 2.2 high. The pickup's front end, a long windowless cargo box with a high roof, a sliding side door and
    // split rear doors with small windows. Pixels: half width 16, belt y 20, roof 28..35, tail z -38.

    private static void van(Gfx g) {
        pickupNose(g);
        bm(g, 13, 6, -13, 16, 20, 14, PAINT);
        bm(g, 13, 15, -31, 16, 20, -13, PAINT);
        bm(g, 13, 6, -38, 16, 20, -31, PAINT);
        archCorners(g, -22, 9, 15, 3, 13, 16, PAINT);
        bm(g, 10.5f, 6, -31, 12.9f, 15, -13, UNDER);
        b(g, -13, 6, -38, 13, 20, -37, PAINT);

        // cargo box above the belt: leaning side panels, cab roof, high roof with a sloped front
        taper(g, -38, new float[][]{{12, 20}, {14, 20}, {13, 28}, {11, 28}}, -1, new float[][]{{12, 20}, {14, 20}, {13, 28}, {11, 28}}, PAINT);
        taper(g, -38, new float[][]{{-14, 20}, {-12, 20}, {-11, 28}, {-13, 28}}, -1, new float[][]{{-14, 20}, {-12, 20}, {-11, 28}, {-13, 28}}, PAINT);
        prismZ(g, -38, 6, new float[][]{{-13, 28}, {13, 28}, {12, 30}, {-12, 30}}, PAINT);
        prismZ(g, -38, -2, new float[][]{{-12, 30}, {12, 30}, {11, 35}, {-11, 35}}, PAINT);
        taper(g, -2, new float[][]{{-12, 30}, {12, 30}, {11, 35}, {-11, 35}}, 2, new float[][]{{-12, 30}, {12, 30}, {11.5f, 31}, {-11.5f, 31}}, PAINT);
        postM(g, new float[]{13.5f, 20, 13}, new float[]{12.5f, 28, 6}, 2, 1.5f, PAINT);         // A
        postM(g, new float[]{13.5f, 20, 1}, new float[]{12.49f, 28.1f, 1}, 2, 2, GLOSS_BLACK);       // B
        b(g, -0.5f, 20, -38, 0.5f, 28, -37, PAINT);                                             // rear door split

        // rear
        zp(g, -38, -1, -0.25f, 6, 0.25f, 20, TRIM, 0);
        Dress.uprightTails(g, -38, 13.3f, 11, 15.7f, 19.5f);
        Dress.rearPlate(g, -38, 5, 8.5f, 3);
        zpM(g, -38, -1, 1.5f, 15, 3.5f, 15.75f, CHROME, 0);
        zp(g, -40, -1, -12, 5.5f, -10, 6.5f, EXHAUST, 0);

        // sides: front door, sliding door, handles, sill, marker lamps, arch trims
        xpM(g, 16, 12.5f, 7, 13, 19.5f, PAINT_DARK, 0);
        xpM(g, 16, -1.25f, 7, -0.75f, 19.5f, PAINT_DARK, 0);
        xpM(g, 16, -11.75f, 7, -11.25f, 19.5f, PAINT_DARK, 0);

        Cab c = new Cab();
        c.z0 = -37 * U; c.z1 = 0.78f;
        c.yFloor = 0.46f; c.yBelt = 20 * U; c.w = 13 * U;
        c.yHead = 28 * U; c.hz0 = -0.10f; c.hz1 = 0.33f; c.hw = 0.74f;
        c.dashTop = 1.30f; c.cushionTop = 0.50f;
        c.seatX = new float[]{0.41f, -0.41f}; c.seatRows = new float[]{-0.05f};
        c.steerX = 0.41f; c.steerY = 1.14f; c.steerZ = 0.34f; c.tilt = 28f; c.shelf = false;
        c.seatMat = SEAT;
        cabin(g, c);

        glass(g, new float[]{-13, 20.2f, 12.8f}, new float[]{13, 20.2f, 12.8f}, new float[]{12, 28, 6}, new float[]{-12, 28, 6});
        glassM(g, new float[]{13.5f, 20, 13}, new float[]{12.5f, 28, 6}, new float[]{12.5f, 28, 1}, new float[]{13.5f, 20, 1});
        for (int s = -1; s <= 1; s += 2) {                                                       // rear door windows
            glass(g, new float[]{s * 0.5f, 21, -37.5f}, new float[]{s * 11.6f, 21, -37.5f}, new float[]{s * 10.8f, 27.5f, -37.5f}, new float[]{s * 0.5f, 27.5f, -37.5f});
        }
    }

    // ===================================================================== off-roader
    // Lifted open-top 4x4: the pickup's front end, an upright windscreen frame, no roof, a roll bar behind the
    // front seats, a rear tub with a bench, chunky fender flares, tread-plate steps and a spare wheel on the tailgate.
    // Pixels (before the lift): half width 16, belt y 20, tail z -34.

    private static void offroader(Gfx g) {
        pickupNose(g, 3);
        bm(g, 13, 6, -13, 16, 20, 14, PAINT);
        bm(g, 13, 15, -31, 16, 20, -13, PAINT);
        bm(g, 13, 6, -34, 16, 20, -31, PAINT);
        archCorners(g, -22, 9, 15, 3, 13, 16, PAINT);
        bm(g, 10.5f, 6, -31, 12.9f, 15, -13, UNDER);
        b(g, -13, 6, -34, 13, 20, -33, PAINT);
        ypM(g, 20, 13, -34, 16, 14, GLOSS_BLACK, 0);                                            // rubber tub capping

        // windscreen frame and roll bar (chunky, no thin rods)
        postM(g, new float[]{13.5f, 20, 13}, new float[]{13.5f, 29, 11}, 2, 1.5f, GLOSS_BLACK);
        b(g, -14.5f, 29, 9.5f, 14.5f, 30.5f, 11, GLOSS_BLACK);
        postM(g, new float[]{14, 20, -12}, new float[]{13, 30, -13}, 2, 2, GLOSS_BLACK);
        b(g, -14, 30, -15, 14, 31.5f, -13, GLOSS_BLACK);

        // spare wheel on the tailgate
        g.stack().push();
        g.stack().translate(0f, 13 * U, -36.7f * U);
        g.stack().multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(90f));
        g.blockWheel(1, 0.38f, 5 * U, 6, SILVER);
        g.stack().pop();

        // rear
        Dress.uprightTails(g, -34, 13.3f, 12, 15.7f, 19.5f);
        zp(g, -36, -1, 5, 5.7f, 10.6f, 8, PLATE, 3);

        // sides: door line, handle, tread-plate steps, fender flares
        xpM(g, 16, 12.5f, 7, 13, 19.5f, PAINT_DARK, 0);
        xpM(g, 16, -11.75f, 7, -11.25f, 19.5f, PAINT_DARK, 0);
        bm(g, 16, 5, -12, 17.5f, 6.5f, 12, TREAD);

        Cab c = new Cab();
        c.z0 = -33 * U; c.z1 = 0.78f;
        c.yFloor = 0.46f; c.yBelt = 20 * U; c.w = 13 * U;
        c.yHead = 0;
        c.dashTop = 1.30f; c.cushionTop = 0.50f;
        c.seatX = new float[]{0.41f, -0.41f}; c.seatRows = new float[]{-0.05f, -0.62f};
        c.steerX = 0.41f; c.steerY = 1.14f; c.steerZ = 0.34f; c.tilt = 28f; c.shelf = false;
        c.seatMat = SEAT; c.accent = GLOSS_BLACK;
        cabin(g, c);

        glass(g, new float[]{-12.5f, 20.2f, 12.6f}, new float[]{12.5f, 20.2f, 12.6f}, new float[]{12.5f, 29, 10.6f}, new float[]{-12.5f, 29, 10.6f});
    }

    // ======================================================================= Volta Arc
    // A modern electric fastback: smooth nose with no grille, a full-width LED light bar front and back, a black
    // glass roof, flush door handles and dark aero wheels. Pixels: half width 15, belt y 14, roof 25..26.5.

    private static float arcNose(float z) {
        return 12.5f - 3.5f * (z - 28f) / 4f;      // sloped nose top, z 28..32
    }

    private static float arcDeck(float z) {
        return 14f + (-12.5f - z) / 19.5f;         // rear deck, z -12.5..-32
    }

    private static void arc(Gfx g) {
        taper(g, 13, new float[][]{{-15, 12}, {15, 12}, {15, 14}, {-15, 14}}, 28, new float[][]{{-15, 12}, {15, 12}, {15, 12.5f}, {-15, 12.5f}}, PAINT);
        b(g, -15, 3, 27, 15, 12, 28, PAINT);
        taper(g, 28, new float[][]{{-15, 3}, {15, 3}, {15, 12.5f}, {-15, 12.5f}}, 32, new float[][]{{-14, 4}, {14, 4}, {14, 9}, {-14, 9}}, PAINT);
        b(g, -9.9f, 3.1f, 13, 9.9f, 11.9f, 27, UNDER);
        archCorners(g, 20, 7, 12, 2.5f, 10, 15, PAINT);
        bm(g, 10, 3, 12.5f, 12, 12, 13, PAINT);
        bm(g, 12, 3, -12.5f, 15, 14, 13, PAINT);                                                  // doors
        bm(g, 10.1f, 3.1f, -27, 11.9f, 11.93f, -13, UNDER);
        archCorners(g, -20, 7, 12, 2.5f, 10, 15, PAINT);
        bm(g, 10, 3, -13, 12, 12, -12.5f, PAINT);
        taper(g, -12.5f, new float[][]{{-15, 12}, {15, 12}, {15, 14}, {-15, 14}}, -32, new float[][]{{-15, 12}, {15, 12}, {15, 15}, {-15, 15}}, PAINT);
        b(g, -15, 3, -29, 15, 12, -27, PAINT);
        taper(g, -29, new float[][]{{-15, 3}, {15, 3}, {15, 12}, {-15, 12}}, -32, new float[][]{{-14.5f, 4}, {14.5f, 4}, {14.5f, 12}, {-14.5f, 12}}, PAINT);

        prismZ(g, -9, 4, new float[][]{{-11, 25}, {11, 25}, {10, 26.5f}, {-10, 26.5f}}, GLOSS_BLACK);    // glass roof
        postM(g, new float[]{12.5f, 14, 13}, new float[]{10.5f, 25, 4}, 2, 1.5f, GLOSS_BLACK);
        postM(g, new float[]{11.9f, 14, -2.5f}, new float[]{10.6f, 25, -2.5f}, 1.5f, 1.5f, GLOSS_BLACK);
        postM(g, new float[]{12.5f, arcDeck(-21), -19}, new float[]{10.5f, 25, -7}, 2, 2, PAINT);

        float[] fwd = {0, 1, 1};
        facePlate(g, DRL, 0, fwd, new float[]{-13.5f, arcNose(28.3f), 28.3f}, new float[]{13.5f, arcNose(28.3f), 28.3f},
                new float[]{13.5f, arcNose(28.8f), 28.8f}, new float[]{-13.5f, arcNose(28.8f), 28.8f});
        for (int sd = -1; sd <= 1; sd += 2) {
            facePlate(g, LED_LAMP, 0, fwd, new float[]{sd * 9.5f, arcNose(29f), 29f}, new float[]{sd * 13.5f, arcNose(29f), 29f},
                    new float[]{sd * 13.5f, arcNose(30.4f), 30.4f}, new float[]{sd * 9.5f, arcNose(30.4f), 30.4f});
        }
        facePlate(g, BADGE, 0, fwd, new float[]{-1.2f, arcNose(29.4f), 29.4f}, new float[]{1.2f, arcNose(29.4f), 29.4f},
                new float[]{1.2f, arcNose(30.2f), 30.2f}, new float[]{-1.2f, arcNose(30.2f), 30.2f});
        zp(g, 32, 1, -10, 4.4f, 10, 7, GLOSS_BLACK, 0);

        zp(g, -32, -1, -14, 10, 14, 11, LED_TAIL, 0);
        Dress.rearPlate(g, -32, 0, 6.4f, 3);
        zp(g, -32, -1, -1.5f, 11.3f, 1.5f, 11.9f, BADGE, 0);

        xpM(g, 15, -2.75f, 4.5f, -2.25f, 13.5f, PAINT_DARK, 0);

        Cab c = new Cab();
        c.z0 = -14 * U; c.z1 = 12 * U;
        c.yFloor = 4 * U; c.yBelt = 14 * U; c.w = 12 * U;
        c.yHead = 25 * U; c.hz0 = -0.55f; c.hz1 = 0.25f; c.hw = 0.62f;
        c.dashTop = 0.82f; c.cushionTop = 0.32f;
        c.seatX = new float[]{0.40f, -0.40f}; c.seatRows = new float[]{-0.05f, -0.60f};
        c.steerX = 0.40f; c.steerY = 0.92f; c.steerZ = 0.26f; c.tilt = 26f; c.shelf = false;
        c.seatMat = SEAT;
        cabin(g, c);

        glass(g, new float[]{-11, 14.2f, 12.3f}, new float[]{11, 14.2f, 12.3f}, new float[]{10, 25, 4.5f}, new float[]{-10, 25, 4.5f});
        glass(g, new float[]{-10, 25, -8.7f}, new float[]{10, 25, -8.7f}, new float[]{11.5f, arcDeck(-20.7f), -20.7f}, new float[]{-11.5f, arcDeck(-20.7f), -20.7f});
        glassM(g, new float[]{11.2f, 14, 13}, new float[]{10.2f, 25, 4}, new float[]{10.2f, 25, -1.75f}, new float[]{11.2f, 14, -1.75f});
        glassM(g, new float[]{11.2f, 14, -3.25f}, new float[]{10.2f, 25, -3.25f}, new float[]{10.2f, 25, -8}, new float[]{11.6f, arcDeck(-19.5f), -19.5f});
    }

    // ===================================================================== Vantera Apex
    // A mid-engine supercar: a low bonnet between raised front fenders with the lamps in their sloping noses, a cab-
    // forward glasshouse, side air intakes, flying buttresses onto tall rear haunches, a louvred engine deck, a low
    // wing and a carbon splitter. Pixels: half width 15, belt y 11, roof 23..24.

    private static float apexHood(float z) {
        return 12f - 2.2f * (z - 12f) / 16f;      // bonnet between the fenders, z 12..28
    }

    private static float apexNose(float z) {
        return 9.8f - 4.8f * (z - 28f) / 4f;      // nose, z 28..32
    }

    private static float apexFender(float z) {
        return 14f - 5.5f * (z - 28f) / 3f;       // top of a fender's sloping front, z 28..31
    }

    private static float apexDeck(float z) {
        return 14f - (-12f - z) / 19f;            // engine deck, z -12..-31
    }

    private static void apex(Gfx g) {
        // front: bonnet, raised fenders over the wheels, front wall, nose
        taper(g, 12, new float[][]{{-9.5f, 9}, {9.5f, 9}, {9.5f, 12}, {-9.5f, 12}}, 28, new float[][]{{-9.5f, 9}, {9.5f, 9}, {9.5f, apexHood(28)}, {-9.5f, apexHood(28)}}, PAINT);
        bm(g, 9.5f, 12.5f, 13, 15, 14, 28, PAINT);
        taper(g, 28, new float[][]{{9.5f, 12.5f}, {15, 12.5f}, {15, 14}, {9.5f, 14}}, 31, new float[][]{{9.5f, 6}, {14.4f, 6}, {14.4f, 8.5f}, {9.5f, 8.5f}}, PAINT);
        taper(g, 28, new float[][]{{-15, 12.5f}, {-9.5f, 12.5f}, {-9.5f, 14}, {-15, 14}}, 31, new float[][]{{-14.4f, 6}, {-9.5f, 6}, {-9.5f, 8.5f}, {-14.4f, 8.5f}}, PAINT);
        b(g, -15, 2, 27, 15, 9.8f, 28, PAINT);
        bm(g, 9.5f, 9.8f, 27, 15, 12.5f, 28, PAINT);
        taper(g, 28, new float[][]{{-15, 2}, {15, 2}, {15, 9.8f}, {-15, 9.8f}}, 32, new float[][]{{-14, 2}, {14, 2}, {14, 5}, {-14, 5}}, PAINT);
        b(g, -9.5f, 2, 13, 9.5f, 9, 27, UNDER);
        archCorners(g, 20, 7, 12.5f, 2, 9.5f, 15, PAINT);
        bm(g, 9.5f, 2, 12.5f, 12, 12.5f, 13, PAINT);
        bm(g, 12, 2, -12, 15, 11, 13, PAINT);                                                     // doors

        // rear: engine bay, tall haunches over the wheels, deck, tail
        b(g, -9.5f, 2, -28, 9.5f, 11, -12, UNDER);
        archCorners(g, -21, 7, 12.5f, 2, 9.5f, 15, PAINT);
        bm(g, 9.5f, 2, -14, 12, 12.5f, -12, PAINT);
        bm(g, 9.5f, 12.5f, -28, 15, 14.5f, -12, PAINT);
        bm(g, 12, 11, -14, 15, 12.5f, -12, PAINT);
        taper(g, -12, new float[][]{{-9.5f, 11}, {9.5f, 11}, {9.5f, 14}, {-9.5f, 14}}, -31, new float[][]{{-9.5f, 11}, {9.5f, 11}, {9.5f, 13}, {-9.5f, 13}}, PAINT);
        b(g, -15, 2, -31, 15, 13, -28, PAINT);
        taper(g, -31, new float[][]{{-15, 2}, {15, 2}, {15, 13}, {-15, 13}}, -34, new float[][]{{-14.5f, 4}, {14.5f, 4}, {14.5f, 12}, {-14.5f, 12}}, PAINT);

        // glasshouse, buttresses, wing
        prismZ(g, -8, 2, new float[][]{{-11, 23}, {11, 23}, {10, 24}, {-10, 24}}, PAINT);
        postM(g, new float[]{11.5f, 11, 12.5f}, new float[]{10.5f, 23, 2}, 2, 1.5f, GLOSS_BLACK);
        postM(g, new float[]{12.5f, 14.5f, -18}, new float[]{10.5f, 23, -6}, 2, 2, PAINT);
        postM(g, new float[]{7, apexDeck(-30), -29.5f}, new float[]{7, 15.5f, -30.5f}, 2, 2, GLOSS_BLACK);
        prismX(g, -14, 14, new float[][]{{-29, 15.5f}, {-29, 16.1f}, {-33.5f, 16.6f}, {-33.5f, 16}}, CARBON);

        // front details: lamps in the fender noses, DRLs, badge, intake, splitter
        float[] fwd = {0, 1, 0.55f};
        for (int sd = -1; sd <= 1; sd += 2) {
            facePlate(g, LED_LAMP, 0, fwd, new float[]{sd * 10.2f, apexFender(28.3f), 28.3f}, new float[]{sd * 14, apexFender(28.3f), 28.3f},
                    new float[]{sd * 14, apexFender(29.4f), 29.4f}, new float[]{sd * 10.2f, apexFender(29.4f), 29.4f});
        }
        facePlate(g, BADGE, 0, new float[]{0, 1, 1}, new float[]{-1.2f, apexNose(28.8f), 28.8f}, new float[]{1.2f, apexNose(28.8f), 28.8f},
                new float[]{1.2f, apexNose(29.6f), 29.6f}, new float[]{-1.2f, apexNose(29.6f), 29.6f});
        zp(g, 32, 1, -10, 2.6f, 10, 4.6f, GLOSS_BLACK, 0);

        // louvres on the engine deck
        for (int i = 0; i < 5; i++) {
            float z0 = -16 - i * 2.6f, z1 = z0 - 1.2f;
            facePlate(g, GRILLE, 0, new float[]{0, 1, 0}, new float[]{-7, apexDeck(z0), z0}, new float[]{7, apexDeck(z0), z0},
                    new float[]{7, apexDeck(z1), z1}, new float[]{-7, apexDeck(z1), z1});
        }

        // rear details
        zp(g, -34, -1, -14, 9.5f, 14, 10.5f, LED_TAIL, 0);
        zp(g, -34, -1, -2.5f, 6, 2.5f, 8, PLATE, 0);

        // sides: big intakes ahead of the rear wheels, carbon sills, arch trims
        xpM(g, 15, -12.8f, 4, -10.2f, 10.5f, GRILLE, 0);

        Cab c = new Cab();
        c.z0 = -12 * U; c.z1 = 0.76f;
        c.yFloor = 0.14f; c.yBelt = 11 * U; c.w = 0.70f;
        c.yHead = 23 * U; c.hz0 = -0.50f; c.hz1 = 0.10f; c.hw = 0.62f;
        c.dashTop = 0.62f; c.cushionTop = 0.20f;
        c.seatX = new float[]{0.36f, -0.36f}; c.seatRows = new float[]{-0.25f};
        c.steerX = 0.36f; c.steerY = 0.72f; c.steerZ = 0.22f; c.tilt = 24f; c.shelf = false;
        c.accent = CARBON;
        c.seatMat = SEAT;
        cabin(g, c);

        glass(g, new float[]{-11, 11.2f, 12.3f}, new float[]{11, 11.2f, 12.3f}, new float[]{10, 23, 2.5f}, new float[]{-10, 23, 2.5f});
        glass(g, new float[]{-10, 11.2f, -8.5f}, new float[]{10, 11.2f, -8.5f}, new float[]{10, 22.8f, -8.5f}, new float[]{-10, 22.8f, -8.5f});
        glassM(g, new float[]{11.2f, 11, 12.5f}, new float[]{10.2f, 23, 2}, new float[]{10.2f, 23, -8}, new float[]{11.4f, 11, -12});
    }
}
