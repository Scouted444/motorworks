package com.motorworks.client;

import static com.motorworks.client.CarModels.*;
import static com.motorworks.client.Gfx.*;

import com.motorworks.Design;
import com.motorworks.Design.Rear;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/**
 * Builds the showroom cars from their {@link Design}: the same flat, straight-edged solids as the hand-built models,
 * arranged by each car's own proportions, with the face, tail, wheels and trim its brand was fitting that year.
 *
 * Everything is in pixels. The nose and tail are drawn through {@link Surf}, which lays plates on the upright face and
 * carries them on up the slope behind it, so any lamp or grille fits any shape of nose.
 */
final class StudioModels {
    private StudioModels() {
    }

    // ===================================================================== wheels and controls

    static float[] wheelSpec(Design d) {
        float hub = d.vintage ? 13.6f : d.hw - d.ww / 2f - 0.15f + (d.flare > 0 ? d.flare * 0.5f : 0f);
        return new float[]{d.wr * U, d.ww * U, hub * U, d.fA * U, d.rA * U, 0, 0, d.is2("super") || d.is2("muscle") ? CALIPER : UNDER};
    }

    static float[] controls(Design d) {
        float row = d.rows[0] * U, cush = (float) d.cushion;
        return new float[]{d.seatX, cush + 0.65f, row + 0.36f, 28f, (float) d.floor + 0.41f, row + 14.8f * U - 0.54f};
    }

