package com.motorworks.client;

import com.motorworks.CarType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.ArrayList;
import java.util.List;

import static com.motorworks.client.CarModels.U;
import static com.motorworks.client.CarModels.b;
import static com.motorworks.client.CarModels.bm;
import static com.motorworks.client.CarModels.facePlate;
import static com.motorworks.client.CarModels.prismX;
import static com.motorworks.client.CarModels.taper;
import static com.motorworks.client.CarModels.xpM;
import static com.motorworks.client.CarModels.yp;
import static com.motorworks.client.CarModels.zp;
import static com.motorworks.client.CarModels.zpM;
import static com.motorworks.client.Gfx.*;

/**
 * The solid body details of the hand-built cars, drawn differently for each model year: bumpers, wheel-arch lips, a
 * shoulder line and side mouldings, sills, handles, bonnet pressings, roof fittings and tail lamps. Everything here has
 * real depth. Pixels, straight edges only.
 */
@Environment(EnvType.CLIENT)
final class Dress {
    private Dress() {
    }

    /** The measurements of one body (pixels). */
    static final class Shape {
        float hw = 15, sill = 3, belt = 15, top = 12, half = 7, cut = 2.5f, front = 21, rear = -21;
        /** Nose: where it starts tapering, its face, and the face's half width and bottom; the same for the tail. */
        float nb = 30, nz = 33.5f, nw = 13.5f, ny = 3, tb = -30, tz = -33.5f, tw = 14, ty = 3.5f;
        /** Bonnet: back edge and height there, front edge and height there. */
        float hz0 = 14, hy0 = 15, hz1 = 30, hy1 = 14.5f;
        /** Roof: top, back and front ends, half width on top and at the gutter, gutter height. */
        float ry = 27, rz0 = -13, rz1 = 5, rw = 10.5f, re = 11.5f, rey = 25;
        /** Boot lid height and extent (0 = none). */
        float dy = 0, dz0 = 0, dz1 = 0;
        boolean truck, rails, tailgate, bare, electric, wood;
        float[][] handles = {};
        float handleY = 11.5f, capZ = Float.NaN;

        Shape axles(float f, float r) { front = f; rear = r; return this; }
        Shape nose(float b, float z, float w, float y) { nb = b; nz = z; nw = w; ny = y; return this; }
        Shape tail(float b, float z, float w, float y) { tb = b; tz = z; tw = w; ty = y; return this; }
        Shape hood(float z0, float y0, float z1, float y1) { hz0 = z0; hy0 = y0; hz1 = z1; hy1 = y1; return this; }
        Shape roof(float y, float z0, float z1, float w, float e, float ey) { ry = y; rz0 = z0; rz1 = z1; rw = w; re = e; rey = ey; return this; }
        Shape deck(float y, float z0, float z1) { dy = y; dz0 = z0; dz1 = z1; return this; }
        Shape body(float w, float s, float bl, float t, float h, float c) { hw = w; sill = s; belt = bl; top = t; half = h; cut = c; return this; }
        Shape handles(float y, float[]... z) { handleY = y; handles = z; return this; }
        Shape cap(CarType t) { float[] c = t.fuelCap(); capZ = c[2] * 16f; return this; }
    }

    private static Shape truckShape() {
        Shape s = new Shape().body(16, 6, 20, 15, 9, 3).axles(23, -22).nose(34, 36.5f, 15.5f, 6).hood(13, 19, 34, 18.5f)
                .roof(30, -35, 6, 12, 13, 28);
        s.truck = true;
        return s;
    }

    private static final java.util.Map<String, Shape> SHAPES = new java.util.HashMap<>();

    static Shape of(CarType t) {
        return SHAPES.computeIfAbsent(t.id, k -> make(t));
    }

    private static Shape make(CarType t) {
        Shape s;
        switch (t.id) {
            case "sedan", "taxi", "police" -> {
                s = new Shape().deck(16, -30, -22).handles(11.5f, new float[]{-1, 1.5f}, new float[]{-12, -9.5f});
                s.bare = !t.id.equals("sedan");
            }
            case "hatchback" -> {
                s = new Shape().axles(21, -15).tail(-24, -27, 14, 3.5f).roof(27, -21, 5, 10.5f, 11.5f, 25)
                        .handles(11.5f, new float[]{-1, 1.5f}, new float[]{-7, -4.7f});
                s.tailgate = true;
            }
            case "wagon" -> {
                s = new Shape().roof(27, -27, 5, 10.5f, 11.5f, 25).handles(11.5f, new float[]{-1, 1.5f}, new float[]{-11, -8.5f});
                s.rails = s.tailgate = s.wood = true;
            }
            case "coupe" -> s = new Shape().roof(24.5f, -11, 4, 10.5f, 11.5f, 23).deck(15.5f, -30, -20).handles(11.5f, new float[]{-8, -5.5f});
            case "sports" -> s = new Shape().body(15, 2, 14, 12, 7, 2).axles(20, -19.5f).nose(29, 33, 14, 2).tail(-28.5f, -34, 14.5f, 3)
                    .hood(13, 14, 29, 12.5f).roof(24, -10, 1, 10, 11, 23).handles(11.4f, new float[]{-8.5f, -6.3f});
            case "arc" -> {
                s = new Shape().body(15, 3, 14, 12, 7, 2.5f).axles(20, -20).nose(28, 32, 14, 4).tail(-29, -32, 14.5f, 4)
                        .hood(13, 14, 28, 12.5f).roof(26.5f, -9, 4, 10, 11, 25).handles(11, new float[]{4, 6}, new float[]{-7, -5});
                s.electric = true;
            }
            case "apex" -> s = new Shape().body(15, 2, 11, 12.5f, 7, 2).axles(20, -21).nose(28, 32, 14, 2).tail(-31, -34, 14.5f, 4)
                    .hood(12, 12, 28, 9.8f).roof(24, -8, 2, 10, 11, 23).handles(8.6f, new float[]{5, 7});
            case "pickup" -> s = truckShape().tail(-37, -38, 16, 6).roof(30, -9, 6, 12, 13, 28).handles(16.5f, new float[]{-7.2f, -4.7f});
            case "suv" -> {
                s = truckShape().tail(-34, -35, 16, 6).handles(16.5f, new float[]{2, 4.5f}, new float[]{-9.8f, -7.3f});
                s.rails = s.tailgate = true;
            }
            case "van" -> s = truckShape().tail(-37, -38, 16, 6).roof(35, -38, -2, 11, 13, 28).handles(16.5f, new float[]{1.5f, 4}, new float[]{-4.5f, -2});
            case "minivan" -> {
                s = truckShape().tail(-37, -38, 16, 6).roof(30, -38, 6, 12, 13, 28).handles(16.5f, new float[]{1.5f, 4}, new float[]{-4.5f, -2});
                s.rails = s.tailgate = true;
            }
            case "offroader" -> {
                s = truckShape().tail(-33, -34, 16, 6).handles(16.5f, new float[]{-4, -1.5f});
                s.ry = 0;
            }
            default -> {
                return null;
            }
        }
        return s.cap(t);
    }

    // ------------------------------------------------------------------ side pieces that follow the doors

    /** While a door leaf is being drawn: its side and extent, so it carries its own share of the mouldings. */
    private static float leafSide, leafA, leafB;

    /** The stretches of z0..z1 on side s to draw: not across an open doorway, or (on a door) only what's on that door. */
    private static List<float[]> runs(Gfx g, float s, float z0, float z1) {
        List<float[]> out = new ArrayList<>();
        if (leafSide != 0) {
            if (s == leafSide && Math.min(z1, leafB) - Math.max(z0, leafA) > 0.05f) {
                out.add(new float[]{Math.max(z0, leafA), Math.min(z1, leafB)});
            }
            return out;
        }
        out.add(new float[]{z0, z1});
        for (float[] c : g.cuts) {
            if (c[0] == s && c.length <= 7) {
                minus(out, c[3] * 16f, c[4] * 16f);
            }
        }
        return out;
    }

    private static void minus(List<float[]> list, float a, float c) {
        for (int i = list.size() - 1; i >= 0; i--) {
            float[] r = list.get(i);
            if (r[1] <= a || r[0] >= c) {
                continue;
            }
            list.remove(i);
            if (r[0] < a - 0.05f) {
                list.add(new float[]{r[0], a});
            }
            if (r[1] > c + 0.05f) {
                list.add(new float[]{c, r[1]});
            }
        }
    }

    /** A bar along both sides: x is measured out from the body, the section given as {out, y} corners. */
    private static void along(Gfx g, Shape p, float z0, float z1, int m, boolean clearCap, float[]... sec) {
        for (int s = 1; s >= -1; s -= 2) {
            List<float[]> runs = runs(g, s, z0, z1);
            if (clearCap && s < 0 && !Float.isNaN(p.capZ)) {
                minus(runs, p.capZ - 1.8f, p.capZ + 1.8f);
            }
            float[][] q = new float[4][];
            for (int i = 0; i < 4; i++) {
                q[i] = new float[]{s * (p.hw + sec[i][0]), sec[i][1]};
            }
            for (float[] r : runs) {
                taper(g, r[0], q, r[1], q, m);
            }
        }
    }

    private static void rail(Gfx g, Shape p, float z0, float z1, float y0, float y1, float out, int m, boolean clearCap) {
        along(g, p, z0, z1, m, clearCap, new float[]{-0.4f + out * 0.2f, y0}, new float[]{out, y0}, new float[]{out, y1}, new float[]{-0.4f + out * 0.2f, y1});
    }

    /** A bar with a sloped top and bottom, so it reads as a pressing rather than something stuck on. */
    private static void crease(Gfx g, Shape p, float z0, float z1, float y0, float y1, float out, int m, boolean clearCap) {
        float h = y1 - y0;
        along(g, p, z0, z1, m, clearCap, new float[]{-0.02f, y0}, new float[]{out, y0 + h * 0.55f}, new float[]{out, y0 + h * 0.72f}, new float[]{-0.02f, y1});
    }

    /** The lip round a wheel arch, standing out from the body: out and thick in pixels. */
    private static void lip(Gfx g, Shape p, float zc, float out, float t, int m) {
        float x0 = p.hw - 0.05f, x1 = p.hw + out, k = 0.4142f * t, c = p.cut, h = p.half, y = p.top;
        for (int e = -1; e <= 1; e += 2) {
            float zo = zc + e * h;
            CarModels.prismXM(g, x0, x1, new float[][]{{zo + e * t, p.sill - 0.2f}, {zo, p.sill - 0.2f}, {zo, y - c}, {zo + e * t, y - c + k}}, m);
            CarModels.prismXM(g, x0, x1, new float[][]{{zo, y - c}, {zo + e * t, y - c + k}, {zo - e * (c - k), y + t}, {zo - e * c, y}}, m);
        }
        CarModels.prismXM(g, x0, x1, new float[][]{{zc - h + c, y}, {zc - h + c - k, y + t}, {zc + h - c + k, y + t}, {zc + h - c, y}}, m);
    }