    static void wheels(Gfx g, Design d, int fitted, float steer, float spin) {
        float[] w = wheelSpec(d);
        MatrixStack ms = g.stack();
        g.setSeventies(false, d.whitewalls);
        int design = fitted >= 0 ? fitted : d.wheel;
        int rim = d.decade <= Design.E60 ? (design == 0 || design == 13 ? PAINT : SILVER) : d.blackTrim || d.decade == Design.FUTURE ? GRILLE
                : d.segment.equals("offroad") && design == 0 ? WHITE : SILVER;
        for (int k = 0; k < 4; k++) {
            int side = (k & 1) == 0 ? 1 : -1;
            boolean front = k < 2;
            ms.push();
            float r = w[0];
            ms.translate(side * w[2], r, front ? w[3] : w[4]);
            if (front && steer != 0f) {
                ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(steer));
            }
            if (w[7] == CALIPER) {
                g.caliper(side, r, w[1], CALIPER);
            }
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(spin));
            g.wheel(side, r, w[1], design, rim);
            ms.pop();
        }
    }

    // ===================================================================== a face to draw on

    /** The front or back end: an upright face from y0 to y1 at z, then a slope back to (zb, yb). x runs in pixels at the face. */
    private static final class Surf {
        final Gfx g;
        final float z, zb, hw, hwb, y0, y1, yb, F, S;
        final int dir;

        Surf(Gfx g, float z, float zb, float hw, float hwb, float y0, float y1, float yb) {
            this.g = g;
            this.z = z;
            this.zb = zb;
            this.hw = hw;
            this.hwb = hwb;
            this.y0 = y0;
            this.y1 = y1;
            this.yb = yb;
            this.dir = z > zb ? 1 : -1;
            this.F = y1 - y0;
            this.S = F + (float) Math.hypot(yb - y1, zb - z);
        }

        float[] at(float x, float s) {
            if (s <= F) {
                return new float[]{x, y0 + s, z};
            }
            float t = Math.min(1f, (s - F) / Math.max(0.001f, S - F));
            return new float[]{x * (1 + (hwb / hw - 1) * t), y1 + (yb - y1) * t, z + (zb - z) * t};
        }

        void quad(int mat, int layer, float xa, float sa, float xb, float sb, float xc, float sc, float xd, float sd) {
            facePlate(g, mat, layer, new float[]{0, Math.min(sa, Math.min(sb, sc)) >= F - 0.01f ? 1 : 0.02f, dir}, at(xa, sa), at(xb, sb), at(xc, sc), at(xd, sd));
        }

        /** A rectangle x0..x1, s0..s1, folded over the edge if it crosses it. */
        void rect(int mat, int layer, float x0, float s0, float x1, float s1) {
            if (s1 - s0 < 0.02f || x1 - x0 < 0.02f) {
                return;
            }
            if (s0 < F - 0.05f && s1 > F + 0.05f) {
                quad(mat, layer, x0, s0, x1, s0, x1, F, x0, F);
                quad(mat, layer, x0, F + 0.001f, x1, F + 0.001f, x1, s1, x0, s1);
            } else {
                quad(mat, layer, x0, s0, x1, s0, x1, s1, x0, s1);
            }
        }

        void rectM(int mat, int layer, float x0, float s0, float x1, float s1) {
            rect(mat, layer, x0, s0, x1, s1);
            rect(mat, layer, -x1, s0, -x0, s1);
        }

        void quadM(int mat, int layer, float xa, float sa, float xb, float sb, float xc, float sc, float xd, float sd) {
            quad(mat, layer, xa, sa, xb, sb, xc, sc, xd, sd);
            quad(mat, layer, -xa, sa, -xb, sb, -xc, sc, -xd, sd);
        }

        /** A "round" lamp: an octagon. */
        void oct(int mat, int layer, float x, float s, float r) {
            float k = r * 0.4142f;
            if (s < F) {
                s = Math.min(s, F - r);
            }
            quad(mat, layer, x - r, s - k, x + r, s - k, x + r, s + k, x - r, s + k);
            quad(mat, layer, x - k, s - r, x + k, s - r, x + r, s - k, x - r, s - k);
            quad(mat, layer, x - r, s + k, x + r, s + k, x + k, s + r, x - k, s + r);
        }

        void octM(int mat, int layer, float x, float s, float r) {
            oct(mat, layer, x, s, r);
            oct(mat, layer, -x, s, r);
        }

        void frame(int mat, int fill, int layer, float x0, float s0, float x1, float s1, float t) {
            rect(mat, layer, x0, s0, x1, s1);
            rect(fill, layer + 1, x0 + t, s0 + t, x1 - t, s1 - t);
        }

        void frameM(int mat, int fill, int layer, float x0, float s0, float x1, float s1, float t) {
            frame(mat, fill, layer, x0, s0, x1, s1, t);
            frame(mat, fill, layer, -x1, s0, -x0, s1, t);
        }
    }

    /** An octagonal prism along z (a lamp pod, a jet-age tail light). r1 is the radius at z1. */
    private static void pod(Gfx g, float x, float y, float r, float z0, float r1, float z1, int mat) {
        float k = r * 0.4142f, j = r1 * 0.4142f;
        taper(g, z0, new float[][]{{x - r, y - k}, {x + r, y - k}, {x + r, y + k}, {x - r, y + k}},
                z1, new float[][]{{x - r1, y - j}, {x + r1, y - j}, {x + r1, y + j}, {x - r1, y + j}}, mat);
        taper(g, z0, new float[][]{{x - k, y - r}, {x + k, y - r}, {x + r, y - k}, {x - r, y - k}},
                z1, new float[][]{{x - j, y - r1}, {x + j, y - r1}, {x + r1, y - j}, {x - r1, y - j}}, mat);
        taper(g, z0, new float[][]{{x - r, y + k}, {x + r, y + k}, {x + k, y + r}, {x - k, y + r}},
                z1, new float[][]{{x - r1, y + j}, {x + r1, y + j}, {x + j, y + r1}, {x - j, y + r1}}, mat);
    }

    static void octZ(Gfx g, float x, float y, float r, float z, int dir, int mat, int layer) {
        Surf f = new Surf(g, z, z - dir * 3f, 16, 16, y - 10, y + 10, y + 10);
        f.oct(mat, layer, x, 10, r);
    }

    // ===================================================================== the whole car

    static void draw(Gfx g, Design d, float steer) {
        if (d.vintage) {
            vintage(g, d);
        } else {
            shell(g, d);
            glasshouse(g, d);
            sides(g, d);
            front(g, d);
            back(g, d);
            extras(g, d);
        }
        interior(g, d);
        glass(g, d);
        float[] c = controls(d);
        g.steeringWheel(c[0], c[1], c[2], c[3], steer);
        mirrors(g, d);
    }

    private static float tailBlock(Design d) {
        return d.tail + d.tailLen;
    }

    private static float noseBlock(Design d) {
        return d.nose - d.noseLen;
    }

    /** Bonnet height at z. */
    private static float hoodY(Design d, float z) {
        float nb = noseBlock(d), t = nb <= d.cowl + 0.01f ? 0 : (z - d.cowl) / (nb - d.cowl);
        return d.hood0 + (d.hood1 - d.hood0) * Math.max(0, Math.min(1, t));
    }

    private static int roofMat(Design d) {
        return d.vinylRoof ? VINYL : d.roofMat == 1 || d.roofMat == 3 ? GLOSS_BLACK : d.roofMat == 2 ? WHITE : PAINT;
    }

    // ------------------------------------------------------------------ body shell

    private static void shell(Gfx g, Design d) {
        float in = d.hw - 3f, hw = d.hw, T = d.archTop, y0 = d.sill, nb = noseBlock(d), tb = tailBlock(d), gut = hw - d.ww - 0.6f;
        // upper body: bonnet, door tops, rear
        if (nb > d.cowl + 0.05f) {
            taper(g, d.cowl, new float[][]{{-hw, T}, {hw, T}, {hw, d.hood0}, {-hw, d.hood0}}, nb, new float[][]{{-hw, T}, {hw, T}, {hw, d.hood1}, {-hw, d.hood1}}, PAINT);
        }
        bm(g, in, T, d.cabRear, hw, d.belt, d.cowl, PAINT);
        boolean open = d.rear == Rear.HATCH || d.rear == Rear.BED;
        if (!open) {
            b(g, -hw, T, tb, hw, d.deck, d.cabRear, PAINT);
        } else if (d.rear == Rear.HATCH) {
            bm(g, in, T, tb, hw, d.belt, d.cabRear, PAINT);
            b(g, -in, y0, tb, in, d.belt, tb + 0.8f, PAINT);
        }
        // lower body: everything between and beyond the two wheel arches
        float fa0 = d.fA - d.arch, fa1 = d.fA + d.arch, ra0 = d.rA - d.arch, ra1 = d.rA + d.arch;
        lower(g, d, fa1, nb, y0, T, true);
        lower(g, d, ra1, fa0, y0, T, false);
        if (d.rear != Rear.BED) {
            lower(g, d, tb, ra0, y0, T, !open);
        }
        // wheel houses
        for (float zc : new float[]{d.fA, d.rA}) {
            bm(g, gut - 1.2f, y0 + 0.08f, zc - d.arch - 0.03f, gut - 0.04f, T - 0.02f, zc + d.arch + 0.03f, UNDER);
            bm(g, gut, T - 0.25f, zc - d.arch, hw - 0.3f, T - 0.05f, zc + d.arch, UNDER);
            if (zc != d.rA || d.rear != Rear.BED) {
                archCorners(g, zc, d.arch, T, d.archCut, gut, hw, PAINT);
            }
            // close the ends of the wheel houses
            bm(g, gut, y0 + 0.05f, zc - d.arch - 0.4f, hw - 0.3f, T - 0.1f, zc - d.arch + 0.06f, UNDER);
            bm(g, gut, y0 + 0.05f, zc + d.arch - 0.06f, hw - 0.3f, T - 0.1f, zc + d.arch + 0.4f, UNDER);
        }
        b(g, -gut + 1.2f, y0 + 0.3f, Math.max(d.cowl, d.fA - d.arch), gut - 1.2f, T, Math.max(d.cowl + 0.1f, Math.min(nb, fa1)), UNDER);
        if (!open) {
            b(g, -gut + 1.2f, y0 + 0.3f, ra0, gut - 1.2f, T, Math.min(d.cabRear, ra1), UNDER);
        }
        // nose and tail blocks
        float nh = hw - d.noseIn, th = hw - d.tailIn, lift = d.decade >= Design.E90 ? 0.6f : 0f;
        taper(g, nb, new float[][]{{-hw, y0}, {hw, y0}, {hw, d.hood1}, {-hw, d.hood1}}, d.nose, new float[][]{{-nh, y0 + lift}, {nh, y0 + lift}, {nh, d.faceTop}, {-nh, d.faceTop}}, PAINT);
        if (d.rear == Rear.BED) {
            bed(g, d);
        } else {
            float top = d.rear == Rear.HATCH ? d.belt : d.deck;
            taper(g, tb, new float[][]{{-hw, y0}, {hw, y0}, {hw, top}, {-hw, top}}, d.tail, new float[][]{{-th, y0 + lift + 0.4f}, {th, y0 + lift + 0.4f}, {th, d.tailTop}, {-th, d.tailTop}}, PAINT);
        }
        // fifties front wings stand proud of the bonnet
        if (d.fenderRise > 0 && nb > d.cowl + 6) {
            float f = d.fenderRise;
            for (int s = 1; s >= -1; s -= 2) {
                g.hull(new float[][]{
                        p(s * (hw - 5), d.hood0 - 0.1f, d.cowl), p(s * hw, d.hood0 - 0.1f, d.cowl), p(s * (hw - 0.4f), d.hood0 + 0.05f, d.cowl), p(s * (hw - 3.6f), d.hood0 + 0.05f, d.cowl),
                        p(s * (hw - 5), d.hood1 - 0.1f, nb), p(s * hw, d.hood1 - 0.1f, nb), p(s * (hw - 0.7f), d.hood1 + f, nb), p(s * (hw - 3.6f), d.hood1 + f, nb)}, PAINT);
            }
        }
        if (d.fin > 0) {
            for (int s = 1; s >= -1; s -= 2) {
                float zf = Math.min(d.cabRear + 3f, d.rA + d.arch + 4f);
                g.hull(new float[][]{
                        p(s * (hw - 1.8f), d.deck - 0.1f, zf), p(s * hw, d.deck - 0.1f, zf), p(s * hw, d.deck + 0.02f, zf), p(s * (hw - 1.4f), d.deck + 0.02f, zf),
                        p(s * (hw - 2.2f), d.deck - 0.6f, d.tail), p(s * (hw - 0.2f), d.deck - 0.6f, d.tail), p(s * (hw + 0.6f), d.deck + d.fin, d.tail - 1f), p(s * (hw - 0.4f), d.deck + d.fin, d.tail - 1f)}, PAINT);
            }
        }
    }

    private static float[] p(float x, float y, float z) {
        return new float[]{x * U, y * U, z * U};
    }

    /** Lower body from za to zb: a solid block outside the cabin, just the side walls beside it. */
    private static void lower(Gfx g, Design d, float za, float zb, float y0, float y1, boolean solid) {
        if (zb - za < 0.05f) {
            return;
        }
        if (solid) {
            b(g, -d.hw, y0, za, d.hw, y1, zb, PAINT);
        } else {
            bm(g, d.hw - 3f, y0, za, d.hw, y1, zb, PAINT);
        }
    }

    private static void bed(Gfx g, Design d) {
        float in = d.hw - 3f, hw = d.hw, T = d.archTop, y0 = d.sill, z1 = d.cabRear - 1f, z0 = d.tail, gut = hw - d.ww - 0.6f, fl = y0 + 5f;
        b(g, -in, y0, d.cabRear - 1f, in, d.belt, d.cabRear, PAINT);                                       // back of the cab
        b(g, -gut, y0, z0 + 1, gut, fl, z1, UNDER);
        b(g, -gut, fl, z0 + 1, gut, fl + 1.5f, z1, LINER);
        bm(g, gut, fl, z0 + 1, in - 0.05f, fl + 1.5f, d.rA - d.arch, LINER);
        bm(g, gut, fl, d.rA + d.arch, in - 0.05f, fl + 1.5f, z1, LINER);
        bm(g, gut - 1.35f, fl + 1.4f, d.rA - d.arch - 0.15f, in - 0.05f, T + 1f, d.rA + d.arch + 0.15f, LINER);
        bm(g, in, y0, z0, hw, d.belt, d.rA - d.arch, PAINT);
        bm(g, in, y0, d.rA + d.arch, hw, d.belt, z1, PAINT);
        bm(g, in, T, d.rA - d.arch, hw, d.belt, d.rA + d.arch, PAINT);
        archCorners(g, d.rA, d.arch, T, d.archCut, in, hw, PAINT);
        b(g, -in, y0, z0, in, d.belt, z0 + 1, PAINT);
        xpInM(g, in, z0 + 1, fl + 1.5f, z1, d.belt, LINER, 0);
        ypM(g, d.belt, in, z0, hw, z1, d.chromeTrim ? CHROME : PAINT_DARK, 0);
        if (d.rollBar) {
            float zb = z1 - 2.5f;
            bm(g, in - 1.6f, fl, zb - 1.4f, in - 0.2f, d.roof - 0.4f, zb, GLOSS_BLACK);
            b(g, -in + 0.2f, d.roof - 0.4f, zb - 1.4f, in - 0.2f, d.roof + 1f, zb, GLOSS_BLACK);
            for (float x : new float[]{-7, -2.4f, 2.4f, 7}) {
                pod(g, x, d.roof + 2.4f, 1.4f, zb - 1.2f, 1.4f, zb + 0.2f, GLOSS_BLACK);
                octZ(g, x, d.roof + 2.4f, 1.1f, zb + 0.2f, 1, LAMP, 0);
            }
        }
    }

    // ------------------------------------------------------------------ roof, pillars, glass

    /** A pillar as a leaning panel: from zb0..zb1 at the belt (height yb) to zt0..zt1 under the roof, both sides. */
    private static void pillar(Gfx g, Design d, float yb, float zb0, float zb1, float zt0, float zt1, float w, int mat) {
        float top = d.glassTop + (mat == PAINT ? 0.15f : 0.11f);                                     // run up into the roof
        for (int s = 1; s >= -1; s -= 2) {
            float xb = d.gBelt, xt = d.gTop;
            g.hull(new float[][]{
                    p(s * (xb - w / 2), yb, zb0), p(s * (xb + w / 2), yb, zb0), p(s * (xb + w / 2), yb, zb1), p(s * (xb - w / 2), yb, zb1),
                    p(s * (xt - w / 2), top, zt0), p(s * (xt + w / 2), top, zt0), p(s * (xt + w / 2), top, zt1), p(s * (xt - w / 2), top, zt1)}, mat);
        }
    }

    private static void glasshouse(Gfx g, Design d) {
        float gt = d.glassTop;
        boolean slim = d.decade >= Design.E90;
        int post = d.blackTrim || d.roofMat == 1 || d.roofMat == 3 ? GLOSS_BLACK : PAINT;
        if (d.rear == Rear.OPEN) {
            // windscreen frame, folded top, a hoop behind each seat
            pillar(g, d, d.belt, d.cowl - 1.3f, d.cowl, d.wsTop - 1.3f, d.wsTop, 1.3f, d.chromeTrim ? CHROME : GLOSS_BLACK);
            b(g, -d.gTop - 0.6f, gt - 0.4f, d.wsTop - 1.3f, d.gTop + 0.6f, gt + 0.7f, d.wsTop, d.chromeTrim ? CHROME : GLOSS_BLACK);
            float z = d.cabRear;
            taper(g, z - 5.5f, new float[][]{{-d.hw + 2, d.deck - 0.1f}, {d.hw - 2, d.deck - 0.1f}, {d.hw - 2.6f, d.deck + 1.2f}, {-d.hw + 2.6f, d.deck + 1.2f}},
                    z, new float[][]{{-d.hw + 2, d.deck - 0.1f}, {d.hw - 2, d.deck - 0.1f}, {d.hw - 2.6f, d.deck + 1.8f}, {-d.hw + 2.6f, d.deck + 1.8f}}, d.decade <= Design.E60 ? LEATHER : VINYL);
            if (d.decade >= Design.E90) {
                for (int s = -1; s <= 1; s += 2) {
                    float x = s * d.seatX * 16f;
                    b(g, x - 3f, d.deck + 1f, z - 1.6f, x - 2f, d.deck + 7f, z - 0.4f, GLOSS_BLACK);
                    b(g, x + 2f, d.deck + 1f, z - 1.6f, x + 3f, d.deck + 7f, z - 0.4f, GLOSS_BLACK);
                    b(g, x - 3f, d.deck + 7f, z - 1.6f, x + 3f, d.deck + 8f, z - 0.4f, GLOSS_BLACK);
                }
            }
            return;
        }
        // roof
        float x0 = d.gTop + 0.7f, x1 = d.gTop + 0.7f - d.bevel;
        int rm = roofMat(d);
        float front = d.wsTop, rear = d.roofRear, mid = d.roof;
        if (slim && front - rear > 9) {
            // later roofs fall away towards the screens
            float a = front - 4.5f, c = rear + 4.5f, lo = d.roof - 0.7f;
            taper(g, c, new float[][]{{-x0, gt}, {x0, gt}, {x1, mid}, {-x1, mid}}, a, new float[][]{{-x0, gt}, {x0, gt}, {x1, mid}, {-x1, mid}}, rm);
            taper(g, a, new float[][]{{-x0, gt}, {x0, gt}, {x1, mid}, {-x1, mid}}, front, new float[][]{{-x0, gt}, {x0, gt}, {x1, lo}, {-x1, lo}}, rm);
            taper(g, rear, new float[][]{{-x0, gt}, {x0, gt}, {x1, lo}, {-x1, lo}}, c, new float[][]{{-x0, gt}, {x0, gt}, {x1, mid}, {-x1, mid}}, rm);
        } else {
            prismZ(g, rear, front, new float[][]{{-x0, gt}, {x0, gt}, {x1, mid}, {-x1, mid}}, rm);
        }
        // pillars
        pillar(g, d, d.belt - 0.05f, d.cowl - 1.5f, d.cowl, front - 1.5f, front, slim ? 1.6f : 1.9f, post);
        boolean hardtop = d.doors == 2 && d.decade >= Design.E50 && d.decade <= Design.E70 && d.rear != Rear.HATCH && d.rear != Rear.BED;
        if (!hardtop && d.rear != Rear.BED) {
            pillar(g, d, d.belt - 0.05f, d.bPil - 1.9f, d.bPil, d.bPil - 1.9f, d.bPil, 1.7f, d.decade >= Design.E70 ? GLOSS_BLACK : PAINT);
        }
        int cm = d.vinylRoof ? VINYL : d.roofMat == 1 && d.decade >= Design.E20 ? GLOSS_BLACK : PAINT;
        switch (d.rear) {
            case NOTCH, FAST -> pillar(g, d, d.deck - 0.05f, d.backBase, d.rearGlassBottom() + 0.6f, rear, d.rearGlassTop() + 0.6f, 1.9f, cm);
            case MID -> {
                pillar(g, d, d.deck - 0.05f, d.backBase, d.cabRear + 2.5f, rear, rear + 2.5f, 1.9f, cm);
                pillar(g, d, d.deck - 0.05f, d.backBase + 1f, d.cabRear, rear, rear + 1f, 1f, cm);
            }
            case HATCH -> {
                boolean van = d.is2("van");
                pillar(g, d, d.belt - 0.05f, d.backBase, d.backBase + 2.2f, rear, rear + 2.2f, 1.9f, PAINT);
                if (van) {
                    float z1 = d.bPil - 1.9f;                               // panel sides
                    pillar(g, d, d.belt - 0.05f, d.backBase + 2f, z1, rear + 2f, z1, 1.6f, d.twoTone ? WHITE : PAINT);
                } else if (d.cPil > d.backBase + 5) {
                    pillar(g, d, d.belt - 0.05f, d.cPil - 1.9f, d.cPil, d.cPil - 1.9f, d.cPil, 1.7f, d.decade >= Design.E70 ? GLOSS_BLACK : PAINT);
                }
            }
            case BED -> {
                pillar(g, d, d.belt - 0.05f, d.cabRear, d.cabRear + 2.4f, d.cabRear, d.cabRear + 2.4f, 1.9f, PAINT);
                b(g, -d.gBelt, d.belt - 0.1f, d.cabRear, d.gBelt, d.belt + 1.5f, d.cabRear + 0.9f, PAINT);
                b(g, -d.gTop, gt - 1f, d.cabRear, d.gTop, gt, d.cabRear + 0.9f, PAINT);
                if (d.doors == 4) {
                    pillar(g, d, d.belt - 0.05f, d.bPil - 1.9f, d.bPil, d.bPil - 1.9f, d.bPil, 1.7f, GLOSS_BLACK);
                }
            }
            default -> {
            }
        }
        if (d.raisedRoof) {
            taper(g, rear + 1, new float[][]{{-x1, d.roof - 0.1f}, {x1, d.roof - 0.1f}, {x1 - 1, d.roof + 5}, {-x1 + 1, d.roof + 5}},
                    front - 4, new float[][]{{-x1, d.roof - 0.1f}, {x1, d.roof - 0.1f}, {x1 - 1, d.roof + 1}, {-x1 + 1, d.roof + 1}}, d.roofMat == 2 ? WHITE : PAINT);
        }
        // glass trim
        if (d.chromeTrim) {
            for (int s = 1; s >= -1; s -= 2) {
                int side = s;
                if (g.cuts.stream().anyMatch(c -> c[0] == side)) {
                    continue;                                               // not across an open doorway
                }
                g.bar(s * (d.gBelt + 1f) * U, (d.belt + 0.25f) * U, (d.bPil) * U, s * (d.gBelt + 1f) * U, (d.belt + 0.25f) * U, (d.cowl - 1f) * U, 0.4f * U, 0.5f * U, CHROME);
            }
        }
        if (d.sunroof) {
            yp(g, d.roof, -x1 + 2.5f, rear + (front - rear) * 0.5f, x1 - 2.5f, front - (slim ? 5f : 2.5f), GLOSS_BLACK, 0);
        }
        if (d.landauBar) {
            sideRoof(g, d, d.rearGlassBottom() - 0.6f, CHROME);
        }
    }

    /** The S-shaped bar on a landau roof's rear quarter (straight, here). */
    private static void sideRoof(Gfx g, Design d, float z, int mat) {
        for (int s = 1; s >= -1; s -= 2) {
            float xb = (d.gBelt + d.gTop) / 2f + 1.1f;
            g.bar(s * (xb + 0.5f) * U, (d.belt + 3f) * U, (z - 2.4f) * U, s * (xb - 0.2f) * U, (d.glassTop - 2.5f) * U, (z + 1.8f) * U, 0.3f * U, 0.6f * U, mat);
        }
    }

    private static void glass(Gfx g, Design d) {
        float gt = d.glassTop, gb = d.gBelt, tp = d.gTop, bl = d.belt;
        boolean rod = d.is2("hotrod");
        CarModels.glass(g, new float[]{-gb + 0.3f, bl + 0.1f, d.cowl - 0.4f}, new float[]{gb - 0.3f, bl + 0.1f, d.cowl - 0.4f},
                new float[]{tp - 0.3f, gt, d.wsTop - 0.4f}, new float[]{-tp + 0.3f, gt, d.wsTop - 0.4f});
        if (d.rear == Rear.OPEN) {
            return;
        }
        if (!rod) {
            glassM(g, new float[]{gb, bl, d.cowl}, new float[]{tp, gt, d.wsTop}, new float[]{tp, gt, d.bPil}, new float[]{gb, bl, d.bPil});
        }
        float bz = d.bPil - 2f;
        if (d.rear == Rear.BED) {
            CarModels.glass(g, new float[]{-gb, bl + 1.5f, d.cabRear + 0.4f}, new float[]{gb, bl + 1.5f, d.cabRear + 0.4f}, new float[]{tp, gt - 1, d.cabRear + 0.4f}, new float[]{-tp, gt - 1, d.cabRear + 0.4f});
            if (d.doors == 4) {
                glassM(g, new float[]{gb, bl, bz}, new float[]{tp, gt, bz}, new float[]{tp, gt, d.cabRear + 2}, new float[]{gb, bl, d.cabRear + 2});
            }
            return;
        }
        float cb = d.rearGlassBottom(), ct = d.rearGlassTop();
        if (d.vintage) {
            CarModels.glass(g, new float[]{-5, bl + 2.5f, d.cabRear - 0.6f}, new float[]{5, bl + 2.5f, d.cabRear - 0.6f}, new float[]{5, gt - 1.5f, d.cabRear + 0.5f}, new float[]{-5, gt - 1.5f, d.cabRear + 0.5f});
            if (d.rows.length > 1) {
                glassM(g, new float[]{gb, bl, bz}, new float[]{tp, gt, bz}, new float[]{tp, gt, d.cabRear + 3f}, new float[]{gb, bl, d.cabRear + 3f});
            }
            return;
        }
        if (d.rear == Rear.MID) {
            CarModels.glass(g, new float[]{-gb, d.deck, d.cabRear + 0.3f}, new float[]{gb, d.deck, d.cabRear + 0.3f}, new float[]{tp, gt, d.cabRear + 0.9f}, new float[]{-tp, gt, d.cabRear + 0.9f});
            return;
        }
        if (!d.is2("van") && bz - cb > 0.6f) {
            glassM(g, new float[]{gb, bl, bz}, new float[]{tp, gt, bz}, new float[]{tp, gt, Math.min(ct, bz - 0.2f)}, new float[]{gb, bl, cb});
        }
        if (d.rear == Rear.HATCH && !d.is2("van") && d.cPil - 1.9f > d.backBase + 3f) {
            glassM(g, new float[]{gb, bl, d.cPil - 2f}, new float[]{tp, gt, d.cPil - 2f}, new float[]{tp, gt, d.roofRear + 2.1f}, new float[]{gb, bl, d.backBase + 2.1f});
        }
        if (!d.louvres) {
            float base = d.rear == Rear.HATCH ? bl : d.deck;
            CarModels.glass(g, new float[]{-tp + 0.4f, gt, d.roofRear + 0.4f}, new float[]{tp - 0.4f, gt, d.roofRear + 0.4f}, new float[]{gb - 0.4f, base, d.backBase + 0.4f}, new float[]{-gb + 0.4f, base, d.backBase + 0.4f});
        }
    }

    // ------------------------------------------------------------------ sides

    private static void flare(Gfx g, Design d, float zc, float out, int m) {
        float x0 = d.hw - 0.05f, x1 = d.hw + out, half = d.arch, c = d.archCut, top = d.archTop, t = 1.5f, k = 0.4142f * t, lo = d.sill;
        prismXM(g, x0, x1, new float[][]{{zc - half - t, lo}, {zc - half, lo}, {zc - half, top - c}, {zc - half - t, top - c + k}}, m);
        prismXM(g, x0, x1, new float[][]{{zc + half + t, lo}, {zc + half, lo}, {zc + half, top - c}, {zc + half + t, top - c + k}}, m);
        prismXM(g, x0, x1, new float[][]{{zc - half, top - c}, {zc - half - t, top - c + k}, {zc - half + c - k, top + t}, {zc - half + c, top}}, m);
        prismXM(g, x0, x1, new float[][]{{zc + half, top - c}, {zc + half + t, top - c + k}, {zc + half - c + k, top + t}, {zc + half - c, top}}, m);
        prismXM(g, x0, x1, new float[][]{{zc - half + c, top}, {zc - half + c - k, top + t}, {zc + half - c + k, top + t}, {zc + half - c, top}}, m);
    }

    private static void sides(Gfx g, Design d) {
        float hw = d.hw, y0 = d.sill, T = d.archTop, bl = d.belt, ra1 = d.rA + d.arch, fa0 = d.fA - d.arch, tb = tailBlock(d), nb = noseBlock(d);
        float zr = d.rear == Rear.BED ? d.tail + 0.4f : tb, zf = nb;
        int e = d.decade;
        int accent = d.chromeTrim ? CHROME : d.blackTrim ? GLOSS_BLACK : SILVER;
        // two-tone paint and wood
        if (d.woodSides) {
            float a = T + 1.05f, c = bl - 0.9f;
            xpM(g, hw, zr, a, fa0 - 1, c, WOOD, 0);
            xpM(g, hw, zr, a, fa0 - 1, a + 0.45f, LEATHER, 1);
            xpM(g, hw, zr, c - 0.45f, fa0 - 1, c, LEATHER, 1);
            xpM(g, hw, ra1 + 1.5f, y0 + 2f, fa0 - 1, a, WOOD, 0);
        } else if (d.twoTone) {
            if (e == Design.E50) {
                int m = g.palePaint() ? PAINT_DARK : WHITE;                 // a sweep of the second colour down the flank
                sideQuadM(g, hw, 0, m, new float[]{zr, T + 1.05f}, new float[]{zr, bl - 0.8f}, new float[]{d.cowl - 3, bl - 0.8f}, new float[]{d.cowl - 9, T + 1.05f});
                sideQuadM(g, hw, 1, CHROME, new float[]{d.cowl - 9, T + 1.05f}, new float[]{d.cowl - 9.6f, T + 1.05f}, new float[]{d.cowl - 3.6f, bl - 0.8f}, new float[]{d.cowl - 3, bl - 0.8f});
                xpM(g, hw, zr, bl - 1.1f, d.cowl - 3, bl - 0.8f, CHROME, 1);
            } else if (e == Design.E70 || e == Design.E80) {
                xpM(g, hw, zr, T + 1.05f, zf, Math.min(bl, d.hood1) - 1.4f, g.palePaint() ? PAINT_DARK : WHITE, 0);
                xpM(g, hw, zr, T + 1.05f, zf, T + 1.35f, accent, 1);
            } else {
                xpM(g, hw, ra1, y0, fa0, y0 + (T - y0) * 0.55f, PAINT_DARK, 0);
            }
        }
        // shut lines
        float hy = bl - 0.6f;
        for (com.motorworks.CarType.Door dr : d.doorList()) {
            float a = dr.zr * 16f, z = dr.zf * 16f, lo = Math.max(y0 + 1f, dr.sill * 16f);
            xpM(g, hw, a - 0.15f, lo, a + 0.15f, hy, PAINT_DARK, 2);
            xpM(g, hw, z - 0.15f, lo, z + 0.15f, hy, PAINT_DARK, 2);
            // handles: chrome bars, then flaps, then flush pads
            float hz = dr.sliding ? z - 2.6f : a + 1.2f, ya = bl - 2.6f;
            if (e <= Design.E70) {
                xpM(g, hw, hz, ya, hz + 2.4f, ya + 0.5f, CHROME, 3);
            } else if (e <= Design.E00) {
                xpM(g, hw, hz, ya - 0.2f, hz + 2.4f, ya + 0.8f, PAINT_DARK, 3);
                xpM(g, hw, hz + 0.2f, ya + 0.2f, hz + 2.2f, ya + 0.6f, d.chromeTrim ? CHROME : GLOSS_BLACK, 4);
            } else {
                xpM(g, hw, hz, ya, hz + 2.6f, ya + 0.5f, d.blackTrim ? GLOSS_BLACK : PAINT_DARK, 3);
            }
        }
        // trim along the flank, between the arches unless it's above them
        float lowMid = y0 + (T - y0) * 0.55f;
        switch (d.sideTrim) {
            case 1 -> xpM(g, hw, zr, T + 0.7f, zf, T + 1.2f, accent, 1);
            case 2 -> {
                float my = (T + bl) / 2f;
                sideQuadM(g, hw, 1, accent, new float[]{ra1 + 1, T + 0.6f}, new float[]{ra1 + 1, T + 1.1f}, new float[]{fa0 + 4, my + 0.7f}, new float[]{fa0 + 4, my + 0.2f});
                xpM(g, hw, fa0 + 4, my + 0.2f, zf, my + 0.7f, accent, 1);
            }
            case 3 -> {
                xpM(g, hw, ra1 + 1.6f, lowMid, fa0 - 1.6f, lowMid + 1f, d.chromeTrim ? CHROME : GLOSS_BLACK, 3);
                xpM(g, hw, zr, lowMid, d.rA - d.arch - 1f, lowMid + 1f, d.chromeTrim ? CHROME : GLOSS_BLACK, 1);
                xpM(g, hw, d.fA + d.arch + 1f, lowMid, zf, lowMid + 1f, d.chromeTrim ? CHROME : GLOSS_BLACK, 1);
            }
            case 4 -> xpM(g, hw, zr, bl - 1.4f, d.cowl, bl - 1.05f, accent, 1);
            case 5 -> xpM(g, hw, zr, T + 1.15f, zf, T + 1.4f, PAINT_DARK, 0);
            case 6 -> {
                sideQuadM(g, hw, 0, PAINT_DARK, new float[]{ra1 + 1, y0 + 2.2f}, new float[]{ra1 + 1, y0 + 4.4f}, new float[]{fa0 - 1, y0 + 2.6f}, new float[]{fa0 - 1, y0 + 2.2f});
                xpM(g, hw, zr, bl - 1.6f, d.cowl, bl - 1.35f, PAINT_DARK, 0);
            }
            case 7 -> sideQuadM(g, hw, 0, PAINT_DARK, new float[]{ra1 + 1, T - 0.6f}, new float[]{ra1 + 1, T - 0.2f}, new float[]{fa0 - 1, T - 2.6f}, new float[]{fa0 - 1, T - 3f});
            default -> {
            }
        }
        // sill
        xpM(g, hw, ra1 + 0.2f, y0, fa0 - 0.2f, y0 + (e >= Design.E80 ? 1.3f : 0.8f), d.chromeTrim && e <= Design.E70 ? CHROME : GLOSS_BLACK, 1);
        // belt moulding
        xpM(g, hw, d.cabRear, bl - 0.35f, d.cowl, bl, d.chromeTrim ? CHROME : GLOSS_BLACK, 1);
        // arches
        if (d.flare > 0) {
            int m = d.blackTrim || d.is2("offroad") || e >= Design.E00 ? GLOSS_BLACK : PAINT;
            flare(g, d, d.fA, d.flare, m);
            flare(g, d, d.rA, d.flare, m);
        } else {
            int m = d.chromeTrim && (e == Design.E60 || e == Design.E70) ? CHROME : d.is2("suv") && e >= Design.E90 ? GLOSS_BLACK : PAINT_DARK;
            archTrimM(g, hw, d.fA, d.arch, d.archCut, y0, T, m);
            if (d.fenderSkirts) {
                bm(g, hw - 0.6f, d.wr * 0.9f, d.rA - d.arch, hw + 0.05f, T, d.rA + d.arch, PAINT);
                xpM(g, hw + 0.05f, d.rA - d.arch, d.wr * 0.9f, d.rA + d.arch, d.wr * 0.9f + 0.5f, CHROME, 0);
            } else {
                archTrimM(g, hw, d.rA, d.arch, d.archCut, y0, T, m);
            }
        }
        if (d.sideVents) {
            float z = d.rear == Rear.MID ? d.rA + d.arch + 1f : fa0 - 3.6f;
            for (int i = 0; i < 3; i++) {
                xpM(g, hw, z + i * 0.95f, lowMid, z + i * 0.95f + 0.6f, T - 0.8f, GLOSS_BLACK, 4);
            }
        }
        // stripes along the side
        int sm = g.palePaint() ? GLOSS_BLACK : WHITE;
        if (d.stripe == 3) {
            xpM(g, hw, ra1 + 0.8f, y0 + 1.6f, fa0 - 0.8f, y0 + 2.8f, sm, 1);
            xpM(g, hw, ra1 + 0.8f, y0 + 3.2f, fa0 - 0.8f, y0 + 3.6f, sm, 1);
        } else if (d.stripe == 2) {
            sideQuadM(g, hw, 0, sm, new float[]{zr, T + 1.05f}, new float[]{zr, bl - 0.6f}, new float[]{d.cowl, bl - 1.1f}, new float[]{d.cowl + 4, T + 1.25f});
        }
        if (d.runningBoards) {
            bm(g, hw - 0.5f, y0 - 0.8f, ra1 + 0.5f, hw + 1.7f, y0 + 0.2f, fa0 - 0.5f, TREAD);
        }
        if (d.sideExhaust) {
            bm(g, hw - 0.2f, y0 - 0.6f, ra1 - 1, hw + 1.1f, y0 + 0.7f, fa0 - 0.5f, CHROME);
        }
        // side marker lamps and repeaters
        if (e >= Design.E70) {
            xpM(g, hw, zf - 2.2f, T + 0.2f, zf - 0.6f, T + 0.8f, AMBER, 3);
            xpM(g, hw, zr + 0.4f, T + 0.2f, zr + 2f, T + 0.8f, TAIL, 3);
        }
    }

    // ------------------------------------------------------------------ front end

    private static void front(Gfx g, Design d) {
        float nb = noseBlock(d), nh = d.hw - d.noseIn, lift = d.decade >= Design.E90 ? 0.6f : 0f;
        Surf f = new Surf(g, d.nose, nb, nh, d.hw, d.sill + lift, d.faceTop, d.hood1);
        hood(g, d, nb);
        face(g, d, f, 1);
    }

    /** Shut lines, scoops, stripes and wipers on the bonnet. */
    private static void hood(Gfx g, Design d, float nb) {
        float len = nb - d.cowl, w = d.hw - 2.2f;
        if (len < 4) {
            return;
        }
        float[] up = {0, 1, 0};
        for (int s = -1; s <= 1; s += 2) {
            facePlate(g, PAINT_DARK, 0, up, new float[]{s * w, hoodY(d, d.cowl + 1.2f), d.cowl + 1.2f}, new float[]{s * (w - 0.3f), hoodY(d, d.cowl + 1.2f), d.cowl + 1.2f},
                    new float[]{s * (w - 0.3f), hoodY(d, nb), nb}, new float[]{s * w, hoodY(d, nb), nb});
        }
        facePlate(g, GLOSS_BLACK, 1, up, new float[]{-d.hw + 1.4f, hoodY(d, d.cowl), d.cowl}, new float[]{d.hw - 1.4f, hoodY(d, d.cowl), d.cowl},
                new float[]{d.hw - 1.4f, hoodY(d, d.cowl + 1.1f), d.cowl + 1.1f}, new float[]{-d.hw + 1.4f, hoodY(d, d.cowl + 1.1f), d.cowl + 1.1f});
        if (d.decade >= Design.E40) {
            wipers(g, (d.cowl + 0.6f) * U, (hoodY(d, d.cowl) + 0.5f) * U, 0.42f);
        }
        int m = g.palePaint() ? GLOSS_BLACK : WHITE;
        if (d.stripe == 1 || d.stripe == 4) {
            float a = d.stripe == 1 ? 1f : 0f, c = d.stripe == 1 ? 4f : 5.5f;
            int mm = d.stripe == 4 ? GLOSS_BLACK : m;
            for (int s = -1; s <= 1; s += 2) {
                facePlate(g, mm, 1, up, new float[]{s * a, hoodY(d, d.cowl + 1.1f), d.cowl + 1.1f}, new float[]{s * c, hoodY(d, d.cowl + 1.1f), d.cowl + 1.1f},
                        new float[]{s * c, hoodY(d, nb), nb}, new float[]{s * a, hoodY(d, nb), nb});
                if (d.stripe == 1 && d.rear != Rear.OPEN) {
                    yp(g, d.roof, Math.min(s * a, s * c), d.roofRear + (d.decade >= Design.E90 ? 4.5f : 0.2f), Math.max(s * a, s * c), d.wsTop - (d.decade >= Design.E90 ? 4.5f : 0.2f), m, 0);
                }
                if (d.stripe == 1 && d.rear == Rear.NOTCH) {
                    yp(g, d.deck, Math.min(s * a, s * c), tailBlock(d), Math.max(s * a, s * c), d.backBase, m, 0);
                }
            }
        }
        float mid = d.cowl + len * 0.45f;
        switch (d.hoodStyle) {
            case 1 -> {                                                  // a big central scoop
                float y = hoodY(d, mid);
                taper(g, mid - 5, new float[][]{{-3.6f, y - 0.4f}, {3.6f, y - 0.4f}, {3.2f, y + 0.1f}, {-3.2f, y + 0.1f}},
                        mid + 4, new float[][]{{-3.6f, y - 1f}, {3.6f, y - 1f}, {3.2f, y + 1.6f}, {-3.2f, y + 1.6f}}, d.stripe == 4 ? GLOSS_BLACK : PAINT);
                zp(g, mid + 4, 1, -2.7f, y + 0.1f, 2.7f, y + 1.2f, GLOSS_BLACK, 0);
            }
            case 2 -> {                                                  // a chrome spine
                g.bar(0, (hoodY(d, d.cowl + 1.2f) + 0.15f) * U, (d.cowl + 1.2f) * U, 0, (hoodY(d, nb) + 0.15f) * U, nb * U, 0.5f * U, 0.5f * U, CHROME);
            }
            case 3 -> taper(g, d.cowl + 1.5f, new float[][]{{-6, hoodY(d, d.cowl + 1.5f) - 0.05f}, {6, hoodY(d, d.cowl + 1.5f) - 0.05f}, {4.6f, hoodY(d, d.cowl + 1.5f) + 0.9f}, {-4.6f, hoodY(d, d.cowl + 1.5f) + 0.9f}},
                    nb - 0.5f, new float[][]{{-5, hoodY(d, nb) - 0.05f}, {5, hoodY(d, nb) - 0.05f}, {4, hoodY(d, nb) + 0.5f}, {-4, hoodY(d, nb) + 0.5f}}, d.stripe == 4 ? GLOSS_BLACK : PAINT);
            case 4 -> {
                for (int s = -1; s <= 1; s += 2) {
                    facePlate(g, MESH, 1, up, new float[]{s * 4, hoodY(d, mid - 2), mid - 2}, new float[]{s * 8.5f, hoodY(d, mid - 2), mid - 2},
                            new float[]{s * 8f, hoodY(d, mid + 1.5f), mid + 1.5f}, new float[]{s * 4, hoodY(d, mid + 1.5f), mid + 1.5f});
                }
            }
            case 5 -> {
                for (int s = -1; s <= 1; s += 2) {
                    float y = hoodY(d, mid), x0 = Math.min(s * 4f, s * 8f), x1 = Math.max(s * 4f, s * 8f);
                    taper(g, mid - 4, new float[][]{{x0, y - 0.4f}, {x1, y - 0.4f}, {x1, y + 0.05f}, {x0, y + 0.05f}}, mid + 2, new float[][]{{x0, y - 0.6f}, {x1, y - 0.6f}, {x1, y + 1.1f}, {x0, y + 1.1f}}, PAINT);
                    zp(g, mid + 2, 1, x0 + 0.4f, y, x1 - 0.4f, y + 0.8f, GLOSS_BLACK, 0);
                }
            }
            default -> {
            }
        }
        if (d.ornament) {
            float y = hoodY(d, nb);
            b(g, -0.3f, y, nb - 1.2f, 0.3f, y + 1.7f, nb - 0.6f, CHROME);
            b(g, -0.8f, y + 1.1f, nb - 1.5f, 0.8f, y + 1.5f, nb - 0.9f, CHROME);
        }
        // pop-up headlamps: flush covers by day, raised at night
        if (d.lamp == 8) {
            for (int s = -1; s <= 1; s += 2) {
                float x0 = Math.min(s * (d.hw - 7.6f), s * (d.hw - 2.6f)), x1 = Math.max(s * (d.hw - 7.6f), s * (d.hw - 2.6f)), z = nb - 0.4f, y = hoodY(d, z);
                if (g.lampsOn()) {
                    taper(g, z - 4, new float[][]{{x0, y - 0.2f}, {x1, y - 0.2f}, {x1, y + 0.1f}, {x0, y + 0.1f}}, z, new float[][]{{x0, y - 0.4f}, {x1, y - 0.4f}, {x1, y + 2.6f}, {x0, y + 2.6f}}, PAINT);
                    zp(g, z, 1, x0 + 0.4f, y + 0.2f, x1 - 0.4f, y + 2.2f, LAMP, 0);
                } else {
                    facePlate(g, PAINT_DARK, 1, up, new float[]{x0, hoodY(d, z - 4), z - 4}, new float[]{x1, hoodY(d, z - 4), z - 4}, new float[]{x1, y, z}, new float[]{x0, y, z});
                    facePlate(g, PAINT, 2, up, new float[]{x0 + 0.3f, hoodY(d, z - 3.7f), z - 3.7f}, new float[]{x1 - 0.3f, hoodY(d, z - 3.7f), z - 3.7f},
                            new float[]{x1 - 0.3f, hoodY(d, z - 0.3f), z - 0.3f}, new float[]{x0 + 0.3f, hoodY(d, z - 0.3f), z - 0.3f});
                }
            }
        }
    }

    /** Grille, lamps, bumper and badge on the nose. */
    private static void face(Gfx g, Design d, Surf f, int unused) {
        int e = d.decade;
        float hw = f.hw, F = f.F, S = f.S;
        boolean sloped = F < 8.8f;
        float low = d.bumper == 0 ? 2.6f : d.bumper == 3 || d.bumper == 5 ? 4.1f : 3.6f;               // top of the bumper zone
        low = Math.min(low, F * 0.45f);
        float top = sloped ? F + (S - F) * 0.72f : F - 0.35f, H = top - low - 0.3f, b0 = low + 0.3f, mid = (b0 + top) / 2f;
        int bez = d.chromeTrim ? CHROME : GLOSS_BLACK;
        float lampW;

        // lamps first: they decide how much room the grille has
        switch (d.lamp) {
            case 0 -> lampW = Math.min(H / 2f, d.is2("offroad") ? 2.6f : 2.3f) * 2 + 1.6f;
            case 1 -> lampW = Math.min(H / 2f, 1.7f) * 4 + 2f;
            case 2 -> lampW = 5.2f;
            case 3 -> lampW = 7.2f;
            case 4 -> lampW = 6.6f;
            case 5 -> lampW = 6.4f;
            case 6 -> lampW = 5.4f;
            case 7 -> lampW = 4.6f;
            case 8 -> lampW = 4f;
            case 9 -> lampW = Math.min(H / 4f, 1.6f) * 2 + 1.6f;
            case 10 -> lampW = 3.6f;
            case 11 -> lampW = 6.8f;
            case 12 -> lampW = 4.8f;
            default -> lampW = 5.6f;
        }
        float gx = Math.max(2.4f, hw - lampW - 0.7f);
        grille(g, d, f, gx, b0, top, low);
        float x1 = hw - 0.5f;
        switch (d.lamp) {
            case 0 -> {
                float r = Math.min(H / 2f, d.is2("offroad") ? 2.6f : 2.3f), x = hw - r - 0.7f, s = sloped ? Math.max(F + r, mid) : top - r - 0.1f;
                f.octM(bez, 1, x, s, r);
                f.octM(LAMP, 2, x, s, r - 0.45f);
                f.octM(LENS, 3, x, s, r * 0.35f);
                f.rectM(AMBER, 2, x - 1f, Math.max(b0 - 0.2f, s - r - 1.3f), x + 1f, Math.max(b0 + 0.3f, s - r - 0.5f));
            }
            case 1 -> {
                float r = Math.min(H / 2f, 1.7f), x = hw - r - 0.5f, x2 = x - 2 * r - 0.35f, s = sloped ? Math.max(F + r, mid) : top - r - 0.2f;
                f.rectM(bez, 1, x2 - r - 0.2f, s - r - 0.1f, x + r + 0.2f, s + r + 0.1f);
                for (float q : new float[]{x, x2}) {
                    f.octM(LAMP, 2, q, s, r - 0.25f);
                    f.octM(LENS, 3, q, s, r * 0.35f);
                }
            }
            case 2 -> {
                float h = Math.min(H, 3.1f), s = top - h;
                f.rectM(bez, 1, x1 - 5.2f, s, x1, top);
                f.rectM(LAMP, 2, x1 - 4.9f, s + 0.3f, x1 - 1.4f, top - 0.3f);
                f.rectM(LENS, 3, x1 - 4f, s + 0.9f, x1 - 2.6f, top - 0.9f);
                f.rectM(AMBER, 2, x1 - 1.1f, s + 0.3f, x1 - 0.3f, top - 0.3f);
            }
            case 3 -> {
                float h = Math.min(H, 2.5f), s = top - h;
                f.rectM(bez, 1, x1 - 7.2f, s, x1, top);
                f.rectM(LAMP, 2, x1 - 6.9f, s + 0.3f, x1 - 3.9f, top - 0.3f);
                f.rectM(LAMP, 2, x1 - 3.5f, s + 0.3f, x1 - 0.5f, top - 0.3f);
                f.rectM(LENS, 3, x1 - 5.8f, s + 0.8f, x1 - 4.9f, top - 0.8f);
                f.rectM(LENS, 3, x1 - 2.4f, s + 0.8f, x1 - 1.5f, top - 0.8f);
                f.rectM(AMBER, 1, x1 - 6.8f, Math.max(low, s - 1f), x1 - 3f, Math.max(low + 0.2f, s - 0.3f));
            }
            case 4 -> {                                                     // big swept units, rising to the wing
                float t0 = Math.min(S - 0.1f, top + (sloped ? (S - top) * 0.6f : 0f)), h = Math.min(H + 0.6f, 4.4f), bt = t0 - h;
                wedge(f, bez, 1, x1 - 6.6f, bt + 1.1f, x1, bt, x1, t0, x1 - 6.2f, t0 - 1f);
                wedge(f, LAMP, 2, x1 - 6f, bt + 1.5f, x1 - 1.5f, bt + 0.7f, x1 - 1.5f, t0 - 0.7f, x1 - 5.7f, t0 - 1.4f);
                f.octM(LENS, 3, x1 - 3f, t0 - h * 0.5f, Math.min(1f, h * 0.24f));
                f.rectM(AMBER, 2, x1 - 1.3f, bt + 0.7f, x1 - 0.4f, t0 - 0.7f);
            }
            case 5 -> {                                                     // a slim LED strip lamp
                float s = top - 1.7f;
                f.rectM(GLOSS_BLACK, 1, x1 - 6.4f, s, x1, top);
                f.rectM(DRL, 2, x1 - 6.2f, top - 0.45f, x1 - 0.2f, top - 0.1f);
                f.rectM(LAMP, 2, x1 - 5.8f, s + 0.35f, x1 - 4f, top - 0.75f);
                f.rectM(LAMP, 2, x1 - 3.4f, s + 0.35f, x1 - 1.6f, top - 0.75f);
            }
            case 6 -> {                                                     // running lights up top, lamps below
                f.rectM(GLOSS_BLACK, 1, x1 - 5.4f, top - 0.9f, x1, top);
                f.rectM(DRL, 2, x1 - 5.2f, top - 0.7f, x1 - 0.2f, top - 0.25f);
                float s = Math.max(low + 0.2f, top - 5.6f);
                f.rectM(GLOSS_BLACK, 1, x1 - 3.8f, s, x1, s + 2.9f);
                f.rectM(LAMP, 2, x1 - 3.4f, s + 0.5f, x1 - 0.5f, s + 2.4f);
            }
            case 7 -> {                                                     // one bar of light right across
                f.rect(GLOSS_BLACK, 1, -x1, top - 1f, x1, top);
                f.rect(DRL, 2, -x1 + 0.2f, top - 0.75f, x1 - 0.2f, top - 0.25f);
                float s = Math.max(low + 0.2f, top - 3.6f);
                f.rectM(GLOSS_BLACK, 1, x1 - 4f, s, x1 - 0.2f, s + 1.8f);
                f.rectM(LAMP, 2, x1 - 3.7f, s + 0.35f, x1 - 2.2f, s + 1.45f);
                f.rectM(LAMP, 2, x1 - 1.9f, s + 0.35f, x1 - 0.5f, s + 1.45f);
            }
            case 8 -> {                                                     // pop-ups: only the parking lamps show
                f.rectM(AMBER, 1, x1 - 3.6f, b0, x1 - 1.7f, b0 + 1.1f);
                f.rectM(LENS, 1, x1 - 1.5f, b0, x1 - 0.2f, b0 + 1.1f);
            }
            case 9 -> {
                float r = Math.min(H / 4f, 1.6f), x = hw - r - 0.7f, s = top - r - 0.1f;
                for (float q : new float[]{s, s - 2 * r - 0.1f}) {
                    f.octM(bez, 1, x, q, r);
                    f.octM(LAMP, 2, x, q, r - 0.35f);
                }
            }
            case 10 -> {                                                    // tall upright units
                f.rectM(bez, 1, x1 - 3.4f, b0, x1, top);
                f.rectM(LAMP, 2, x1 - 3f, b0 + H * 0.38f, x1 - 0.4f, top - 0.4f);
                f.rectM(DRL, 3, x1 - 0.8f, b0 + 0.3f, x1 - 0.4f, top - 0.4f);
                f.rectM(AMBER, 2, x1 - 3f, b0 + 0.4f, x1 - 1f, b0 + H * 0.32f);
            }
            case 11 -> {                                                    // low wide nineties lamps with a corner lens
                float h = Math.min(H, 2.4f), s = top - h;
                wedge(f, bez, 1, x1 - 6.8f, s + 0.4f, x1, s, x1, top, x1 - 6.4f, top - 0.2f);
                wedge(f, LAMP, 2, x1 - 6.3f, s + 0.7f, x1 - 1.9f, s + 0.35f, x1 - 1.9f, top - 0.3f, x1 - 6f, top - 0.5f);
                f.rectM(AMBER, 2, x1 - 1.7f, s + 0.35f, x1 - 0.3f, top - 0.3f);
                f.rectM(LENS, 3, x1 - 4.6f, s + 0.9f, x1 - 3.2f, top - 0.8f);
            }
            case 12 -> {                                                    // pixels
                f.rectM(GLOSS_BLACK, 1, x1 - 4.4f, top - 3f, x1, top);
                for (int i = 0; i < 3; i++) {
                    for (int k = 0; k < 2; k++) {
                        f.rectM(i == 0 ? DRL : LAMP, 2, x1 - 4.1f + i * 1.4f, top - 2.75f + k * 1.4f, x1 - 3f + i * 1.4f, top - 1.65f + k * 1.4f);
                    }
                }
            }
            default -> {                                                    // lamps in their own pods on the wings
                float r = 2.4f, x = hw - 3f, y = Math.max(f.y1 - 0.8f, f.y0 + b0 + r);
                for (int s = 1; s >= -1; s -= 2) {
                    pod(g, s * x, y, r, d.nose - 4f, r, d.nose + 0.7f, PAINT);
                    octZ(g, s * x, y, r, d.nose + 0.7f, 1, CHROME, 0);
                    octZ(g, s * x, y, r - 0.45f, d.nose + 0.7f, 1, LAMP, 1);
                    octZ(g, s * x, y, r * 0.3f, d.nose + 0.7f, 1, LENS, 2);
                }
                f.octM(AMBER, 1, x, Math.max(1f, b0 - 0.1f), 0.8f);
            }
        }
        bumper(g, d, f, low, 1);
    }

    /** A four-cornered lamp that may be cut by the edge between face and slope: kept to whichever side its middle is on. */
    private static void wedge(Surf f, int mat, int layer, float xa, float sa, float xb, float sb, float xc, float sc, float xd, float sd) {
        float lo = Math.min(sa, sb), hi = Math.max(sc, sd);
        if (lo < f.F - 0.05f && hi > f.F + 0.05f) {
            // split at the fold
            float m = f.F, la = xa + (xd - xa) * clamp01((m - sa) / (sd - sa)), lb = xb + (xc - xb) * clamp01((m - sb) / (sc - sb));
            f.quadM(mat, layer, xa, Math.min(sa, m), xb, Math.min(sb, m), lb, m, la, m);
            f.quadM(mat, layer, la, m + 0.001f, lb, m + 0.001f, xc, Math.max(sc, m + 0.01f), xd, Math.max(sd, m + 0.01f));
        } else {
            f.quadM(mat, layer, xa, sa, xb, sb, xc, sc, xd, sd);
        }
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static void grille(Gfx g, Design d, Surf f, float gx, float b0, float top, float low) {
        int e = d.decade, frame = d.chromeTrim ? CHROME : d.blackTrim ? GLOSS_BLACK : SILVER;
        float H = top - b0, mid = (b0 + top) / 2f, by = mid;
        switch (d.grille) {
            case 0 -> {
                if (!d.electric) {
                    f.rect(GLOSS_BLACK, 1, -gx, b0 + 0.2f, gx, b0 + 0.9f);
                }
                by = Math.min(top - 0.6f, mid + 0.6f);
            }
            case 1 -> f.frame(frame, GRILLE_H, 1, -gx, top - Math.min(H, 4.6f), gx, top, 0.45f);
            case 2 -> f.frame(frame, EGG, 1, -gx, top - Math.min(H, 5f), gx, top, 0.45f);
            case 3 -> {                                                     // an upright temple front, standing proud
                float w = Math.min(gx, 4.6f), s0 = Math.max(0.6f, low - 1.2f), s1 = Math.min(f.S, top + 0.4f);
                if (e <= Design.E10) {
                    float y0 = f.y0 + s0, y1 = f.at(0, Math.min(s1, f.F))[1] + 0.3f, z = d.nose;
                    b(g, -w, y0, z - 1.4f, w, y1, z + 0.7f, frame);
                    zp(g, z + 0.7f, 1, -w + 0.5f, y0 + 0.4f, w - 0.5f, y1 - 0.8f, GRILLE_V, 0);
                    zp(g, z + 0.7f, 1, -0.8f, y1 - 0.75f, 0.8f, y1 - 0.1f, BADGE, 1);
                    return;
                }
                f.frame(frame, GRILLE_V, 1, -w, s0, w, s1, 0.5f);
                by = s1 - 0.8f;
            }
            case 4 -> {                                                     // two ports either side of the badge
                float w = Math.min(gx - 0.5f, e >= Design.E10 ? 4.4f : 3.4f), s0 = e >= Design.E20 ? low * 0.5f : b0;
                f.frameM(frame, e >= Design.E80 ? HONEYCOMB : GRILLE_V, 1, 0.45f, s0, w, top, 0.4f);
                if (e <= Design.E80 && gx > w + 2) {
                    f.frameM(frame, GRILLE_H, 1, w + 0.5f, b0 + H * 0.2f, gx, top - H * 0.2f, 0.3f);
                }
                by = Math.min(f.S - 0.6f, top + 0.7f);
            }
            case 5 -> {                                                     // right across the front, lamps set into it
                float x = f.hw - 0.4f, s0 = Math.max(b0, top - 4.8f);
                f.frame(frame, e == Design.E60 ? EGG : GRILLE_H, -1, -x, s0, x, top, 0.4f);
                by = (s0 + top) / 2;
            }
            case 6 -> {                                                     // the big modern trapezoid, down into the bumper
                float w0 = gx * 0.72f, s0 = 0.9f;
                f.quad(frame, 1, -w0 - 0.4f, s0 - 0.35f, w0 + 0.4f, s0 - 0.35f, gx, Math.min(f.F, top), -gx, Math.min(f.F, top));
                f.quad(HONEYCOMB, 2, -w0, s0, w0, s0, gx - 0.5f, Math.min(f.F, top) - 0.4f, -gx + 0.5f, Math.min(f.F, top) - 0.4f);
                by = Math.min(f.F, top) - 1.4f;
            }
            case 7 -> {
                float h = Math.min(H, 1.8f);
                f.frame(frame, GLOSS_BLACK, 1, -gx * 0.85f, top - h - 0.2f, gx * 0.85f, top - 0.2f, 0.35f);
                by = top - h / 2 - 0.2f;
            }
            case 8 -> {
                for (int i = -2; i <= 2; i++) {
                    float x = i * Math.min(2.3f, gx / 2.8f);
                    f.rect(GLOSS_BLACK, 1, x - 0.65f, b0 + 0.1f, x + 0.65f, top - 0.1f);
                }
                by = Math.min(f.S - 0.6f, top + 0.7f);
            }
            case 9 -> {
                float r = Math.min(H / 2f + 0.5f, 3.6f), s = Math.max(low - 0.6f + r, mid);
                f.oct(frame, 1, 0, s, r);
                f.oct(MESH, 2, 0, s, r - 0.5f);
                by = Math.min(f.S - 0.5f, f.F > s ? Math.min(s, f.F - r) + r + 0.6f : s);
            }
            case 10 -> {                                                    // a wide, low mouth
                float x = Math.min(f.hw - 1.5f, gx + 2.5f), s1 = Math.max(low + 0.6f, f.F * 0.55f);
                f.quad(frame, 1, -x, 0.5f, x, 0.5f, x - 1.8f, s1 + 0.3f, -x + 1.8f, s1 + 0.3f);
                f.quad(HONEYCOMB, 2, -x + 0.5f, 0.8f, x - 0.5f, 0.8f, x - 2.1f, s1, -x + 2.1f, s1);
                by = Math.min(f.S - 0.6f, s1 + 1.5f);
            }
            case 11 -> {                                                    // stacked truck grille with a bar across
                f.frame(frame, GRILLE_H, 1, -gx, b0, gx, top, 0.5f);
                f.rect(frame == GLOSS_BLACK ? PAINT : frame, 3, -gx, mid - 0.7f, gx, mid + 0.7f);
            }
            case 12 -> {
                f.rect(GLOSS_BLACK, 1, -gx, top - Math.min(H, 4.4f), gx, top);
                f.rect(frame == GLOSS_BLACK ? SILVER : frame, 2, -gx, top - Math.min(H, 4.4f) / 2 - 0.45f, gx, top - Math.min(H, 4.4f) / 2 + 0.45f);
                by = top - Math.min(H, 4.4f) / 2;
            }
            case 13 -> f.frame(frame, HONEYCOMB, 1, -gx, top - Math.min(H, 5f), gx, top, 0.4f);
            case 14 -> {                                                    // a shield, with a slot each side
                float s0 = Math.max(0.5f, low - 1f), s1 = Math.min(f.F, top);
                f.quad(frame, 1, -1.8f, s0, 1.8f, s0, 3.4f, s1, -3.4f, s1);
                f.quad(GRILLE_V, 2, -1.4f, s0 + 0.5f, 1.4f, s0 + 0.5f, 2.8f, s1 - 0.5f, -2.8f, s1 - 0.5f);
                if (gx > 5.5f) {
                    f.rectM(GLOSS_BLACK, 1, 4.2f, b0 + H * 0.25f, gx, b0 + H * 0.6f);
                }
                by = s1 - 1f;
            }
            default -> {                                                    // rear-engined or low: just an air slot down low
                f.rect(GLOSS_BLACK, 0, -gx * 0.8f, 0.7f, gx * 0.8f, Math.max(1.6f, low - 0.4f));
                by = Math.min(f.S - 0.6f, top - 0.4f);
            }
        }
        float r = e >= Design.E10 ? 1f : 0.75f;
        if (by + r > f.F && by - r < f.F) {
            by = f.F - r - 0.02f;
        }
        f.rect(BADGE, 4, -r, by - r * 0.8f, r, by + r * 0.8f);
    }

    /** Bumpers, plates, fog lamps and exhausts: front (dir 1) and back (dir -1). */
    private static void bumper(Gfx g, Design d, Surf f, float low, int dir) {
        float z = f.z, hw = f.hw, y = f.y0;
        boolean front = dir > 0;
        float py = y + 0.7f, pz = z;
        switch (d.bumper) {
            case 1, 2 -> {
                float h = d.bumper == 1 ? 1.7f : 2.4f, dep = d.bumper == 1 ? 1.3f : 1.9f, y0 = y + 0.9f;
                bz(g, z, dir, -hw - 0.2f, y0, hw + 0.2f, y0 + h, dep, CHROME);
                // wrapped round the corners
                float za = z - dir * 4.5f;
                bm(g, hw - 0.6f, y0, Math.min(za, z + dir * 0.4f), d.hw + 0.55f, y0 + h, Math.max(za, z + dir * 0.4f), CHROME);
                if (d.bumper == 2) {
                    for (int s = -1; s <= 1; s += 2) {
                        bz(g, z, dir, s * 5.6f - 0.7f, y0 - 0.5f, s * 5.6f + 0.7f, y0 + h + 1f, dep + 0.5f, CHROME);
                    }
                }
                py = y0 + h / 2 - 0.9f;
                pz = z + dir * dep;
            }
            case 3 -> {
                bz(g, z, dir, -hw - 0.2f, y + 0.8f, hw + 0.2f, y + 3.6f, 1.7f, TRIM);
                bz(g, z + dir * 1.7f, dir, -hw + 0.6f, y + 1.9f, hw - 0.6f, y + 2.4f, 0.1f, d.chromeTrim ? CHROME : PAINT);
                py = y + 1.2f;
                pz = z + dir * 1.8f;
            }
            case 4 -> {
                bz(g, z, dir, -hw + 0.1f, y, hw - 0.1f, y + 3.3f, 0.6f, PAINT);
                zp(g, z + dir * 0.6f, dir, -hw * 0.55f, y + 0.5f, hw * 0.55f, y + 2.2f, front ? GLOSS_BLACK : PAINT_DARK, 0);
                if (front) {
                    for (int s = -1; s <= 1; s += 2) {
                        octZ(g, s * hw * 0.78f, y + 1.5f, 0.9f, z + 0.6f, 1, GLOSS_BLACK, 0);
                        octZ(g, s * hw * 0.78f, y + 1.5f, 0.65f, z + 0.6f, 1, d.brand == com.motorworks.CarType.Brand.VALMONT || d.brand == com.motorworks.CarType.Brand.DELACOUR ? AMBER : LAMP, 1);
                    }
                }
                py = y + 0.8f;
                pz = z + dir * 0.65f;
            }
            case 5 -> {
                int m = d.chromeTrim || d.decade == Design.E90 ? CHROME : GLOSS_BLACK;
                taperZ(g, z, dir, 2.2f, hw + 0.4f, hw - 1f, y - 0.9f, y + 2.8f, m);
                if (front) {
                    zpM(g, z + 2.2f, 1, hw - 5f, y + 0.2f, hw - 2.6f, y + 1.8f, LAMP, 0);
                    zpM(g, z + 2.2f, 1, 5f, y - 0.4f, 6.2f, y + 0.6f, CALIPER, 0);
                } else {
                    b(g, -0.9f, y - 1.6f, z - 3.6f, 0.9f, y, z - 2f, TRIM);                           // tow hitch
                }
                py = y + 0.1f;
                pz = z + dir * 2.25f;
            }
            case 6 -> {
                f.rect(GLOSS_BLACK, 0, -hw + 0.4f, 0.1f, hw - 0.4f, front ? 1.3f : 2f);
                bz(g, z, dir, -hw + 0.6f, y - 0.2f, hw - 0.6f, y + 0.3f, front ? 0.9f : 0.6f, d.skidPlate ? SILVER : GLOSS_BLACK);
                if (front) {
                    f.quadM(GLOSS_BLACK, 0, hw - 3.6f, 1.2f, hw - 0.6f, 1.2f, hw - 0.6f, low, hw - 2.4f, low - 0.4f);
                }
                py = y + 1.5f;
            }
            default -> {
                f.rect(GLOSS_BLACK, 0, -hw + 0.8f, 0.2f, hw - 0.8f, 1.8f);
                bz(g, z, dir, -hw + 0.4f, y - 0.2f, hw - 0.4f, y + 0.25f, front ? 1.2f : 0.7f, d.decade >= Design.E90 ? CARBON : GLOSS_BLACK);
                py = y + 0.4f;
            }
        }
        if (front) {
            zp(g, pz, 1, -2.3f, py, 2.3f, py + 1.8f, PLATE, 3);
            if (d.bullBar) {
                float y1 = y + 9f;
                for (int s = -1; s <= 1; s += 2) {
                    b(g, s * 6 - 0.6f, y - 0.5f, z + 2f, s * 6 + 0.6f, y1, z + 3.2f, GLOSS_BLACK);
                }
                b(g, -hw + 1.5f, y1, z + 2f, hw - 1.5f, y1 + 1.1f, z + 3.2f, GLOSS_BLACK);
                b(g, -hw + 1.5f, y + 4f, z + 2f, hw - 1.5f, y + 5f, z + 3.2f, GLOSS_BLACK);
            }
        }
    }

    private static void bz(Gfx g, float z, int dir, float x0, float y0, float x1, float y1, float dep, int m) {
        b(g, x0, y0, Math.min(z, z + dir * dep), x1, y1, Math.max(z, z + dir * dep), m);
    }

    private static void taperZ(Gfx g, float z, int dir, float dep, float w0, float w1, float y0, float y1, int m) {
        taper(g, z, new float[][]{{-w0, y0}, {w0, y0}, {w0, y1}, {-w0, y1}}, z + dir * dep, new float[][]{{-w1, y0}, {w1, y0}, {w1, y1}, {-w1, y1}}, m);
    }

    // ------------------------------------------------------------------ back end

    private static void back(Gfx g, Design d) {
        float lift = d.decade >= Design.E90 ? 0.6f : 0f, tb = tailBlock(d), top = d.rear == Rear.HATCH || d.rear == Rear.BED ? d.belt : d.deck;
        Surf f = d.rear == Rear.BED ? new Surf(g, d.tail, d.tail + 1, d.hw, d.hw, d.sill, d.belt - 0.05f, d.belt)
                : new Surf(g, d.tail, tb, d.hw - d.tailIn, d.hw, d.sill + lift + 0.4f, d.tailTop, top);
        int e = d.decade;
        float hw = f.hw, F = f.F, low = Math.min(d.bumper == 0 ? 2.2f : 3.9f, F * 0.42f), t = F - 0.3f, H = t - low - 0.3f, b0 = low + 0.3f, x1 = hw - 0.4f;
        int bez = d.chromeTrim ? CHROME : TAIL_DARK;
        boolean tall = d.rear == Rear.HATCH && (d.is2("suv") || d.is2("van") || d.is2("mpv") || d.is2("wagon")) || d.rear == Rear.BED;
        int lamp = d.tailLamp;
        if (d.rear == Rear.BED && (lamp == 4 || lamp == 6 || lamp == 9 || lamp == 3)) {
            lamp = 2;
        }
        float px = 0, ps = b0 + 0.3f;                                       // number plate
        switch (lamp) {
            case 0 -> {
                float r = Math.min(H / 2f, 1.9f);
                f.octM(bez, 0, hw - r - 0.9f, t - r - 0.2f, r);
                f.octM(TAIL, 1, hw - r - 0.9f, t - r - 0.2f, r - 0.35f);
                f.octM(REVERSE, 2, hw - r - 0.9f, t - r - 0.2f, r * 0.3f);
            }
            case 1 -> {
                float r = Math.min(H / 2f, 1.7f), x = hw - r - 0.7f;
                for (float q : new float[]{x, x - 2 * r - 0.4f}) {
                    f.octM(bez, 0, q, t - r - 0.2f, r);
                    f.octM(TAIL, 1, q, t - r - 0.2f, r - 0.3f);
                }
                f.octM(REVERSE, 2, x - 2 * r - 0.4f, t - r - 0.2f, r * 0.35f);
            }
            case 2 -> {
                f.rectM(bez, 0, x1 - 2.8f, b0, x1, t);
                f.rectM(TAIL, 1, x1 - 2.5f, b0 + H * 0.36f, x1 - 0.3f, t - 0.3f);
                f.rectM(AMBER, 1, x1 - 2.5f, b0 + H * 0.2f, x1 - 0.3f, b0 + H * 0.34f);
                f.rectM(REVERSE, 1, x1 - 2.5f, b0 + 0.3f, x1 - 0.3f, b0 + H * 0.18f);
            }
            case 3 -> {
                float h = Math.min(H, 3f);
                f.rectM(bez, 0, x1 - 7f, t - h, x1, t);
                f.rectM(TAIL, 1, x1 - 4.8f, t - h + 0.3f, x1 - 1.5f, t - 0.3f);
                f.rectM(AMBER, 1, x1 - 1.3f, t - h + 0.3f, x1 - 0.3f, t - 0.3f);
                f.rectM(REVERSE, 1, x1 - 6.7f, t - h + 0.3f, x1 - 5f, t - 0.3f);
            }
            case 4 -> {
                float h = Math.min(H, 2.4f);
                f.rect(TAIL_DARK, 0, -x1, t - h, x1, t);
                f.rectM(TAIL, 1, x1 - 6.5f, t - h + 0.3f, x1 - 0.3f, t - 0.3f);
                f.rect(RED_LENS, 1, -x1 + 6.9f, t - h + 0.6f, x1 - 6.9f, t - 0.6f);
                f.rectM(REVERSE, 2, x1 - 6.5f, t - h + 0.3f, x1 - 5f, t - h + 1f);
                f.rect(BADGE, 2, -0.9f, t - h / 2 - 0.6f, 0.9f, t - h / 2 + 0.6f);
            }
            case 5 -> {                                                     // hooked: a bar with a leg down the outside
                f.rectM(TAIL_DARK, 0, x1 - 6f, t - 2.6f, x1, t);
                f.rectM(TAIL, 1, x1 - 5.7f, t - 1.1f, x1 - 0.3f, t - 0.3f);
                f.rectM(TAIL, 1, x1 - 1.3f, t - 2.4f, x1 - 0.3f, t - 1.1f);
                f.rectM(REVERSE, 1, x1 - 5.7f, t - 2.3f, x1 - 3.6f, t - 1.5f);
                f.rectM(AMBER, 1, x1 - 3.3f, t - 2.3f, x1 - 1.6f, t - 1.5f);
            }
            case 6 -> {
                f.rect(GLOSS_BLACK, 0, -x1, t - 1.7f, x1, t);
                f.rect(TAIL, 1, -x1 + 0.2f, t - 0.8f, x1 - 0.2f, t - 0.3f);
                f.rectM(TAIL, 1, x1 - 4.2f, t - 1.5f, x1 - 0.2f, t - 0.8f);
                f.rectM(REVERSE, 1, x1 - 6.4f, t - 1.5f, x1 - 4.6f, t - 1f);
            }
            case 7 -> {
                float h = Math.min(H, 4f);
                for (int i = 0; i < 3; i++) {
                    f.rectM(bez, 0, x1 - 1.7f - i * 2f, t - h, x1 - 0.1f - i * 2f, t);
                    f.rectM(TAIL, 1, x1 - 1.45f - i * 2f, t - h + 0.25f, x1 - 0.35f - i * 2f, t - 0.25f);
                }
                f.rectM(REVERSE, 1, x1 - 7.6f, t - h + 0.3f, x1 - 6.3f, t - h + 1.4f);
            }
            case 8 -> {
                f.rectM(bez, 0, x1 - 2.6f, t - 2.4f, x1 - 0.4f, t - 0.4f);
                f.rectM(TAIL, 1, x1 - 2.3f, t - 2.1f, x1 - 0.7f, t - 0.7f);
            }
            case 9 -> {                                                     // jet-age rockets in the fins
                float r = 1.5f, y = d.deck + Math.max(0.2f, d.fin * 0.35f), x = d.hw - 1f;
                for (int s = 1; s >= -1; s -= 2) {
                    pod(g, s * x, y, r, d.tail + 1f, r, d.tail - 1.4f, CHROME);
                    pod(g, s * x, y, r - 0.3f, d.tail - 1.4f, 0.4f, d.tail - 3.4f, TAIL);
                }
                f.octM(CHROME, 0, x1 - 2f, t - 1.8f, 1.4f);
                f.octM(REVERSE, 1, x1 - 2f, t - 1.8f, 1f);
            }
            case 10 -> {
                f.rectM(TAIL_DARK, 0, x1 - 4.4f, t - 3f, x1, t);
                for (int i = 0; i < 3; i++) {
                    for (int k = 0; k < 2; k++) {
                        f.rectM(i == 0 && k == 0 ? REVERSE : TAIL, 1, x1 - 4.1f + i * 1.4f, t - 2.75f + k * 1.4f, x1 - 3f + i * 1.4f, t - 1.65f + k * 1.4f);
                    }
                }
            }
            case 11 -> {
                float r = Math.min(H / 4f, 1.6f), x = hw - r - 0.7f;
                for (int i = 0; i < 2; i++) {
                    f.octM(bez, 0, x, t - r - 0.1f - i * 2 * r, r);
                    f.octM(TAIL, 1, x, t - r - 0.1f - i * 2 * r, r - 0.3f);
                }
            }
            default -> {                                                    // tall lamps, climbing the pillar on estates
                f.rectM(bez, 0, x1 - 2.4f, b0 + H * 0.2f, x1, t);
                f.rectM(TAIL, 1, x1 - 2.1f, b0 + H * 0.45f, x1 - 0.3f, t - 0.1f);
                f.rectM(REVERSE, 1, x1 - 2.1f, b0 + H * 0.24f, x1 - 0.3f, b0 + H * 0.42f);
                if (tall && d.rear == Rear.HATCH) {
                    for (int s = 1; s >= -1; s -= 2) {
                        float h = (d.glassTop - d.belt) * 0.62f, k = 0.62f, x = d.gBelt + 0.95f, xt = d.gBelt + (d.gTop - d.gBelt) * k + 0.95f, zt = d.backBase + (d.roofRear - d.backBase) * k;
                        g.hull(new float[][]{p(s * (x - 1.5f), d.belt, d.backBase - 0.35f), p(s * (x + 0.1f), d.belt, d.backBase - 0.35f), p(s * (x + 0.1f), d.belt, d.backBase + 0.6f), p(s * (x - 1.5f), d.belt, d.backBase + 0.6f),
                                p(s * (xt - 1.5f), d.belt + h, zt - 0.35f), p(s * (xt + 0.1f), d.belt + h, zt - 0.35f), p(s * (xt + 0.1f), d.belt + h, zt + 0.6f), p(s * (xt - 1.5f), d.belt + h, zt + 0.6f)}, TAIL);
                    }
                }
            }
        }
        bumper(g, d, f, low, -1);
        // plate, badge and boot line
        boolean spare = d.spareOnBack;
        if (d.bumper >= 1 && d.bumper <= 3 && H < 5.4f) {
            ps = b0 + 0.1f;
        }
        float pw = Math.min(2.6f, x1 - 7.4f);
        zp(g, d.tail, -1, spare ? hw - 9.4f : -2.6f, f.y0 + ps, spare ? hw - 4.6f : 2.6f, f.y0 + Math.min(ps + 2f, F - 0.2f), PLATE, 3);
        if (!spare && lamp != 4) {
            float r = 0.8f, bs = Math.min(F - 0.8f, ps + 3.1f);
            if (bs > ps + 2.4f) {
                f.rect(BADGE, 2, -r, bs - 0.55f, r, bs + 0.55f);
            }
        }
        if (d.rear == Rear.BED) {
            f.rect(PAINT_DARK, 0, -d.hw + 3.2f, F - 5f, d.hw - 3.2f, F - 4.7f);
            f.rect(GLOSS_BLACK, 1, -1.6f, F - 1.8f, 1.6f, F - 1f);
        } else if (d.rear == Rear.HATCH && d.is2("van")) {
            f.rect(PAINT_DARK, 0, -0.15f, 1.5f, 0.15f, F);                  // two back doors
        }
        // exhausts
        if (!d.electric) {
            float y = d.sill - 0.4f;
            boolean hot = d.is2("super") || d.is2("muscle") || d.is2("sport") || d.is2("roadster");
            if (hot && d.decade >= Design.E90) {
                for (int s = -1; s <= 1; s += 2) {
                    for (float x : new float[]{hw * 0.52f, hw * 0.52f + 2.1f}) {
                        pod(g, s * x, y + 1.2f, 0.95f, d.tail + 1, 0.95f, d.tail - 0.9f, EXHAUST);
                        octZ(g, s * x, y + 1.2f, 0.65f, d.tail - 0.9f, -1, GLOSS_BLACK, 0);
                    }
                }
            } else if (hot) {
                for (int s = -1; s <= 1; s += 2) {
                    pod(g, s * hw * 0.5f, y + 0.3f, 0.9f, d.tail + 3, 0.9f, d.tail - 1.6f, CHROME);
                }
            } else {
                b(g, hw * 0.45f, y - 0.2f, d.tail - 1.2f, hw * 0.45f + 1.4f, y + 0.9f, d.tail + 4, EXHAUST);
            }
        }
        spoiler(g, d);
        if (d.rear == Rear.HATCH) {
            // rear wiper and handle
            zp(g, d.tail, -1, spare ? -9f : -1.6f, f.y0 + F - 0.75f, spare ? -6f : 1.6f, f.y0 + F - 0.3f, d.chromeTrim ? CHROME : GLOSS_BLACK, 3);
        }
        if (spare) {
            MatrixStack ms = g.stack();
            ms.push();
            ms.translate(-1.5f * U, (d.sill + 9.4f) * U, (d.tail - 2.4f) * U);
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90f));
            g.wheel(1, Math.min(d.wr, 6.4f) * U, 4.4f * U, d.wheel, d.blackTrim ? GRILLE : SILVER);
            ms.pop();
        }
    }

    private static void spoiler(Gfx g, Design d) {
        float zt = tailBlock(d), y = d.deck, w = d.hw - 1.4f;
        if (d.rear == Rear.HATCH && d.spoiler > 0) {
            float x = d.gTop + 0.2f;                                        // off the back of the roof
            prismX(g, -x, x, new float[][]{{d.roofRear + 1.5f, d.roof - 0.7f}, {d.roofRear + 1.5f, d.roof + 0.1f}, {d.roofRear - 2.6f, d.roof + 0.3f}, {d.roofRear - 2.6f, d.roof - 0.4f}}, d.blackTrim ? GLOSS_BLACK : PAINT);
            return;
        }
        switch (d.spoiler) {
            case 1 -> prismX(g, -w, w, new float[][]{{zt + 0.5f, y - 0.1f}, {zt + 0.5f, y + 0.2f}, {zt - 1.2f, y + 1f}, {zt - 1.2f, y - 0.3f}}, d.decade >= Design.E90 ? PAINT : GLOSS_BLACK);
            case 2 -> prismX(g, -w, w, new float[][]{{zt + 5f, y - 0.1f}, {zt + 5f, y + 0.1f}, {zt - 1f, y + 2f}, {zt - 1f, y - 0.4f}}, PAINT);
            case 3, 5 -> {
                for (int s = -1; s <= 1; s += 2) {
                    b(g, s * (w - 2.4f) - 0.7f, y - 0.1f, zt + 0.4f, s * (w - 2.4f) + 0.7f, y + 2.6f, zt + 2.4f, PAINT);
                }
                prismX(g, -w, w, new float[][]{{zt + 3.4f, y + 2.5f}, {zt + 3.4f, y + 3f}, {zt - 0.8f, y + 3.6f}, {zt - 0.8f, y + 3f}}, PAINT);
            }
            case 4 -> {
                for (int s = -1; s <= 1; s += 2) {
                    postM(g, new float[]{6, y - 0.1f, zt + 2.6f}, new float[]{6, y + 5f, zt + 1.2f}, 0.6f, 2f, GLOSS_BLACK);
                    b(g, s * (w + 0.4f) - 0.25f, y + 3.6f, zt - 2.6f, s * (w + 0.4f) + 0.25f, y + 6.2f, zt + 2f, CARBON);
                }
                prismX(g, -w - 0.2f, w + 0.2f, new float[][]{{zt + 1.8f, y + 4.8f}, {zt + 1.8f, y + 5.3f}, {zt - 2.4f, y + 5.9f}, {zt - 2.4f, y + 5.4f}}, CARBON);
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ extras

    private static void extras(Gfx g, Design d) {
        float x1 = d.gTop + 0.7f - d.bevel, rz0 = d.roofRear + 1.5f, rz1 = d.wsTop - 3f;
        if (d.louvres || d.rear == Rear.MID) {
            // slats down the back: over the rear screen of a muscle car, or the engine of a supercar
            int n = d.rear == Rear.MID ? 6 : 5;
            float ya = d.glassTop, za = d.rear == Rear.MID ? d.cabRear : d.roofRear, yb = d.deck, zb = d.backBase;
            if (d.rear == Rear.MID) {
                ya = d.deck + (d.glassTop - d.deck) * 0.55f;
                facePlate(g, UNDER, 0, new float[]{0, 1, -1}, new float[]{-d.gTop, ya - 0.5f, za}, new float[]{d.gTop, ya - 0.5f, za}, new float[]{d.gBelt - 1, yb, zb}, new float[]{-d.gBelt + 1, yb, zb});
            }
            for (int i = 0; i < n; i++) {
                float t0 = (i + 0.1f) / n, z = za + (zb - za) * t0, y = ya + (yb - ya) * t0, x = (d.gTop + (d.gBelt - d.gTop) * t0) - 1f, dz = (zb - za) / n;
                prismX(g, -x, x, new float[][]{{z, y - 0.2f}, {z, y + 0.35f}, {z + dz * 0.75f, y + 0.15f}, {z + dz * 0.75f, y - 0.35f}}, d.rear == Rear.MID && d.decade <= Design.E80 ? PAINT : GLOSS_BLACK);
            }
        }
        if (d.roofRack) {
            float y = d.roof;
            bm(g, x1 - 1.4f, y - 0.1f, rz0, x1 - 0.7f, y + 1.3f, rz1, d.decade <= Design.E70 ? CHROME : GLOSS_BLACK);
            for (float t : new float[]{0.15f, 0.5f, 0.85f}) {
                float z = rz0 + (rz1 - rz0) * t;
                b(g, -x1 + 1f, y + 0.8f, z - 0.4f, x1 - 1f, y + 1.3f, z + 0.4f, d.decade <= Design.E70 ? CHROME : GLOSS_BLACK);
            }
        }
        if (d.lightPods) {
            for (float x : new float[]{-7.5f, -2.6f, 2.6f, 7.5f}) {
                pod(g, x, d.roof + 1.7f, 1.5f, d.wsTop - 2.6f, 1.5f, d.wsTop - 0.8f, GLOSS_BLACK);
                octZ(g, x, d.roof + 1.7f, 1.15f, d.wsTop - 0.8f, 1, LAMP, 0);
            }
        }
        if (d.snorkel) {
            b(g, -d.hw - 1.1f, d.hood0 - 3f, d.cowl + 1.2f, -d.hw + 0.1f, d.hood0 - 1f, d.cowl + 3.2f, GLOSS_BLACK);
            g.bar((-d.hw - 0.3f) * U, (d.hood0 - 2f) * U, (d.cowl + 2f) * U, (-d.gTop - 1.9f) * U, (d.roof + 1f) * U, (d.wsTop + 0.6f) * U, 1.3f * U, 1.3f * U, GLOSS_BLACK);
            b(g, -d.gTop - 2.7f, d.roof + 0.6f, d.wsTop - 0.4f, -d.gTop - 1f, d.roof + 2.6f, d.wsTop + 2f, GLOSS_BLACK);
        }
        if (d.visor) {
            prismX(g, -d.gTop - 0.4f, d.gTop + 0.4f, new float[][]{{d.wsTop - 0.5f, d.glassTop + 0.3f}, {d.wsTop - 0.5f, d.glassTop + 0.8f}, {d.wsTop + 3.4f, d.glassTop - 1f}, {d.wsTop + 3.4f, d.glassTop - 1.4f}}, PAINT);
        }
        if (d.antenna && d.rear != Rear.OPEN && d.rear != Rear.BED) {
            if (d.decade >= Design.E00) {
                prismX(g, -0.4f, 0.4f, new float[][]{{d.roofRear + 3.6f, d.roof - 0.4f}, {d.roofRear + 3.4f, d.roof - 0.3f}, {d.roofRear + 1.8f, d.roof + 1.2f}, {d.roofRear + 1.6f, d.roof - 0.6f}}, GLOSS_BLACK);
            } else {
                b(g, d.hw - 2.6f, d.deck, d.cabRear - 4f, d.hw - 2.3f, d.deck + 8f, d.cabRear - 3.7f, GLOSS_BLACK);
            }
        }
        if (d.taxiSign) {
            float z = (d.wsTop + d.roofRear) / 2f;
            prismZ(g, z - 1.4f, z + 1.4f, new float[][]{{-4f, d.roof - 0.1f}, {4f, d.roof - 0.1f}, {3.2f, d.roof + 2.6f}, {-3.2f, d.roof + 2.6f}}, TAXI_SIGN);
            if (d.brand != com.motorworks.CarType.Brand.EASTWICK) {
                xpM(g, d.hw, d.rA + d.arch + 0.8f, d.archTop + 0.2f, d.fA - d.arch - 0.8f, d.archTop + 1.8f, CHECKER, 1);
            }
        }
        if (d.rear == Rear.MID || d.is2("sport") && d.decade >= Design.E10) {
            // side skirts and a rear diffuser
            bm(g, d.hw - 0.4f, d.sill - 0.4f, d.rA + d.arch + 0.4f, d.hw + 0.7f, d.sill + 0.5f, d.fA - d.arch - 0.4f, CARBON);
            for (float x : new float[]{-4.5f, -1.5f, 1.5f, 4.5f}) {
                b(g, x - 0.2f, d.sill - 0.4f, d.tail - 0.8f, x + 0.2f, d.sill + 1.4f, d.tail + 2f, CARBON);
            }
        }
    }

    private static void mirrors(Gfx g, Design d) {
        if (d.decade <= Design.E30 || d.vintage) {
            return;
        }
        int cap = d.decade <= Design.E70 ? CHROME : d.blackTrim || d.decade == Design.E80 ? GLOSS_BLACK : PAINT;
        boolean big = d.is2("pickup") || d.is2("van") || d.is2("suv") || d.is2("offroad");
        float x = d.hw * U, y = (d.belt + 0.4f) * U, z = (d.cowl - 2f) * U;
        if (d.decade == Design.FUTURE) {
            g.mirrors(x, y, z, 0.10f, 0.02f, 0.10f, 0.05f, 0.03f, 10f, GLOSS_BLACK);        // camera pods
        } else if (d.decade <= Design.E60) {
            g.mirrors(x, y, z, 0.08f, 0.05f, 0.12f, 0.10f, 0.02f, 22f, cap);
        } else if (big) {
            g.mirrors(x, y, z, 0.15f, 0.06f, 0.17f, 0.22f, 0.04f, 22f, cap);
        } else {
            g.mirrors(x, y, z, 0.11f, 0.05f, 0.18f, 0.115f, 0.033f, 24f, cap);
        }
    }

    // ------------------------------------------------------------------ inside

    private static void interior(Gfx g, Design d) {
        float row = d.rows[0] * U, in = d.inner();
        boolean open = d.rear == Rear.OPEN || d.is2("hotrod");
        Cab c = new Cab();
        c.z1 = Math.min(row + 14.8f * U, d.cowl * U - 0.01f);
        c.z0 = d.rear == Rear.HATCH ? (tailBlock(d) + 0.9f) * U : d.cabRear * U;
        c.yFloor = (float) d.floor;
        c.yBelt = d.belt * U;
        c.w = in;
        c.yHead = open ? 0 : d.glassTop * U;
        c.hz0 = d.roofRear * U + 0.02f;
        c.hz1 = d.wsTop * U - 0.04f;
        c.hw = (d.gTop - 0.35f) * U;
        c.dashTop = Math.min(d.belt * U + 0.03f, (float) d.cushion + 0.76f);
        if (Math.abs(c.dashTop - c.yBelt + 0.046f) < 0.014f) {
            c.dashTop = c.yBelt - 0.030f;                                            // never quite level with the door cards
        }
        c.cushionTop = (float) d.cushion;
        c.seatX = new float[]{d.seatX, -d.seatX};
        c.seatRows = new float[d.rows.length];
        for (int i = 0; i < c.seatRows.length; i++) {
            c.seatRows[i] = d.rows[i] * U;
        }
        float[] s = controls(d);
        c.steerX = s[0];
        c.steerY = s[1];
        c.steerZ = s[2];
        c.tilt = s[3];
        c.seatMat = new int[]{LEATHER, SEAT, CALIPER, BUS_SEAT}[d.seatMat];
        c.accent = d.woodSides || d.is2("lux") || d.is2("limo") || d.is2("exec") && d.decade <= Design.E90 ? WOOD : d.is2("super") || d.is2("muscle") ? CARBON : d.decade >= Design.E10 ? GLOSS_BLACK : SILVER;
        c.headrests = d.decade >= Design.E70;
        c.painted = d.decade <= Design.E60;
        cabin(g, c);
        // the shelf between the dash and a windscreen that reaches further forward
        if (d.cowl * U - c.z1 > 0.03f) {
            g.box(-in + 0.062f, c.dashTop - 0.05f, c.z1 - 0.04f, in - 0.062f, c.dashTop - 0.005f, (d.cowl - 0.3f) * U, c.painted ? PAINT_DARK : DASHPAD);
        }
        if (d.rear == Rear.NOTCH || d.rear == Rear.FAST) {
            yp(g, d.deck, -d.gBelt + 1.2f, d.backBase + 0.6f, d.gBelt - 1.2f, d.cabRear, d.rear == Rear.FAST ? CARPET : DOORCARD, 0);     // parcel shelf / load bay
        }
        if (d.rear == Rear.HATCH) {
            // boxes over the rear wheels
            float gut = (d.hw - d.ww - 0.6f) * U, y1 = Math.max((float) d.floor + 0.02f, d.archTop * U + 0.02f);
            g.boxM(gut - 1.3f * U, (float) d.floor - 0.02f, (d.rA - d.arch - 0.5f) * U, in + 0.01f, y1, (d.rA + d.arch + 0.5f) * U, CARPET);
            if (d.is2("van")) {
                g.box(-in, (float) d.floor, (d.cabRear - 0.8f) * U, in, d.belt * U, d.cabRear * U, DOORCARD);                        // bulkhead behind the seats
            }
        }
    }

    // ===================================================================== pre-war cars and hot rods
    // A narrow body and a long tapering bonnet behind an upright radiator, with separate wings over the wheels joined by
    // running boards. Hot rods lose the wings and bonnet sides, and gain a chromed engine.

    private static void vintage(Gfx g, Design d) {
        boolean rod = d.is2("hotrod");
        float hw = d.hw, in = hw - 3f, y0 = d.sill, bl = d.belt, z1 = d.cowl, zr = d.cabRear, gt = d.glassTop;
        float rad = d.nose - 1.6f, nh = 6.4f, ny = bl + (rod ? -0.6f : 0.4f), ry = y0 + 1f;
        // chassis
        bm(g, 5.5f, y0 - 0.8f, d.tail + 2, 7f, y0 + 0.8f, d.nose, GLOSS_BLACK);
        // cabin walls, back
        bm(g, in, y0, zr, hw, bl, z1, PAINT);
        b(g, -in, y0, zr, in, gt, zr + 1.2f, PAINT);
        b(g, -hw, y0, zr - 0.1f, hw, bl, zr + 0.6f, PAINT);
        // scuttle and bonnet
        float zs = z1 + 2.5f, rb = rad - 0.15f;
        taper(g, z1, new float[][]{{-hw, y0}, {hw, y0}, {hw, bl}, {-hw, bl}}, zs, new float[][]{{-hw + 2.5f, y0}, {hw - 2.5f, y0}, {hw - 2.8f, bl}, {-hw + 2.8f, bl}}, PAINT);
        if (!rod) {
            taper(g, zs, new float[][]{{-hw + 2.8f, ry}, {hw - 2.8f, ry}, {hw - 2.8f, bl - 2}, {-hw + 2.8f, bl - 2}}, rad, new float[][]{{-nh, ry}, {nh, ry}, {nh, ny - 2}, {-nh, ny - 2}}, PAINT);
            taper(g, zs, new float[][]{{-hw + 2.8f, bl - 2}, {hw - 2.8f, bl - 2}, {hw - 5.5f, bl}, {-hw + 5.5f, bl}}, rad, new float[][]{{-nh, ny - 2}, {nh, ny - 2}, {nh - 2.4f, ny}, {-nh + 2.4f, ny}}, PAINT);
            // louvres in the bonnet sides
            int n = 7;
            for (int i = 0; i < n; i++) {
                float t = 0.2f + 0.6f * i / (n - 1), z = zs + (rad - zs) * t, x = (hw - 2.8f) + (nh - hw + 2.8f) * t;
                for (int s = 1; s >= -1; s -= 2) {
                    b(g, Math.min(s * (x - 0.3f), s * (x + 0.12f)), ry + 3f, z - 0.25f, Math.max(s * (x - 0.3f), s * (x + 0.12f)), bl - 3.4f, z + 0.25f, PAINT_DARK);
                }
            }
            g.bar(0, (bl + 0.1f) * U, zs * U, 0, (ny + 0.1f) * U, rad * U, 0.4f * U, 0.4f * U, CHROME);
        } else {
            // a bare V8: block, heads, stacks and headers
            float za = zs + 1, zb = rad - 1.5f;
            b(g, -3.2f, ry, za, 3.2f, bl - 5, zb, GLOSS_BLACK);
            bm(g, 2.4f, bl - 6.4f, za + 0.6f, 5.2f, bl - 4.4f, zb - 0.6f, CHROME);
            b(g, -2.2f, bl - 5, za + 2, 2.2f, bl - 2.4f, zb - 2, SILVER);
            for (int i = 0; i < 4; i++) {
                float z = za + 1.4f + (zb - za - 2.8f) * i / 3f;
                bm(g, 0.5f, bl - 2.4f, z - 0.6f, 1.7f, bl + 0.6f, z + 0.6f, CHROME);
                bm(g, 5.2f, ry + 1.6f, z - 0.4f, 7.6f, ry + 2.6f, z + 0.4f, CHROME);
            }
            bm(g, 7.2f, ry + 0.6f, zr - 1, 8.8f, ry + 2f, zb - 1, CHROME);
        }
        // radiator shell and grille
        taper(g, rb, new float[][]{{-nh, ry - 0.6f}, {nh, ry - 0.6f}, {nh, ny - 1.8f}, {-nh, ny - 1.8f}}, d.nose, new float[][]{{-nh + 1.2f, ry - 0.6f}, {nh - 1.2f, ry - 0.6f}, {nh - 0.4f, ny - 1.8f}, {-nh + 0.4f, ny - 1.8f}}, rod ? PAINT : CHROME);
        taper(g, rb, new float[][]{{-nh, ny - 1.8f}, {nh, ny - 1.8f}, {nh - 2f, ny + 0.5f}, {-nh + 2f, ny + 0.5f}}, d.nose, new float[][]{{-nh + 0.4f, ny - 1.8f}, {nh - 0.4f, ny - 1.8f}, {nh - 2.2f, ny + 0.3f}, {-nh + 2.2f, ny + 0.3f}}, rod ? PAINT : CHROME);
        zp(g, d.nose, 1, -nh + 1.8f, ry, nh - 1.8f, ny - 1.8f, d.grille == 2 ? EGG : d.grille == 13 ? MESH : d.grille == 1 ? GRILLE_H : GRILLE_V, 0);
        zp(g, d.nose, 1, -0.2f, ry, 0.2f, ny - 1.8f, CHROME, 1);
        zp(g, d.nose, 1, -0.9f, ny - 1.6f, 0.9f, ny - 0.4f, BADGE, 1);
        if (d.ornament) {
            b(g, -0.3f, ny + 0.4f, d.nose - 1f, 0.3f, ny + 2.2f, d.nose - 0.4f, CHROME);
            b(g, -0.8f, ny + 1.4f, d.nose - 1.6f, 0.8f, ny + 1.8f, d.nose - 0.6f, CHROME);
        }
        // headlamps on a bar
        float ly = y0 + 8.2f, lx = nh + 2.6f, lz = d.nose - 2.1f;
        bm(g, nh - 1, ly - 0.4f, lz - 0.4f, lx, ly + 0.4f, lz + 0.4f, CHROME);
        for (int s = 1; s >= -1; s -= 2) {
            pod(g, s * lx, ly, 1f, lz - 2.2f, 2.3f, lz, rod || d.chromeTrim ? CHROME : PAINT);
            pod(g, s * lx, ly, 2.3f, lz, 2.3f, lz + 1.2f, CHROME);
            octZ(g, s * lx, ly, 1.85f, lz + 1.2f, 1, LAMP, 0);
            octZ(g, s * lx, ly, 0.6f, lz + 1.2f, 1, LENS, 1);
        }
        // roof and pillars
        float x0 = d.gTop + 1f, x1 = x0 - 1.8f;
        int rm = d.roofMat == 1 ? GLOSS_BLACK : d.softTop ? VINYL : PAINT;
        prismZ(g, zr, d.wsTop + 0.4f, new float[][]{{-x0, gt}, {x0, gt}, {x1, d.roof}, {-x1, d.roof}}, rm);
        pillar(g, d, bl - 0.05f, z1 - 1.5f, z1, d.wsTop - 1.5f, d.wsTop, 1.7f, PAINT);
        if (!rod || d.rows.length > 1) {
            pillar(g, d, bl - 0.05f, d.bPil - 1.9f, d.bPil, d.bPil - 1.9f, d.bPil, 1.7f, PAINT);
        }
        pillar(g, d, bl - 0.05f, zr, zr + 3f, zr, zr + 3f, 2f, PAINT);
        xpM(g, hw, zr, bl - 0.6f, z1, bl - 0.1f, d.twoTone ? GLOSS_BLACK : PAINT_DARK, 1);
        for (com.motorworks.CarType.Door dr : d.doorList()) {
            float a = dr.zr * 16f, z = dr.zf * 16f;
            xpM(g, hw, a - 0.15f, y0 + 1, a + 0.15f, bl - 0.6f, PAINT_DARK, 1);
            xpM(g, hw, z - 0.15f, y0 + 1, z + 0.15f, bl - 0.6f, PAINT_DARK, 1);
            xpM(g, hw, a + 1, bl - 2.6f, a + 3.2f, bl - 2.1f, CHROME, 2);
        }
        // the tail: a trunk (or a bobbed tank on a rod), spare wheel, plate and lamps
        if (rod) {
            taper(g, d.tail + 1.5f, new float[][]{{-6, y0 + 2}, {6, y0 + 2}, {5.4f, bl - 4}, {-5.4f, bl - 4}}, zr, new float[][]{{-hw + 1, y0}, {hw - 1, y0}, {hw - 1, bl}, {-hw + 1, bl}}, PAINT);
        } else {
            taper(g, d.tail + 3f, new float[][]{{-hw + 1.6f, y0 + 1}, {hw - 1.6f, y0 + 1}, {hw - 2.4f, bl - 4.5f}, {-hw + 2.4f, bl - 4.5f}}, zr, new float[][]{{-hw + 0.4f, y0}, {hw - 0.4f, y0}, {hw - 0.8f, bl - 0.4f}, {-hw + 0.8f, bl - 0.4f}}, d.twoTone ? GLOSS_BLACK : PAINT);
            MatrixStack ms = g.stack();
            ms.push();
            ms.translate(0, (y0 + 7.2f) * U, (d.tail + 1.6f) * U);
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90f));
            g.wheel(1, 5.4f * U, 3.4f * U, d.wheel, SILVER);
            ms.pop();
        }
        // wings: five flat facets over each wheel
        int wm = d.twoTone ? GLOSS_BLACK : PAINT;
        if (!rod) {
            wing(g, d.fA, d.wr, wm, 12.4f, true, y0);
            wing(g, d.rA, d.wr, wm, 12.4f, false, y0);
            float a = d.rA + d.wr + 2.4f, c = d.fA - d.wr - 3.6f;
            bm(g, hw - 1, y0 - 0.9f, a, 16f, y0 + 0.1f, c, GLOSS_BLACK);
            for (float x : new float[]{13.2f, 14.2f, 15.2f}) {
                ypM(g, y0 + 0.1f, x, a, x + 0.35f, c, CHROME, 0);
            }
            b(g, -14.5f, y0, d.nose + 1.2f, 14.5f, y0 + 1.5f, d.nose + 2.2f, CHROME);
            bm(g, 5.6f, y0, d.nose - 1, 6.6f, y0 + 1.2f, d.nose + 1.4f, CHROME);
            b(g, -14f, y0, d.tail - 2.6f, 14f, y0 + 1.5f, d.tail - 1.6f, CHROME);
            bm(g, 5.6f, y0, d.tail - 1.8f, 6.6f, y0 + 1.2f, d.tail + 3, CHROME);
            zp(g, d.nose + 2.2f, 1, -2.3f, y0 - 0.2f, 2.3f, y0 + 1.6f, PLATE, 0);
        } else {
            b(g, -13f, d.wr - 0.7f, d.fA - 0.7f, 13f, d.wr + 0.7f, d.fA + 0.7f, CHROME);       // beam axle
            zp(g, d.nose, 1, -2.3f, y0 - 1.4f, 2.3f, y0 + 0.4f, PLATE, 0);
        }
        float tx = rod ? 5 : 10.5f, ty = y0 + 4.4f, tz = rod ? d.tail + 1.5f : d.tail + 3f;
        for (int s = 1; s >= -1; s -= 2) {
            pod(g, s * tx, ty, 1.2f, tz + 1f, 1.2f, tz - 1f, CHROME);
            octZ(g, s * tx, ty, 0.9f, tz - 1f, -1, TAIL, 0);
        }
        b(g, -9.8f, y0 + 1.2f, tz - 1.2f, -5.2f, y0 + 1.4f, tz + 0.4f, CHROME);
        zp(g, tz - 1.2f, -1, -9.8f, y0 + 1.2f, -5.2f, y0 + 3f, PLATE, 0);
        b(g, 4, y0 - 1.4f, d.tail - 0.5f, 5.2f, y0 - 0.3f, zr, EXHAUST);
    }

    private static void wing(Gfx g, float zc, float r, int m, float x0, boolean front, float y0) {
        float R = r + 1.3f, t = 1f, cy = r;
        // angles from behind the wheel up and over to the front
        double[] a = front ? new double[]{-28, 18, 58, 98, 138, 168} : new double[]{12, 42, 82, 122, 162, 198};
        for (int i = 0; i + 1 < a.length; i++) {
            double p = Math.toRadians(front ? 180 - a[i] - 8 : a[i]), q = Math.toRadians(front ? 180 - a[i + 1] - 8 : a[i + 1]);
            float zp = (float) Math.cos(p), yp = (float) Math.sin(p), zq = (float) Math.cos(q), yq = (float) Math.sin(q);
            prismXM(g, x0 - 2.4f, 16f, new float[][]{{zc + zp * R, cy + yp * R}, {zc + zp * (R + t), cy + yp * (R + t)}, {zc + zq * (R + t), cy + yq * (R + t)}, {zc + zq * R, cy + yq * R}}, m);
        }
    }
}