    // ------------------------------------------------------------------ the flanks

    static void flanks(Gfx g, CarType type) {
        Shape p = of(type);
        int era = g.era();
        float lipOut = p.truck ? era == 3 ? 0.5f : 0.9f : era == 3 ? 0.35f : era == 0 ? 0.6f : era == 1 ? 0.45f : 0.65f;
        float lipT = p.truck ? era == 3 ? 0.9f : 1.6f : era == 3 ? 0.7f : era == 0 ? 1.4f : 1.2f;
        int lipM = type == CarType.APEX ? CARBON : era == 3 ? CHROME : p.truck ? GLOSS_BLACK : PAINT;
        lip(g, p, p.front, lipOut, lipT, lipM);
        lip(g, p, p.rear, lipOut, lipT, lipM);
        moulds(g, type, p, era);
        // sills (below the doors, so they stay put)
        float a = p.rear + p.half + 0.2f, c = p.front - p.half - 0.2f, y = p.sill;
        switch (era) {
            case 3 -> bm(g, p.hw - 0.3f, y - 0.1f, a, p.hw + 0.3f, y + 0.8f, c, CHROME);
            case 0 -> bm(g, p.hw - 0.3f, y - 0.1f, a, p.hw + 0.35f, y + 1.1f, c, GLOSS_BLACK);
            case 1 -> bm(g, p.hw - 0.3f, y - 0.3f, a, p.hw + 0.5f, y + 1.1f, c, PAINT);
            default -> bm(g, p.hw - 0.3f, y - 0.4f, a, p.hw + 0.8f, y + 0.8f, c, type == CarType.APEX || type == CarType.SPORTS ? CARBON : GLOSS_BLACK);
        }
        // side markers on the corners
        if (type != CarType.APEX) {
            float my = p.truck ? 12.4f : 8.8f;
            bm(g, p.hw - 0.2f, my, p.nb - 1.9f, p.hw + 0.18f, my + 0.9f, p.nb - 0.3f, AMBER);
            bm(g, p.hw - 0.2f, my, p.tb + 0.3f, p.hw + 0.18f, my + 0.9f, p.tb + 1.9f, era == 2 ? TAILLIGHT : RED_LENS);
        }
    }

    private static void moulds(Gfx g, CarType type, Shape p, int era) {
        float zr = p.tb + 0.1f, zf = p.nb - 0.1f, y = p.top;
        int body = PAINT;
        // the shoulder line, over both arches
        if (type != CarType.APEX) {
            float yc = p.truck ? y + 2.3f : y + 1.1f, hi = Math.min(p.hy1 - 0.1f, yc + (p.truck ? 1.7f : 1.5f));
            boolean two = type == CarType.POLICE;                               // white doors keep a white shoulder
            float dz0 = -13, dz1 = 13;
            if (two) {
                crease(g, p, zr, dz0, yc, hi, 0.5f, body, true);
                crease(g, p, dz0, dz1, yc, hi, 0.5f, WHITE, false);
                crease(g, p, dz1, zf, yc, hi, 0.5f, body, false);
            } else {
                crease(g, p, zr, zf, yc, hi, era == 2 ? 0.7f : 0.5f, body, true);
            }
        }
        float a = p.rear + p.half + 1.6f, c = p.front - p.half - 1.6f, m = p.truck ? 11.3f : 7.6f;
        if (p.wood) {                                                           // framed wood panels
            rail(g, p, a, c, 10.7f, 11.2f, 0.4f, CHROME, false);
            rail(g, p, a, c, 5.1f, 5.6f, 0.4f, CHROME, false);
        } else if (!p.bare && type != CarType.APEX) {
            switch (era) {
                case 3 -> rail(g, p, a, c, m + 0.9f, m + 1.6f, 0.4f, CHROME, false);
                case 0 -> {
                    rail(g, p, a, c, m, m + 1.6f, 0.5f, GLOSS_BLACK, false);
                    rail(g, p, a + 0.3f, c - 0.3f, m + 0.6f, m + 0.95f, 0.7f, SILVER, false);
                }
                case 1 -> crease(g, p, a, c, m - 0.2f, m + 1.5f, 0.55f, body, false);
                default -> along(g, p, a, c, body, false, new float[]{-0.02f, p.sill + 2f}, new float[]{0.7f, p.sill + 2.6f},
                        new float[]{0.55f, p.sill + 3.4f}, new float[]{-0.02f, m + 1f});
            }
        }
        // handles
        for (float[] h : p.handles) {
            float hy = p.handleY;
            switch (era) {
                case 3 -> rail(g, p, h[0], h[1], hy, hy + 0.6f, 0.85f, CHROME, false);
                case 0 -> {
                    rail(g, p, h[0], h[1], hy - 0.2f, hy + 0.8f, 0.12f, PAINT_DARK, false);
                    rail(g, p, h[0] + 0.2f, h[1] - 0.2f, hy + 0.3f, hy + 0.7f, 0.5f, GLOSS_BLACK, false);
                }
                case 1 -> {
                    rail(g, p, h[0] + 0.3f, h[1] - 0.3f, hy - 0.3f, hy + 0.8f, 0.12f, PAINT_DARK, false);
                    rail(g, p, h[0], h[1], hy + 0.1f, hy + 0.6f, 0.75f, body, false);
                }
                default -> {
                    rail(g, p, h[0] - 0.1f, h[1] + 0.1f, hy - 0.1f, hy + 0.6f, 0.1f, PAINT_DARK, false);
                    rail(g, p, h[0], h[1], hy, hy + 0.5f, 0.3f, type == CarType.ARC ? GLOSS_BLACK : body, false);
                }
            }
        }
    }

    /** The mouldings and handle on one door while it's swung open. Returns false if this car isn't dressed here. */
    static boolean leaf(Gfx g, CarType type, CarType.Door d, float s) {
        if (type.design != null) {
            return false;
        }
        Shape p = of(type);
        if (p == null) {
            return false;
        }
        leafSide = s;
        leafA = d.zr * 16f + 0.02f;
        leafB = d.zf * 16f - 0.02f;
        moulds(g, type, p, g.era());
        leafSide = 0;
        return true;
    }

    // ------------------------------------------------------------------ bumpers

    static void frontBumper(Gfx g, CarType type) {
        Shape p = of(type);
        if (p.truck) {
            truckBumper(g, p.nz, 1, g.era());
        } else {
            carBumper(g, p, p.nz, p.nb, p.nw, p.ny, 1, g.era(), type);
        }
    }

    static void rearBumper(Gfx g, CarType type) {
        Shape p = of(type);
        if (p.truck) {
            truckBumper(g, p.tz, -1, g.era());
        } else {
            carBumper(g, p, p.tz, p.tb, p.tw, p.ty, -1, g.era(), type);
        }
    }

    private static void bz(Gfx g, float z, int dir, float x0, float y0, float x1, float y1, float dep, int m) {
        b(g, x0, y0, Math.min(z, z + dir * dep), x1, y1, Math.max(z, z + dir * dep), m);
    }

    private static void taperZ(Gfx g, float z, int dir, float dep, float w0, float w1, float y0, float y1, float in, int m) {
        taper(g, z, new float[][]{{-w0, y0}, {w0, y0}, {w0, y1}, {-w0, y1}}, z + dir * dep, new float[][]{{-w1, y0 + in}, {w1, y0 + in}, {w1, y1 - in}, {-w1, y1 - in}}, m);
    }

    /** The ends of a bumper, carried round the corner and along to the wheel arch. */
    private static void wrap(Gfx g, Shape p, float z, float zb, float w, int dir, float y0, float y1, float dep, float out, int m) {
        float back = zb - dir * 1.6f;
        for (int s = 1; s >= -1; s -= 2) {
            float[][] a = {{s * (p.hw - 0.8f), y0}, {s * (p.hw + out), y0}, {s * (p.hw + out), y1}, {s * (p.hw - 0.8f), y1}};
            float[][] c = {{s * (w - 1.2f), y0}, {s * (w + 0.35f), y0}, {s * (w + 0.35f), y1}, {s * (w - 1.2f), y1}};
            taper(g, back, a, zb, a, m);
            taper(g, zb, a, z + dir * dep, c, m);
        }
    }

    private static void carBumper(Gfx g, Shape p, float z, float zb, float w, float y, int dir, int era, CarType type) {
        boolean front = dir > 0;
        float pz, py;
        switch (era) {
            case 3 -> {                                                         // a chrome blade with overriders
                bz(g, z, dir, -w + 0.4f, y + 1f, w - 0.4f, y + 2.8f, 1.5f, CHROME);
                wrap(g, p, z, zb, w, dir, y + 1f, y + 2.8f, 1.5f, 0.6f, CHROME);
                for (int s = -1; s <= 1; s += 2) {
                    bz(g, z, dir, s * 6 - 0.7f, y + 0.5f, s * 6 + 0.7f, y + 3.6f, 2.1f, CHROME);
                }
                bz(g, z, dir, -w + 0.8f, y - 0.3f, w - 0.8f, y + 0.8f, 0.5f, PAINT_DARK);
                pz = z + dir * 1.5f;
                py = y + 0.9f;
            }
            case 0 -> {                                                         // the big federal bumper: bright bar, rubber strip
                bz(g, z, dir, -w + 0.4f, y + 0.6f, w - 0.4f, y + 3.2f, 1.7f, CHROME);
                wrap(g, p, z, zb, w, dir, y + 0.6f, y + 3.2f, 1.7f, 0.75f, CHROME);
                bz(g, z, dir, -w + 0.1f, y + 1.6f, w - 0.1f, y + 2.5f, 2f, GLOSS_BLACK);
                bz(g, z, dir, -w + 0.8f, y - 0.5f, w - 0.8f, y + 0.4f, 0.7f, GLOSS_BLACK);
                pz = z + dir * 2f;
                py = y + 0.9f;
            }
            case 1 -> {                                                         // moulded, in body colour
                taperZ(g, z, dir, 1.3f, w, w - 0.8f, y - 0.4f, y + 3.1f, 0.3f, PAINT);
                wrap(g, p, z, zb, w, dir, y - 0.3f, y + 3f, 0.5f, 0.5f, PAINT);
                float f = z + dir * 1.3f;
                if (front) {
                    zp(g, f, 1, -6.4f, y + 0.4f, 6.4f, y + 2.3f, GLOSS_BLACK, 0);
                    zp(g, f, 1, -6f, y + 0.6f, 6f, y + 2.1f, GRILLE_H, 1);
                    for (int s = -1; s <= 1; s += 2) {
                        StudioModels.octZ(g, s * (w - 3.4f), y + 1.35f, 1.05f, f, 1, GLOSS_BLACK, 0);
                        StudioModels.octZ(g, s * (w - 3.4f), y + 1.35f, 0.75f, f, 1, LAMP, 1);
                    }
                } else {
                    zp(g, f, -1, -w + 2.6f, y + 0.1f, w - 2.6f, y + 1.1f, GLOSS_BLACK, 0);
                    zpM(g, f, -1, w - 4.2f, y + 1.5f, w - 1.6f, y + 2.1f, RED_LENS, 0);
                }
                pz = f;
                py = y + 0.5f;
            }
            default -> {                                                        // now: a splitter up front, a diffuser behind
                int dark = type == CarType.SPORTS || type == CarType.APEX ? CARBON : GLOSS_BLACK;
                if (front) {
                    taperZ(g, z, dir, 1.4f, w + 0.5f, w - 0.6f, y - 0.5f, y + 0.4f, 0.1f, dark);
                    for (int s = -1; s <= 1; s += 2) {                          // blades at the corners
                        taper(g, z - 0.5f, new float[][]{{s * (w - 0.5f), y - 0.1f}, {s * (w + 0.35f), y - 0.1f}, {s * (w + 0.35f), y + 4f}, {s * (w - 0.5f), y + 4f}},
                                z + 0.8f, new float[][]{{s * (w - 0.9f), y - 0.1f}, {s * (w - 0.3f), y - 0.1f}, {s * (w - 0.3f), y + 2.4f}, {s * (w - 0.9f), y + 2.4f}}, dark);
                    }
                } else {
                    taperZ(g, z, dir, 1f, w - 0.6f, w - 1.8f, y - 0.6f, y + 1.9f, 0.2f, dark);
                    for (int i = -2; i <= 2; i++) {
                        bz(g, z, dir, i * 2f - 0.2f, y - 0.9f, i * 2f + 0.2f, y + 1.2f, 1.35f, dark);
                    }
                    zpM(g, z + dir * 1f, -1, w - 4.4f, y + 1.1f, w - 2.2f, y + 1.5f, RED_LENS, 0);
                }
                pz = z;
                py = y + 1.2f;
            }
        }
        if (front && type != CarType.APEX) {
            float dz = era == 2 ? 0.35f : 0f;
            if (dz > 0) {
                bz(g, z, 1, -3f, py - 0.1f, 3f, py + 2.1f, dz, GLOSS_BLACK);
            }
            zp(g, pz + dz, 1, -2.8f, py, 2.8f, py + 2f, PLATE, 3);
        }
        if (!front && !p.electric) {                                            // tailpipes
            boolean twin = era == 2 || era == 0 && type != CarType.HATCH;
            for (int s = twin ? 1 : -1; s >= -1; s -= 2) {
                float x = s * (w - 5.2f), e = z + dir * (era == 2 ? 1.5f : 1.8f);
                bz(g, z + 2.5f, dir, x - 0.95f, y - 0.75f, x + 0.95f, y + 0.55f, z + 2.5f - e, SILVER);
                zp(g, e, -1, x - 0.65f, y - 0.5f, x + 0.65f, y + 0.3f, UNDER, 0);
            }
        }
    }

    /** Bumpers of the pickup family: half width 16.5, y 5..9. */
    static void truckBumper(Gfx g, float z, int dir, int era) {
        boolean front = dir > 0;
        float f = z + dir * 2f;
        switch (era) {
            case 3 -> {
                taperZ(g, z, dir, 2, 16.5f, 15.5f, 5, 8.8f, 0.3f, CHROME);
                for (int s = -1; s <= 1; s += 2) {
                    bz(g, z, dir, s * 7 - 0.8f, 4.4f, s * 7 + 0.8f, 9.6f, 2.6f, CHROME);
                }
            }
            case 0 -> {
                taperZ(g, z, dir, 2, 16.5f, 15.5f, 5, 8.6f, 0.2f, CHROME);
                taperZ(g, z, dir, 2.3f, 16.7f, 15.7f, 8.6f, 9.4f, 0f, GLOSS_BLACK);
                taperZ(g, z, dir, 1.4f, 15.8f, 15f, 4f, 5f, 0f, GLOSS_BLACK);
            }
            case 1 -> {
                taperZ(g, z, dir, 2, 16.5f, 15.5f, 6.4f, 9, 0.2f, PAINT);
                taperZ(g, z, dir, 1.8f, 16.4f, 15.2f, 4.4f, 6.4f, 0f, GLOSS_BLACK);
            }
            default -> {
                taperZ(g, z, dir, 2, 16.5f, 15.3f, 5, 9, 0.3f, GLOSS_BLACK);
                if (front) {
                    taperZ(g, z - 2f, dir, 3.6f, 7.5f, 6f, 3.6f, 5.1f, 0f, SILVER);                    // skid plate
                } else {
                    taperZ(g, z, dir, 1.6f, 15, 14, 4.1f, 5.1f, 0f, UNDER);
                }
                for (int s = -1; s <= 1; s += 2) {                                                     // tow hooks
                    bz(g, f, dir, s * 8.4f - 0.55f, 5.6f, s * 8.4f + 0.55f, 6.9f, 0.7f, CALIPER);
                }
            }
        }
        if (front) {
            for (int s = -1; s <= 1; s += 2) {
                float x = s * 12f;
                if (era == 1) {
                    StudioModels.octZ(g, x, 7.7f, 1f, f, 1, GLOSS_BLACK, 0);
                    StudioModels.octZ(g, x, 7.7f, 0.7f, f, 1, LAMP, 1);
                } else if (era == 2) {
                    zp(g, f, 1, x - 1.7f, 5.8f, x + 1.7f, 7.9f, UNDER, 0);
                    zp(g, f, 1, x - 1.4f, 6.1f, x + 1.4f, 6.7f, LED_LAMP, 1);
                    zp(g, f, 1, x - 1.4f, 7f, x + 1.4f, 7.6f, LED_LAMP, 1);
                }
            }
        } else {
            yp(g, era == 0 ? 9.4f : era == 3 ? 8.8f : 9f, -9, z - 1.5f, 9, z - 0.3f, TREAD, 0);                // step pad
            zpM(g, f, -1, 12.2f, 6.9f, 14.4f, 7.7f, RED_LENS, 0);
        }
    }

    // ------------------------------------------------------------------ bonnet, roof, boot

    private static float at(float z, float z0, float y0, float z1, float y1) {
        return y0 + (y1 - y0) * (z - z0) / (z1 - z0);
    }

    private static float hoodY(Shape p, float z) {
        return at(z, p.hz0, p.hy0, p.hz1, p.hy1);
    }

    /** A raised pressing on the bonnet: half widths at the back and front, x centre at each, and how high it stands. */
    private static void press(Gfx g, Shape p, float z0, float z1, float x0, float w0, float x1, float w1, float h0, float h1, int m) {
        float a = hoodY(p, z0), c = hoodY(p, z1), k = 0.55f;
        taper(g, z0, new float[][]{{x0 - w0, a - 0.05f}, {x0 + w0, a - 0.05f}, {x0 + w0 - Math.min(k, w0 * 0.6f), a + h0}, {x0 - w0 + Math.min(k, w0 * 0.6f), a + h0}},
                z1, new float[][]{{x1 - w1, c - 0.05f}, {x1 + w1, c - 0.05f}, {x1 + w1 - Math.min(k, w1 * 0.6f), c + h1}, {x1 - w1 + Math.min(k, w1 * 0.6f), c + h1}}, m);
    }

    private static void hoodPlate(Gfx g, Shape p, int m, int layer, float lift, float xa, float xb, float za, float zb) {
        facePlate(g, m, layer, new float[]{0, 1, 0}, new float[]{xa, hoodY(p, za) + lift, za}, new float[]{xb, hoodY(p, za) + lift, za},
                new float[]{xb, hoodY(p, zb) + lift, zb}, new float[]{xa, hoodY(p, zb) + lift, zb});
    }

    static void hood(Gfx g, CarType type) {
        Shape p = of(type);
        int era = g.era();
        float z0 = p.hz0 + 1.2f, z1 = p.hz1 - 0.3f, e = p.hw - 2.1f;
        for (int s = -1; s <= 1; s += 2) {                                     // shut lines, and the leading edge
            hoodPlate(g, p, PAINT_DARK, 0, 0, s * e - 0.13f, s * e + 0.13f, z0, z1);
        }
        hoodPlate(g, p, PAINT_DARK, 1, 0, -e, e, z1 - 0.26f, z1);
        if (era == 3 || era == 0) {                                             // fender tops stand proud, like the period
            for (int s = -1; s <= 1; s += 2) {
                press(g, p, p.hz0 + 0.02f, p.hz1, s * (p.hw - 0.9f), 0.9f, s * (p.hw - 0.9f), 0.9f, 0.5f, 0.5f, PAINT);
            }
        }
        if (!p.truck) {
            switch (era) {
                case 3 -> {
                    press(g, p, z0, z1 - 0.5f, 0, 1.6f, 0, 1.2f, 0.7f, 0.7f, PAINT);
                    hoodPlate(g, p, CHROME, 0, 0.7f, -0.35f, 0.35f, z0 + 0.5f, z1 - 0.8f);
                }
                case 0 -> {
                    press(g, p, z0 + 1, z1 - 1, 0, 7.5f, 0, 6.5f, 0.45f, 0.45f, PAINT);
                    for (int i = 0; i < 3; i++) {
                        hoodPlate(g, p, GLOSS_BLACK, 0, 0.45f, -5, 5, z0 + 1.8f + i * 1.1f, z0 + 2.4f + i * 1.1f);
                    }
                }
                case 1 -> press(g, p, z0, z1 - 1.5f, 0, 8.5f, 0, 4.5f, 0.7f, 0.15f, PAINT);
                default -> {
                    for (int s = -1; s <= 1; s += 2) {
                        press(g, p, z0, z1 - 0.6f, s * 9.2f, 1.3f, s * 6f, 0.8f, 0.8f, 0.35f, PAINT);
                    }
                }
            }
        } else if (era == 2) {
            for (int s = -1; s <= 1; s += 2) {                                 // heat vents either side of the bulge
                hoodPlate(g, p, GLOSS_BLACK, 0, 0, s * 9.4f - 1.4f, s * 9.4f + 1.4f, 18, 24);
                hoodPlate(g, p, GRILLE, 1, 0, s * 9.4f - 1.1f, s * 9.4f + 1.1f, 18.4f, 23.6f);
            }
        }
        CarModels.wipers(g, (p.hz0 + 0.7f) * U, (p.hy0 + 0.45f) * U, 0.42f);
    }

    static void roof(Gfx g, CarType type) {
        Shape p = of(type);
        int era = g.era();
        if (p.ry == 0) {
            return;
        }
        boolean van = type == CarType.VAN;
        if (!van && type != CarType.ARC) {                                      // gutters
            int m = era == 3 ? CHROME : era == 0 ? GLOSS_BLACK : PAINT_DARK;
            for (int s = 1; s >= -1; s -= 2) {
                b(g, Math.min(s * (p.re - 0.3f), s * (p.re + 0.35f)), p.rey + 0.02f, p.rz0 + 0.3f, Math.max(s * (p.re - 0.3f), s * (p.re + 0.35f)), p.rey + 0.42f, p.rz1 - 0.2f, m);
            }
        }
        if (p.bare) {
            return;                                                             // the taxi sign and light bar go here
        }
        if (van) {
            for (int i = 0; i < 5; i++) {                                       // ribs across the high roof
                b(g, -10.4f, p.ry - 0.05f, -35 + i * 7, 10.4f, p.ry + 0.4f, -33.6f + i * 7, PAINT);
            }
            return;
        }
        float w = p.rw - (p.rails ? 2.4f : 1.4f), len = p.rz1 - p.rz0;
        if (type == CarType.PICKUP) {
            for (int s = -1; s <= 1; s++) {
                b(g, s * 5 - 0.7f, p.ry - 0.05f, p.rz0 + 1, s * 5 + 0.7f, p.ry + 0.35f, p.rz1 - 3, PAINT);
            }
        } else if (era == 2 && type != CarType.ARC) {
            yp(g, p.ry, -w, p.rz0 + len * 0.12f, w, p.rz1 - 1f, GLOSS_BLACK, 0);                               // panoramic glass
            b(g, -w, p.ry - 0.05f, p.rz0 + len * 0.52f, w, p.ry + 0.2f, p.rz0 + len * 0.52f + 1f, PAINT);
        } else if (era == 0 || era == 1) {
            float sz1 = p.rz1 - 1.6f, sz0 = Math.max(p.rz0 + 3, sz1 - 7.5f);                                   // sunroof
            b(g, -6.4f, p.ry - 0.05f, sz0, 6.4f, p.ry + 0.25f, sz1, PAINT_DARK);
            yp(g, p.ry + 0.25f, -5.9f, sz0 + 0.5f, 5.9f, sz1 - 0.5f, GLOSS_BLACK, 0);
        }
        if (era == 1 || era == 2) {                                             // shark-fin aerial
            prismX(g, -0.35f, 0.35f, new float[][]{{p.rz0 + 1.2f, p.ry - 0.05f}, {p.rz0 + 1.2f, p.ry + 1.2f}, {p.rz0 + 1.9f, p.ry + 1.2f}, {p.rz0 + 3.4f, p.ry - 0.05f}}, era == 2 ? GLOSS_BLACK : PAINT);
        }
        if (p.rails) {
            int m = era == 2 ? GLOSS_BLACK : era == 3 ? CHROME : SILVER;
            float x = p.rw - 1.6f, a = p.rz0 + 2.5f, c = p.rz1 - 3;
            bm(g, x, p.ry + 0.7f, a, x + 0.9f, p.ry + 1.4f, c, m);
            for (float z : new float[]{a, (a + c) / 2 - 0.6f, c - 1.2f}) {
                bm(g, x + 0.05f, p.ry - 0.05f, z, x + 0.85f, p.ry + 0.75f, z + 1.2f, m);
            }
            if (era == 0 || era == 3) {
                for (float z : new float[]{a + len * 0.2f, a + len * 0.55f}) {
                    b(g, -x, p.ry + 0.8f, z, x, p.ry + 1.3f, z + 0.9f, m);
                }
            }
        }
        if (p.tailgate && era != 3) {                                           // spoiler over the back window, with the high brake lamp
            float z = p.rz0, sw = p.rw - 0.2f, d = era == 0 ? 1.6f : 2.6f;
            taper(g, z + 0.6f, new float[][]{{-sw, p.ry - 1.4f}, {sw, p.ry - 1.4f}, {sw, p.ry + 0.15f}, {-sw, p.ry + 0.15f}},
                    z - d, new float[][]{{-sw + 0.5f, p.ry - 0.9f}, {sw - 0.5f, p.ry - 0.9f}, {sw - 0.5f, p.ry - 0.1f}, {-sw + 0.5f, p.ry - 0.1f}}, era == 0 ? GLOSS_BLACK : PAINT);
            zp(g, z - d, -1, -3, p.ry - 0.7f, 3, p.ry - 0.3f, RED_LENS, 0);
        }
    }

    static void deck(Gfx g, CarType type) {
        Shape p = of(type);
        int era = g.era();
        if (p.dy == 0) {
            return;
        }
        float e = p.hw - 2.1f;
        for (int s = -1; s <= 1; s += 2) {
            yp(g, p.dy, s * e - 0.13f, p.dz0 + 0.2f, s * e + 0.13f, p.dz1, PAINT_DARK, 0);
        }
        if (era == 3) {
            for (int s = -1; s <= 1; s += 2) {                                 // rear wings a touch higher than the lid
                b(g, Math.min(s * (p.hw - 1.7f), s * p.hw), p.dy - 0.05f, p.dz0, Math.max(s * (p.hw - 1.7f), s * p.hw), p.dy + 0.5f, p.dz1 + 4, PAINT);
            }
            b(g, -0.8f, p.dy - 0.05f, p.dz0 + 0.3f, 0.8f, p.dy + 0.45f, p.dz1, PAINT);
        } else {                                                                // a lip on the boot lid, taller as the years go by
            float h = era == 0 ? 0.7f : era == 1 ? 0.8f : 1.3f;
            prismX(g, -e + 0.6f, e - 0.6f, new float[][]{{p.dz0 + 3, p.dy - 0.05f}, {p.dz0 - 0.4f, p.dy + h}, {p.dz0 - 0.9f, p.dy + h - 0.3f}, {p.dz0 - 0.1f, p.dy - 0.05f}},
                    era == 0 ? GLOSS_BLACK : PAINT);
        }
    }

    // ------------------------------------------------------------------ lamps

    /** A raised frame round a rectangle on a front or rear face: t wide, dep proud. */
    static void frame(Gfx g, float z, int dir, float x0, float y0, float x1, float y1, float t, float dep, int m) {
        bz(g, z, dir, x0, y0, x1, y0 + t, dep, m);
        bz(g, z, dir, x0, y1 - t, x1, y1, dep, m);
        bz(g, z, dir, x0, y0 + t, x0 + t, y1 - t, dep, m);
        bz(g, z, dir, x1 - t, y0 + t, x1, y1 - t, dep, m);
    }

    static void frameM(Gfx g, float z, int dir, float x0, float y0, float x1, float y1, float t, float dep, int m) {
        frame(g, z, dir, x0, y0, x1, y1, t, dep, m);
        frame(g, z, dir, -x1, y0, -x0, y1, t, dep, m);
    }

    /** Upright tail lamps for estates, hatchbacks and trucks: x0..x1, y0..y1 on a rear face, redrawn for each model year. */
    static void uprightTails(Gfx g, float z, float x0, float y0, float x1, float y1) {
        float w = x1 - x0, h = y1 - y0;
        switch (g.era()) {
            case 3 -> {
                frameM(g, z, -1, x0, y0, x1, y1, 0.3f, 0.5f, CHROME);
                zpM(g, z, -1, x0 + 0.3f, y0 + h * 0.52f, x1 - 0.3f, y1 - 0.3f, TAIL, 0);
                zpM(g, z, -1, x0 + 0.3f, y0 + h * 0.27f, x1 - 0.3f, y0 + h * 0.48f, REVERSE, 0);
                zpM(g, z, -1, x0 + 0.3f, y0 + 0.3f, x1 - 0.3f, y0 + h * 0.23f, TAIL, 0);
            }
            case 0 -> {
                frameM(g, z, -1, x0, y0, x1, y1, 0.25f, 0.4f, GLOSS_BLACK);
                zpM(g, z, -1, x0 + 0.25f, y0 + h * 0.62f, x1 - 0.25f, y1 - 0.25f, AMBER, 0);
                zpM(g, z, -1, x0 + 0.25f, y0 + h * 0.25f, x1 - 0.25f, y0 + h * 0.6f, TAIL, 0);
                zpM(g, z, -1, x0 + 0.25f, y0 + 0.25f, x1 - 0.25f, y0 + h * 0.23f, REVERSE, 0);
            }
            case 1 -> {
                bz(g, z, -1, x0, y0, x1, y1, 0.45f, TAIL_DARK);
                bz(g, z, -1, -x1, y0, -x0, y1, 0.45f, TAIL_DARK);
                float r = Math.min(w / 2f - 0.15f, h / 5f), f = z - 0.45f;
                for (int s = 1; s >= -1; s -= 2) {
                    float x = s * (x0 + x1) / 2f;
                    StudioModels.octZ(g, x, y1 - r - 0.25f, r, f, -1, TAIL, 0);
                    StudioModels.octZ(g, x, y1 - 3 * r - 0.45f, r, f, -1, TAIL, 0);
                }
                zpM(g, f, -1, x0 + 0.3f, y0 + 0.25f, x1 - 0.3f, y0 + Math.max(0.6f, h - 4 * r - 0.6f), REVERSE, 0);
            }
            default -> {
                bz(g, z, -1, x0, y0, x1, y1, 0.45f, GLOSS_BLACK);
                bz(g, z, -1, -x1, y0, -x0, y1, 0.45f, GLOSS_BLACK);
                float f = z - 0.45f, t = w < 3 ? w * 0.4f : 0.6f;
                zpM(g, f, -1, x1 - t - 0.15f, y0 + 0.2f, x1 - 0.15f, y1 - 0.2f, TAIL, 0);
                zpM(g, f, -1, x0 + 0.2f, y1 - 0.9f, x1 - t - 0.15f, y1 - 0.2f, TAIL, 0);
                zpM(g, f, -1, x0 + 0.2f, y0 + 0.2f, x1 - t - 0.15f, y0 + 0.9f, TAIL, 0);
                zpM(g, f, -1, x0 + 0.3f, y0 + h * 0.4f, x1 - t - 0.4f, y0 + h * 0.62f, REVERSE, 0);
            }
        }
    }

    /** A number plate in a shallow recess with a lamp over it. */
    static void rearPlate(Gfx g, float z, float x, float y, float w) {
        frame(g, z, -1, x - w - 0.5f, y - 0.4f, x + w + 0.5f, y + 2.9f, 0.4f, 0.4f, PAINT);
        zp(g, z, -1, x - w - 0.1f, y, x + w + 0.1f, y + 2.5f, GLOSS_BLACK, 0);
        zp(g, z, -1, x - w, y + 0.1f, x + w, y + 2.3f, PLATE, 1);
    }

    /** Bonnet, roof, boot, flanks and both bumpers: everything that goes on after the bare body. */
    static void all(Gfx g, CarType type) {
        if (of(type).nz != 0) {
            hood(g, type);
        }
        roof(g, type);
        deck(g, type);
        flanks(g, type);
        if (!of(type).truck) {
            frontBumper(g, type);                                                // (trucks' come with their nose)
        }
        rearBumper(g, type);
    }
}
