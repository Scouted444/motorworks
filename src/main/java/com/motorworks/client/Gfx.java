package com.motorworks.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import com.motorworks.Palette;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Tiny immediate-mode mesh builder. Every face is textured from the car atlas (one 16 x 16 pixel-art tile per material,
 * mapped one texel per model pixel) and carries per-vertex normals for vanilla's entity lighting.
 *
 * Glass is collected while the model is built and drawn by {@link #finish()} after all opaque geometry, because the
 * translucent buffer must come last (fetching it flushes the opaque one). Callers must call {@link #finish()} once.
 */
final class Gfx {
    // Paint materials (use the car's colour)
    static final int PAINT = -1, PAINT_DARK = -2, PAINT_LIGHT = -3;
    // Fixed materials, row 1 of the palette: code = 16 + column
    static final int GLASS = 16, TIRE = 17, RIM = 18, HEADLIGHT = 19, TAILLIGHT = 20, TRIM = 21, CHROME = 22,
            INTERIOR = 23, SEAT = 24, AMBER = 25, PLATE = 26, EXHAUST = 27, UNDER = 28, LINER = 29, DASH = 30, STEER = 31,
            // row 4: interior materials
            HEADLINER = 64, CARPET = 65, DOORCARD = 66, LEATHER = 67, DASHPAD = 68, WOOD = 69, SILVER = 70, GAUGE = 71,
            // row 5: detail materials
            CALIPER = 80, LENS = 81, DRL = 82, CARBON = 83, SIDEWALL = 84, GRILLE = 85, TAIL_DARK = 86, REVERSE = 87,
            GLOSS_BLACK = 88, BADGE = 89, MIRROR = 90, PLATE_TEXT = 91, DISC = 92, RED_LENS = 93, WIPER = 94, MESH = 95,
            // row 6: liveries and special lamps
            CHECKER = 96, TAXI_SIGN = 97, WHITE = 98, BAR_RED = 99, BAR_BLUE = 100, BAR_OFF = 101, TREAD = 102,
            NEON_GLOW = 103, ROUND_LAMP = 104, LED_LAMP = 105, LED_TAIL = 106, SCREEN = 107,
            // not a tile: the dash centre screen, drawn as a plain display or (modern cars) the glowing touchscreen
            CENTER_SCREEN = 108,
            HEAD_UNIT = 109, SCREEN_DARK = 110,
            // not a tile: the instrument cluster (analogue dials, or a digital display in modern cars)
            CLUSTER = 111,
            // 70s: padded vinyl roof covering, AM/FM radio face
            VINYL = 112, RADIO_DIAL = 113,
            // a lit indicator lens
            AMBER_LIT = 114,
            // green vinyl bus benches; a lettered sign board (SCHOOL BUS)
            BUS_SEAT = 120, SIGN = 121,
            // showroom cars: grille patterns, and lamp lenses that work at any shape and size
            GRILLE_V = 122, GRILLE_H = 123, EGG = 124, LAMP = 125, TAIL = 126, HONEYCOMB = 127,
            // a rubber floor mat
            FLOOR_MAT = 115,
            // number plate styles 1-4 (style 0 is PLATE)
            PLATE_YELLOW = 116, PLATE_BLACK = 117, PLATE_BLUE = 118, PLATE_GREEN = 119;

    /** Material code meaning "draw nothing". */
    static final int NONE = Integer.MIN_VALUE;

    static float[] newell(float[][] v) {
        float nx = 0, ny = 0, nz = 0;
        for (int i = 0; i < v.length; i++) {
            float[] p = v[i], q = v[(i + 1) % v.length];
            nx += (p[1] - q[1]) * (p[2] + q[2]);
            ny += (p[2] - q[2]) * (p[0] + q[0]);
            nz += (p[0] - q[0]) * (p[1] + q[1]);
        }
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-7f) {
            return null;
        }
        return new float[]{nx / len, ny / len, nz / len};
    }

    private final MatrixStack ms;
    private final VertexConsumerProvider vcp;
    private final Identifier texture;
    private VertexConsumer solid;
    private final int light;
    private final int overlay;
    private final int color;
    private final boolean lampsOn;
    private final boolean braking;
    private final List<Object[]> deferredGlass = new ArrayList<>();
    /** Animation clock in ticks (age + partial tick) and whether the emergency light bar is running. */
    private float time;
    private boolean beacons;

    /** Model year (CarSpec era), window tint level and brand badge colour for this car. */
    private int era = 1, tintLevel, badgeRgb = 0xD6D9DE;

    /** 70s: a vinyl roof (on the body styles that had one) and whitewall tyres. */
    private boolean vinylRoof, whitewalls;

    /** Indicators: which side is flashing (CarEntity.SIGNAL_*), and whether this is the "on" half of the blink. */
    private int signal;
    private boolean blinkOn, forceGlow;
    private Matrix4f carFrameInverse;

    /** Call while the matrix stack is in the car's own frame (before the body leans), so lamps know their side. */
    void setSignals(int signal, boolean blinkOn) {
        this.signal = signal;
        this.blinkOn = blinkOn;
        this.carFrameInverse = signal != 0 ? new Matrix4f(ms.peek().getPositionMatrix()).invert() : null;
    }

    /** Whether a lamp quad is on a side whose indicator is lit right now. */
    private boolean signalLit(Matrix4f pos, float[][] v) {
        if (signal == 0 || !blinkOn || carFrameInverse == null) {
            return false;
        }
        if (signal == 3) {
            return true;
        }
        float x = 0, y = 0, z = 0;
        for (float[] p : v) {
            x += p[0];
            y += p[1];
            z += p[2];
        }
        org.joml.Vector4f c = new org.joml.Vector4f(x / v.length, y / v.length, z / v.length, 1f);
        pos.transform(c);
        carFrameInverse.transform(c);
        boolean left = c.x > 0;                             // +x is the car's left
        return signal == 1 ? left : !left;
    }

    void setSeventies(boolean vinylRoof, boolean whitewalls) {
        this.vinylRoof = vinylRoof;
        this.whitewalls = whitewalls;
    }

    /** Test harness only: sees every box drawn (always null in game). */
    static java.util.function.Consumer<float[]> harnessLog;

    void setSpec(int era, int tintLevel, int badgeRgb) {
        this.era = era;
        this.tintLevel = tintLevel;
        this.badgeRgb = badgeRgb;
    }

    int era() {
        return era;
    }

    /** Showroom cars choose every material themselves, so the model-year swaps (chrome, lamp shapes) don't apply. */
    boolean literal;

    /** Are the lamps lit (pop-up headlamps rise for this)? */
    boolean lampsOn() {
        return lampsOn;
    }

    /** Is the paint pale enough that stripes and lettering on it should be dark? */
    boolean palePaint() {
        int c = Palette.rgb(color);
        return ((c >> 16) & 255) * 3 + ((c >> 8) & 255) * 6 + (c & 255) > 1500;
    }

    /** Where the live displays sit (model space + the transform they were built under), for DashScreen. */
    Matrix4f screenMatrix, clusterMatrix;
    float[] screenRect, clusterRect;            // {x0, y0, x1, y1, z} with the face looking towards -z (the driver)

    void markScreen(float x0, float y0, float x1, float y1, float z) {
        screenMatrix = new Matrix4f(ms.peek().getPositionMatrix());
        screenRect = new float[]{x0, y0, x1, y1, z};
    }

    void markCluster(float x0, float y0, float x1, float y1, float z) {
        clusterMatrix = new Matrix4f(ms.peek().getPositionMatrix());
        clusterRect = new float[]{x0, y0, x1, y1, z};
    }

    VertexConsumerProvider consumers() {
        return vcp;
    }

    Identifier texture() {
        return texture;
    }

    void setAnimation(float time, boolean beacons) {
        this.time = time;
        this.beacons = beacons;
    }

    /** Light-bar halves alternate four times a second while running; when off they show the unlit lens. */
    private int effective(int mat) {
        if (mat == CENTER_SCREEN) {
            return era == 2 ? SCREEN : GAUGE;
        }
        if (mat == CLUSTER) {
            return era == 2 ? SCREEN_DARK : GAUGE;
        }
        if (literal) {
            return mat == HEAD_UNIT && era == 3 ? RADIO_DIAL : mat;
        }
        // model years: 70s and 80s cars get chrome trim and round sealed-beam lamps; modern ones blacked-out trim and LEDs
        if (era == 3) {
            if (mat == TRIM || mat == DRL || mat == SILVER) return CHROME;
            if (mat == HEADLIGHT) return ROUND_LAMP;
            if (mat == HEAD_UNIT) return RADIO_DIAL;
        } else if (era == 0) {
            if (mat == TRIM || mat == DRL) return CHROME;
            if (mat == HEADLIGHT) return ROUND_LAMP;
        } else if (era == 2) {
            if (mat == CHROME) return GLOSS_BLACK;
            if (mat == HEADLIGHT) return LED_LAMP;
            if (mat == TAILLIGHT) return LED_TAIL;
        }
        if (mat == BAR_RED || mat == BAR_BLUE) {
            boolean redPhase = ((int) (time / 5f) & 1) == 0;
            boolean on = beacons && (mat == BAR_RED) == redPhase;
            return on ? mat : BAR_OFF;
        }
        return mat;
    }
    Gfx(MatrixStack ms, VertexConsumerProvider vcp, Identifier texture, int light, int overlay, int color, boolean lampsOn, boolean braking) {
        this.ms = ms;
        this.vcp = vcp;
        this.texture = texture;
        this.solid = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(texture));
        this.light = light;
        this.overlay = overlay;
        this.color = color;
        this.lampsOn = lampsOn;
        this.braking = braking;
    }

    MatrixStack stack() {
        return ms;
    }

    // ------------------------------------------------------------------ core

    /** Packed RGB tint for a material: the dye colour (darkened or lightened) for paint, white for everything else. */
    private int tint(int mat) {
        if (mat == BADGE) {
            return badgeRgb;
        }
        if (mat == GLASS) {
            int v = new int[]{255, 120, 60}[Math.max(0, Math.min(2, tintLevel))];
            return (v << 16) | (v << 8) | v;
        }
        if (mat >= 0) {
            return 0xFFFFFF;
        }
        int c = Palette.rgb(color);
        float r = (c >> 16) & 255, gg = (c >> 8) & 255, b = c & 255;
        if (mat == PAINT_DARK) {
            r *= 0.62f;
            gg *= 0.62f;
            b *= 0.62f;
        } else if (mat == PAINT_LIGHT) {
            r = Math.min(255f, r * 1.18f + 12f);
            gg = Math.min(255f, gg * 1.18f + 12f);
            b = Math.min(255f, b * 1.18f + 12f);
        }
        return ((int) r << 16) | ((int) gg << 8) | (int) b;
    }

    /** In reverse gear (white lamps at the back); someone's driving (daytime running lights). */
    boolean reversing, running;

    private int lightFor(int mat) {
        if ((mat == TAILLIGHT || mat == LED_TAIL || mat == TAIL) && lampsOn && !braking && !forceGlow) {
            return Math.max(light & 0xFFFF, 9 << 4) | light & 0xFFFF0000;    // tail lamps glow; brake lamps blaze
        }
        if (mat == REVERSE && reversing || mat == DRL && running) {
            return LightmapTextureManager.MAX_LIGHT_COORDINATE;
        }
        boolean glow = forceGlow || mat == BAR_RED || mat == BAR_BLUE || mat == TAXI_SIGN && lampsOn
                || ((mat == HEADLIGHT || mat == ROUND_LAMP || mat == LED_LAMP || mat == DRL || mat == LAMP || mat == LENS && literal) && lampsOn)
                || ((mat == TAILLIGHT || mat == LED_TAIL || mat == TAIL) && (lampsOn || braking))
                || mat == SCREEN || mat == SCREEN_DARK || mat == HEAD_UNIT || mat == RADIO_DIAL
                || (mat == RED_LENS && braking);
        return glow ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light;
    }

    /** Quad with one normal per vertex. */
    /** Number plates drawn so far: {position matrix, corners, facing (+1 front / -1 back)}; the renderer letters them. */
    final java.util.List<Object[]> plates = new java.util.ArrayList<>();
    /** Sign boards drawn so far (same layout as plates); the renderer letters them. */
    final java.util.List<Object[]> signs = new java.util.ArrayList<>();

    /** The car's number plate style (0 classic .. 4 green). */
    int plateStyle;

    /**
     * Door openings: {side (+1/-1), inner |x|, outer |x|, z0, z1, y0, y1}. While a door is open, everything of the body
     * inside its opening (skin, door card, side glass, trim) is cut away here, so the swinging door can be drawn on its
     * own. Flat panels that run past the opening are split around it.
     */
    final java.util.List<float[]> cuts = new java.util.ArrayList<>();

    private static final float CE = 1e-4f;
    /** Added to z when testing against door openings, for parts drawn shifted along the body (box truck and RV cabs). */
    float cutDz;

    /** Returns true if this quad was dropped or replaced by pieces around a door opening. */
    private boolean cutQuad(int mat, float[][] v, float[][] n) {
        for (float[] c : cuts) {
            if (c.length > 7 && c[7] > 0 && mat != GLASS) {
                continue;                                       // window openings only take the side glass
            }
            float s = c[0];
            boolean slab = true;
            float zmin = 1e9f, zmax = -1e9f, ymin = 1e9f, ymax = -1e9f, xmin = 1e9f, xmax = -1e9f;
            for (float[] p : v) {
                float sx = s * p[0];
                if (sx < c[1] - CE || sx > c[2] + CE) {
                    slab = false;
                }
                float pz = p[2] + cutDz;
                zmin = Math.min(zmin, pz); zmax = Math.max(zmax, pz);
                ymin = Math.min(ymin, p[1]); ymax = Math.max(ymax, p[1]);
                xmin = Math.min(xmin, p[0]); xmax = Math.max(xmax, p[0]);
            }
            // the top face of the panel under the window sits exactly on the opening's top edge: it goes too
            boolean topEdge = ymax - ymin < CE && Math.abs(ymin - c[6]) < CE && !(c.length > 7 && c[7] > 0);
            if (!slab || zmax <= c[3] + CE || zmin >= c[4] - CE || ((ymax <= c[5] + CE || ymin >= c[6] - CE) && !topEdge)) {
                continue;
            }
            boolean inside = zmin >= c[3] - CE && zmax <= c[4] + CE && ymin >= c[5] - CE && ymax <= c[6] + CE;
            boolean fx = xmax - xmin < CE, fy = ymax - ymin < CE, fz = zmax - zmin < CE;
            if (inside && !fz) {
                return true;                                    // wholly inside the opening: gone
            }
            if (fx && rect(v, 2, 1)) {                          // a side panel: split in (z, y) around the opening
                piece(mat, v, n, zmin, Math.max(zmin, Math.min(zmax, c[3])), ymin, ymax);
                piece(mat, v, n, Math.min(zmax, Math.max(zmin, c[4])), zmax, ymin, ymax);
                float za = Math.max(zmin, c[3]), zb = Math.min(zmax, c[4]);
                piece(mat, v, n, za, zb, ymin, Math.max(ymin, Math.min(ymax, c[5])));
                piece(mat, v, n, za, zb, Math.min(ymax, Math.max(ymin, c[6])), ymax);
                return true;
            }
            if (fy && rect(v, 2, 0)) {                          // a top or bottom face: split along z
                piece(mat, v, n, zmin, Math.max(zmin, Math.min(zmax, c[3])), ymin, ymax);
                piece(mat, v, n, Math.min(zmax, Math.max(zmin, c[4])), zmax, ymin, ymax);
                return true;
            }
            if (fz && zmin > c[3] + CE && zmin < c[4] - CE && rect(v, 0, 1)) {   // a face across the opening: split in y
                piece(mat, v, n, zmin, zmax, ymin, Math.max(ymin, Math.min(ymax, c[5])));
                piece(mat, v, n, zmin, zmax, Math.min(ymax, Math.max(ymin, c[6])), ymax);
                return true;
            }
            if (inside) {
                return true;
            }
        }
        return false;
    }

    /** True if the four corners take just two values on each of axes a and b (an axis-aligned rectangle). */
    private static boolean rect(float[][] v, int a, int b) {
        for (float[] p : v) {
            int na = 0, nb = 0;
            for (float[] q : v) {
                if (Math.abs(q[a] - p[a]) < CE) na++;
                if (Math.abs(q[b] - p[b]) < CE) nb++;
            }
            if (na != 2 || nb != 2) {
                return false;
            }
        }
        return true;
    }

    /** Re-emits the part of an axis-aligned quad between z0..z1 and y0..y1, keeping its corner order. */
    private void piece(int mat, float[][] v, float[][] n, float z0, float z1, float y0, float y1) {
        if (z1 - z0 < CE * 2 && Math.abs(v[0][2] - v[2][2]) > CE || y1 - y0 < CE * 2 && Math.abs(v[0][1] - v[2][1]) > CE) {
            return;
        }
        float zmin = 1e9f, ymin = 1e9f;
        for (float[] p : v) {
            zmin = Math.min(zmin, p[2]);
            ymin = Math.min(ymin, p[1]);
        }
        float[][] w = new float[4][];
        for (int k = 0; k < 4; k++) {
            w[k] = new float[]{v[k][0], v[k][1] <= ymin + CE ? y0 : y1, (v[k][2] <= zmin + CE ? z0 : z1) - cutDz};
        }
        quadN(mat, w, n);
    }

    void quadN(int mat, float[][] v, float[][] n) {
        if (mat == NONE || mat == PLATE_TEXT) {
            return;                                     // the plate's characters are real text now (see CarRenderer)
        }
        if (!cuts.isEmpty() && cutQuad(mat, v, n)) {
            return;
        }
        MatrixStack.Entry entry = ms.peek();
        if (mat == SIGN) {
            signs.add(new Object[]{new Matrix4f(entry.getPositionMatrix()), v, n[0][2] >= 0 ? 1 : -1});
        }
        if (mat == PLATE) {
            plates.add(new Object[]{new Matrix4f(entry.getPositionMatrix()), v, n[0][2] >= 0 ? 1 : -1});
            if (plateStyle > 0) {
                mat = new int[]{PLATE, PLATE_YELLOW, PLATE_BLACK, PLATE_BLUE, PLATE_GREEN}[Math.min(4, plateStyle)];
            }
        }
        if (mat == GLASS) {
            deferredGlass.add(new Object[]{new Matrix4f(entry.getPositionMatrix()), new Matrix3f(entry.getNormalMatrix()), v, n});
            return;
        }
        if (vinylRoof && mat == PAINT && isRoof(v)) {
            mat = VINYL;
        }
        int eff = effective(mat);
        if ((eff == AMBER || eff == TAILLIGHT || eff == LED_TAIL || eff == TAIL) && signalLit(entry.getPositionMatrix(), v)) {
            eff = eff == AMBER ? AMBER_LIT : eff;
            forceGlow = true;
        }
        put(solid, eff, entry.getPositionMatrix(), entry.getNormalMatrix(), v, n);
        forceGlow = false;
    }

    /** An upward-facing panel above the belt line: the roof (bonnets, boots and wings are all lower). */
    private static boolean isRoof(float[][] v) {
        for (float[] p : v) {
            if (p[1] < 1.30f) {
                return false;
            }
        }
        float[] nn = newell(v);
        return nn != null && nn[1] > 0.55f;
    }

    /**
     * Texture mapping. The atlas is 16 x 16 tiles of 16 x 16 texels; a material's tile sits at its code (column = code & 15,
     * row = code >> 4; paint uses tile 0 and is tinted with the dye colour). Rows 8-15 hold each tile's "top" version, used
     * for the first 16 pixels down from a face's upper edge, so panels can carry a highlight along their top edge only.
     *
     * Every face is mapped at one texel per model pixel, like a vanilla entity model: the face is cut at every 16 pixels
     * and each piece gets its own window into the tile, so the pattern repeats without stretching. Texture rows run down
     * the face (or front to back on a level face) and columns run across it.
     */
    private static final float PXS = 16f, EPS = 1e-4f;

    private void put(VertexConsumer vc, int mat, Matrix4f pos, Matrix3f nrm, float[][] v, float[][] n) {
        int tile = mat < 0 ? 0 : mat;
        int tc = tint(mat), cr = (tc >> 16) & 255, cg = (tc >> 8) & 255, cb = tc & 255;
        int l = lightFor(mat);
        float[] e1 = new float[3], e2 = new float[3];
        for (int k = 0; k < 3; k++) {
            e1[k] = ((v[1][k] - v[0][k]) + (v[2][k] - v[3][k])) / 2f;
            e2[k] = ((v[3][k] - v[0][k]) + (v[2][k] - v[1][k])) / 2f;
        }
        float l1 = len(e1), l2 = len(e2);
        if (l1 < 1e-6f || l2 < 1e-6f) {
            return;
        }
        float up1 = Math.abs(e1[1]) / l1, up2 = Math.abs(e2[1]) / l2;
        // tVert: the v0->v3 direction runs down the texture
        boolean tVert = Math.abs(up1 - up2) > 0.05f ? up2 > up1 : Math.abs(e2[2]) / l2 >= Math.abs(e1[2]) / l1;
        float[] ev = tVert ? e2 : e1;
        boolean flip = Math.abs(ev[1]) / len(ev) > 0.05f ? ev[1] > 0 : ev[2] > 0;
        // grille patterns are drawn at twice the texture density, so the bars come out fine
        float px = mat >= GRILLE_V && mat <= EGG || mat == HONEYCOMB ? PXS * 2f
                : mat == PLATE || mat >= PLATE_YELLOW && mat <= PLATE_GREEN ? PXS * 4f : PXS;     // so a plate's blue strip stays a strip
        float lu = (tVert ? l1 : l2) * px, lr = (tVert ? l2 : l1) * px;
        float[] cu = cuts(lu, false), crw = cuts(lr, flip);
        for (int i = 0; i + 1 < cu.length; i++) {
            float ua = cu[i], ub = cu[i + 1];
            float ou = PXS * (float) Math.floor(Math.min(ua, ub) * lu / PXS + EPS);
            for (int j = 0; j + 1 < crw.length; j++) {
                float ra = crw[j], rb = crw[j + 1];
                float rpa = (flip ? 1 - ra : ra) * lr, rpb = (flip ? 1 - rb : rb) * lr;
                float or = PXS * (float) Math.floor(Math.min(rpa, rpb) / PXS + EPS);
                int t = or < 0.5f ? tile + 128 : tile;
                float tx = (t & 15) * 16f, ty = (t >> 4) * 16f;
                float[][] corner = tVert ? new float[][]{{ua, ra}, {ub, ra}, {ub, rb}, {ua, rb}}
                        : new float[][]{{ua, ra}, {ua, rb}, {ub, rb}, {ub, ra}};
                for (int k = 0; k < 4; k++) {
                    float pu = corner[k][0], pr = corner[k][1];
                    float s = tVert ? pu : pr, tt = tVert ? pr : pu;
                    float[] p = bilerp(v, s, tt), q = bilerp(n, s, tt);
                    float ql = len(q);
                    if (ql > 1e-6f) {
                        q[0] /= ql;
                        q[1] /= ql;
                        q[2] /= ql;
                    }
                    float texU = clamp16(pu * lu - ou), texV = clamp16((flip ? 1 - pr : pr) * lr - or);
                    vc.vertex(pos, p[0], p[1], p[2]).color(cr, cg, cb, 255).texture((tx + texU) / 256f, (ty + texV) / 256f)
                            .overlay(overlay).light(l).normal(nrm, q[0], q[1], q[2]).next();
                }
            }
        }
    }

    /** Parameters in [0, 1] where a run of {@code px} pixels crosses a multiple of 16, measured from 0 (or from 1 if rev). */
    private static float[] cuts(float px, boolean rev) {
        int n = Math.max(1, (int) Math.ceil(px / PXS - 0.02f));
        float[] c = new float[n + 1];
        for (int k = 0; k <= n; k++) {
            float f = k == n ? 1f : k * PXS / px;
            c[k] = rev ? 1f - f : f;
        }
        if (rev) {
            for (int a = 0, b = n; a < b; a++, b--) {
                float tmp = c[a];
                c[a] = c[b];
                c[b] = tmp;
            }
        }
        return c;
    }

    private static float clamp16(float t) {
        return Math.max(0.02f, Math.min(15.98f, t));
    }

    private static float len(float[] a) {
        return (float) Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
    }

    private static float[] bilerp(float[][] v, float s, float t) {
        float a = (1 - s) * (1 - t), b = s * (1 - t), c = s * t, d = (1 - s) * t;
        return new float[]{
                a * v[0][0] + b * v[1][0] + c * v[2][0] + d * v[3][0],
                a * v[0][1] + b * v[1][1] + c * v[2][1] + d * v[3][1],
                a * v[0][2] + b * v[1][2] + c * v[2][2] + d * v[3][2]};
    }

    /**
     * When true (set by the client once its world-render hook is installed), glass is not drawn with the car but queued
     * and drawn by {@link #flushQueuedGlass} after every entity has rendered. Otherwise glass that happened to render
     * before a rider would hide them, because translucent glass writes depth.
     */
    static boolean deferGlassToWorldEnd = false;
    private static final List<Gfx> QUEUED = new ArrayList<>();

    /** Draws the glass collected so far (now, or at the end of the entity pass). Call once, after the whole model. */
    void finish() {
        if (deferredGlass.isEmpty()) {
            return;
        }
        if (deferGlassToWorldEnd && QUEUED.size() < 256) {
            QUEUED.add(this);
            return;
        }
        drawGlass(vcp);
    }

    /** Call after drawing something else (an item, say) in the middle of a model: that closes the batch this one was using. */
    void resume() {
        solid = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(texture));
    }

    /** For models drawn into a screen: the glass goes on straight away. */
    void finishNow() {
        if (!deferredGlass.isEmpty()) {
            drawGlass(vcp);
        }
    }

    private void drawGlass(VertexConsumerProvider target) {
        VertexConsumer vc = target.getBuffer(GlassLayer.of(texture));
        for (Object[] q : deferredGlass) {
            put(vc, GLASS, (Matrix4f) q[0], (Matrix3f) q[1], (float[][]) q[2], (float[][]) q[3]);
        }
        deferredGlass.clear();
    }

    /** Draws every car's queued glass. Called after all entities (riders included) have been drawn. */
    static void flushQueuedGlass(VertexConsumerProvider target) {
        for (Gfx g : QUEUED) {
            g.drawGlass(target != null ? target : g.vcp);
        }
        QUEUED.clear();
    }

    /**
     * Neon underglow: a soft pool of light on the ground under the car (one stretched radial-gradient quad, drawn in the
     * glass layer at full brightness) plus a glowing strip along each sill. Coordinates are in the car's model space.
     */
    void neonGlow(int rgb, float halfWidth, float front, float rear, float sillY) {
        int r = (rgb >> 16) & 255, gg = (rgb >> 8) & 255, b = rgb & 255;
        int full = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        MatrixStack.Entry e = ms.peek();
        VertexConsumer vc = vcp.getBuffer(GlassLayer.of(texture));
        float u0 = (NEON_GLOW & 15) * 16f / 256f, v0 = (NEON_GLOW >> 4) * 16f / 256f, u1 = u0 + 16f / 256f, v1 = v0 + 16f / 256f;
        float gw = halfWidth + 0.9f, y = 0.02f;
        float[][] corners = {{-gw, y, rear - 0.9f, u0, v0}, {gw, y, rear - 0.9f, u1, v0}, {gw, y, front + 0.9f, u1, v1}, {-gw, y, front + 0.9f, u0, v1}};
        for (float[] c : corners) {
            vc.vertex(e.getPositionMatrix(), c[0], c[1], c[2]).color(r, gg, b, 255).texture(c[3], c[4])
                    .overlay(overlay).light(full).normal(e.getNormalMatrix(), 0f, 1f, 0f).next();
        }
        // glowing strips under the sills
        float wu0 = (WHITE & 15) * 16f / 256f + 0.002f, wv0 = (WHITE >> 4) * 16f / 256f + 0.002f;
        VertexConsumer sv = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(texture));
        for (int side = -1; side <= 1; side += 2) {
            float x0 = side * (halfWidth - 0.06f), x1 = side * (halfWidth - 0.01f);
            float[][] q = {{x0, sillY, rear}, {x1, sillY, rear}, {x1, sillY, front}, {x0, sillY, front}};
            for (float[] c : q) {
                sv.vertex(e.getPositionMatrix(), c[0], c[1], c[2]).color(r, gg, b, 255).texture(wu0, wv0)
                        .overlay(overlay).light(full).normal(e.getNormalMatrix(), 0f, -1f, 0f).next();
            }
        }
    }

    /** Drops anything left over from a frame whose glass was never flushed. */
    static void clearQueuedGlass() {
        QUEUED.clear();
    }

    private void emit(int mat, float[][] v, float nx, float ny, float nz) {
        float[] n = {nx, ny, nz};
        quadN(mat, v, new float[][]{n, n, n, n});
    }

    /** A flat quad whose normal is worked out from its corners and flipped to face away from {@code c}. */
    private void face(float[] a, float[] b, float[] c, float[] d, float cx, float cy, float cz, int mat) {
        float[][] v = {a, b, c, d};
        float[] n = newell(v);
        if (n == null) {
            return;
        }
        float fx = (a[0] + b[0] + c[0] + d[0]) / 4f - cx;
        float fy = (a[1] + b[1] + c[1] + d[1]) / 4f - cy;
        float fz = (a[2] + b[2] + c[2] + d[2]) / 4f - cz;
        if (n[0] * fx + n[1] * fy + n[2] * fz < 0) {
            n[0] = -n[0];
            n[1] = -n[1];
            n[2] = -n[2];
        }
        emit(mat, v, n[0], n[1], n[2]);
    }

    /** Hexahedron from two 4-point loops: p[0..3] and p[4..7], with p[i] joined to p[i+4]. */
    void hull(float[][] p, int mat) {
        float cx = 0, cy = 0, cz = 0;
        for (float[] q : p) {
            cx += q[0];
            cy += q[1];
            cz += q[2];
        }
        cx /= 8f;
        cy /= 8f;
        cz /= 8f;
        face(p[0], p[1], p[2], p[3], cx, cy, cz, mat);
        face(p[7], p[6], p[5], p[4], cx, cy, cz, mat);
        face(p[0], p[1], p[5], p[4], cx, cy, cz, mat);
        face(p[1], p[2], p[6], p[5], cx, cy, cz, mat);
        face(p[2], p[3], p[7], p[6], cx, cy, cz, mat);
        face(p[3], p[0], p[4], p[7], cx, cy, cz, mat);
    }

    // ------------------------------------------------------------ primitives

    void box(float x0, float y0, float z0, float x1, float y1, float z1, int mat) {
        if (harnessLog != null) {
            harnessLog.accept(new float[]{x0, y0, z0, x1, y1, z1, mat});
        }
        hull(new float[][]{
                {x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0},
                {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}}, mat);
    }

    /** Box plus its mirror image across the car's centre line. */
    void boxM(float x0, float y0, float z0, float x1, float y1, float z1, int mat) {
        box(x0, y0, z0, x1, y1, z1, mat);
        box(-x1, y0, z0, -x0, y1, z1, mat);
    }

    /** Slanted bar from (xa, ya, za) to (xb, yb, zb) with a square-ish w x h section (w along X). */
    void bar(float xa, float ya, float za, float xb, float yb, float zb, float w, float h, int mat) {
        float dz = zb - za, dy = yb - ya;
        float len = (float) Math.sqrt(dz * dz + dy * dy);
        float pz = len < 1e-6f ? 0 : -dy / len * h / 2f, py = len < 1e-6f ? h / 2f : dz / len * h / 2f;
        float hw = w / 2f;
        hull(new float[][]{
                {xa - hw, ya - py, za - pz}, {xa + hw, ya - py, za - pz}, {xa + hw, ya + py, za + pz}, {xa - hw, ya + py, za + pz},
                {xb - hw, yb - py, zb - pz}, {xb + hw, yb - py, zb - pz}, {xb + hw, yb + py, zb + pz}, {xb - hw, yb + py, zb + pz}}, mat);
    }

    /**
     * Lathe: revolves a profile of (radius, x) points around the local X axis with n segments. mats[i] colours the band
     * between profile points i and i+1. It is faceted: every segment is a flat panel with its own normal (no smoothing round
     * the axis), and bands are only smoothed together where sharp[i] is false. Each band's
     * normal is turned to face away from the ring (x = 0, radius = rref), which is how "outside" is defined for that part.
     */
    void revolve(float[][] prof, int[] mats, boolean[] sharp, int n, float rref) {
        int m = prof.length;
        // 2D normals of each band in the (x, r) plane
        float[][] bn = new float[m - 1][];
        for (int i = 0; i < m - 1; i++) {
            float dr = prof[i + 1][0] - prof[i][0], dx = prof[i + 1][1] - prof[i][1];
            float len = (float) Math.sqrt(dr * dr + dx * dx);
            // band normal (nx, nr): perpendicular to (dx, dr); pick the one pointing away from the axis/outwards
            float nx = len < 1e-6f ? 0 : -dr / len, nr = len < 1e-6f ? 1 : dx / len;
            float xm = (prof[i][1] + prof[i + 1][1]) / 2f, rm = (prof[i][0] + prof[i + 1][0]) / 2f;
            if (nx * xm + nr * (rm - rref) < 0) {
                nx = -nx;
                nr = -nr;
            }
            bn[i] = new float[]{nx, nr};
        }
        for (int i = 0; i < m - 1; i++) {
            if (mats[i] == NONE) {
                continue;
            }
            float[] n0 = vn2(bn, sharp, i, i, m), n1 = vn2(bn, sharp, i, i + 1, m);
            for (int s = 0; s < n; s++) {
                double a0 = 2 * Math.PI * s / n, a1 = 2 * Math.PI * (s + 1) / n;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float r0 = prof[i][0], x0 = prof[i][1], r1 = prof[i + 1][0], x1 = prof[i + 1][1];
                float[][] q = {{x0, r0 * c0, r0 * s0}, {x0, r0 * c1, r0 * s1}, {x1, r1 * c1, r1 * s1}, {x1, r1 * c0, r1 * s0}};
                double am = (a0 + a1) / 2;
                float cm = (float) Math.cos(am), sm = (float) Math.sin(am);
                float[][] nv = {
                        {n0[0], n0[1] * cm, n0[1] * sm}, {n0[0], n0[1] * cm, n0[1] * sm},
                        {n1[0], n1[1] * cm, n1[1] * sm}, {n1[0], n1[1] * cm, n1[1] * sm}};
                quadN(mats[i], q, nv);
            }
        }
    }

    private static float[] vn2(float[][] bn, boolean[] sharp, int band, int pt, int m) {
        if (sharp != null && sharp[pt]) {
            return bn[band];
        }
        float nx = 0, nr = 0;
        for (int b = pt - 1; b <= pt; b++) {
            if (b < 0 || b > m - 2) {
                continue;
            }
            nx += bn[b][0];
            nr += bn[b][1];
        }
        float len = (float) Math.sqrt(nx * nx + nr * nr);
        return len < 1e-6f ? bn[band] : new float[]{nx / len, nr / len};
    }

    /** Flat disc facing +X (sign > 0) or -X, centred on the local X axis. */
    void disc(float x, float r, int sign, int mat, int n) {
        float[] nn = {sign, 0, 0};
        for (int i = 0; i < n; i++) {
            double a0 = 2 * Math.PI * i / n, a1 = 2 * Math.PI * (i + 1) / n;
            quadN(mat, new float[][]{{x, 0, 0}, {x, r * (float) Math.cos(a0), r * (float) Math.sin(a0)},
                    {x, r * (float) Math.cos(a1), r * (float) Math.sin(a1)}, {x, 0, 0}}, new float[][]{nn, nn, nn, nn});
        }
    }

    // ------------------------------------------------------------ wheels

    private static final float PX = 1f / 16f;

    /** Flat plate in the plane x = x (in the wheel's frame), facing +X if sign > 0. */
    private void xPlate(float x, int sign, float y0, float z0, float y1, float z1, int mat) {
        float[] n = {sign, 0, 0};
        quadN(mat, new float[][]{{x, y0, z0}, {x, y1, z0}, {x, y1, z1}, {x, y0, z1}}, new float[][]{n, n, n, n});
    }

    /** Wheel designs, for the rim wrench and the showroom cars. */
    static final String[] WHEEL_NAMES = com.motorworks.CarSpec.WHEEL_NAMES;

    /** The hand-built cars' wheels, by spoke count (0 = a steel wheel with a hubcap). */
    void blockWheel(int side, float r, float width, int spokes, int rimMat) {
        wheel(side, r, width, spokes == 0 ? 0 : spokes == 5 ? 3 : spokes == 6 || spokes == 8 ? 9 : 4, rimMat);
    }

    /** A flat spoke: a tapered plate from radius r0 (half width w0) to r1 (half width w1), at angle a, leaning by skew. */
    private void spoke(float x, int sign, float a, float r0, float w0, float r1, float w1, float skew, int mat) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        float[][] p = {{r0, -w0}, {r1, -w1 + skew}, {r1, w1 + skew}, {r0, w0}};
        float[][] v = new float[4][];
        for (int i = 0; i < 4; i++) {
            v[i] = new float[]{x, p[i][0] * c - p[i][1] * s, p[i][0] * s + p[i][1] * c};
        }
        float[] n = {sign, 0, 0};
        quadN(mat, v, new float[][]{n, n, n, n});
    }

    private void spokes(int count, float x, int sign, float phase, float r0, float w0, float r1, float w1, float skew, int mat) {
        for (int k = 0; k < count; k++) {
            spoke(x, sign, (float) (2 * Math.PI * k / count) + phase, r0, w0, r1, w1, skew, mat);
        }
    }

    /**
     * A faceted wheel: an octagonal tyre (eight flat tread faces, flat sidewalls) round a rim with real depth: a barrel
     * going back to the brake disc, then flat spokes, hub and nuts at the face. {@code r} is the rolling radius (the flat
     * faces touch the ground). side = +1 for the car's left (+X), -1 right. Spin by rotating about X first.
     */
    void wheel(int side, float r, float width, int design, int rimMat) {
        float hw = width / 2f, s = side;
        float R = r / 0.9239f;                      // octagon corner radius whose flats sit at r
        float rin = R - 2 * PX;
        ms.push();
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(22.5f));   // flat face down
        boolean[] sharp = {true, true, true, true};
        revolve(new float[][]{{rin, -hw}, {R, -hw}, {R, hw}, {rin, hw}}, new int[]{SIDEWALL, TIRE, SIDEWALL}, sharp, 8, (rin + R) / 2f);
        if (whitewalls) {
            annulus(s * (hw + 0.05f * PX), side, rin + 0.25f * PX, rin + 1.15f * PX, WHITE);
        }
        float face = s * (hw - 0.5f * PX), deep = s * (hw - Math.min(2.4f, width / PX * 0.45f) * PX), eps = s * 0.004f;
        boolean dished = design == 10 || design == 7;
        revolve(new float[][]{{rin, deep}, {rin, s * hw}}, new int[]{design == 2 || dished ? CHROME : rimMat}, new boolean[]{true, true}, 8, rin * 2f);   // barrel
        disc(-s * hw, rin, -side, UNDER, 8);
        disc(deep, rin, side, UNDER, 8);
        disc(deep + eps, rin * 0.72f, side, DISC, 8);                              // brake disc, seen between the spokes
        float hub = 1.35f * PX;
        // the rim's lip
        if (design != 0 && design != 1 && design != 8 && design != 13) {
            annulus(face - eps * 2f, side, rin - 0.75f * PX, rin, design == 2 || dished ? CHROME : rimMat);
        }
        float in = rin - 0.5f * PX;
        switch (design) {
            case 0 -> {                                                             // pressed steel, chrome hubcap
                disc(face, rin, side, rimMat, 8);
                spokes(8, face + eps, side, 0.39f, rin * 0.66f, 0.45f * PX, rin * 0.84f, 0.45f * PX, 0, UNDER);
                disc(face + s * 0.6f * PX, rin * 0.46f, side, CHROME, 8);
                revolve(new float[][]{{rin * 0.52f, face}, {rin * 0.46f, face + s * 0.6f * PX}}, new int[]{CHROME}, new boolean[]{true, true}, 8, 0f);
            }
            case 1 -> {                                                             // full chrome wheel disc
                disc(face, rin, side, CHROME, 8);
                annulus(face + eps, side, rin * 0.62f, rin * 0.74f, rimMat);
                disc(face + s * 0.5f * PX, rin * 0.34f, side, CHROME, 8);
                revolve(new float[][]{{rin * 0.42f, face}, {rin * 0.34f, face + s * 0.5f * PX}}, new int[]{SILVER}, new boolean[]{true, true}, 8, 0f);
                disc(face + s * 0.55f * PX, rin * 0.16f, side, BADGE, 8);
            }
            case 2 -> {                                                             // wires
                spokes(12, face, side, 0f, hub * 0.6f, 0.14f * PX, in, 0.14f * PX, 0.8f * PX, CHROME);
                spokes(12, face - eps, side, 0.13f, hub * 0.6f, 0.14f * PX, in, 0.14f * PX, -0.8f * PX, SILVER);
                disc(face + s * 0.7f * PX, hub * 0.8f, side, CHROME, 8);
                revolve(new float[][]{{hub, face}, {hub * 0.8f, face + s * 0.7f * PX}}, new int[]{CHROME}, new boolean[]{true, true}, 8, 0f);
            }
            case 3 -> spokes(5, face, side, 0f, hub * 0.7f, 0.95f * PX, in, 0.6f * PX, 0, rimMat);
            case 4 -> spokes(10, face, side, 0f, hub * 0.7f, 0.35f * PX, in, 0.28f * PX, 0, rimMat);
            case 5 -> {                                                             // twin five-spoke
                spokes(5, face, side, 0.17f, hub * 0.6f, 0.3f * PX, in, 0.3f * PX, 0, rimMat);
                spokes(5, face, side, -0.17f, hub * 0.6f, 0.3f * PX, in, 0.3f * PX, 0, rimMat);
            }
            case 6 -> spokes(8, face, side, 0f, hub * 0.7f, 0.6f * PX, in, 0.75f * PX, 1.5f * PX, rimMat);      // turbine
            case 7 -> {                                                             // cross-laced mesh
                spokes(8, face, side, 0f, hub * 0.7f, 0.3f * PX, in, 0.22f * PX, 1.1f * PX, rimMat);
                spokes(8, face + eps, side, 0f, hub * 0.7f, 0.3f * PX, in, 0.22f * PX, -1.1f * PX, rimMat);
            }
            case 8 -> {                                                             // aero disc with five slots
                disc(face, rin, side, rimMat, 8);
                spokes(5, face + eps, side, 0f, rin * 0.42f, 0.22f * PX, rin * 0.88f, 0.75f * PX, 0, UNDER);
                annulus(face + eps * 1.6f, side, rin * 0.92f, rin, SILVER);
            }
            case 9 -> {                                                             // chunky six-spoke
                spokes(6, face, side, 0f, hub * 0.8f, 0.9f * PX, in, 1.05f * PX, 0, rimMat);
                spokes(6, face + eps, side, 0f, rin * 0.80f, 0.25f * PX, rin * 0.90f, 0.25f * PX, 0, CHROME);
            }
            case 10 -> {                                                            // slotted mag, set deep
                float x = s * (hw - 1.3f * PX);
                spokes(5, x, side, 0f, hub * 0.8f, 1.2f * PX, in, 1.25f * PX, 0, SILVER);
                disc(x + eps, hub * 1.25f, side, SILVER, 8);
            }
            case 11 -> {                                                            // five Y spokes
                spokes(5, face, side, 0f, hub * 0.6f, 0.45f * PX, rin * 0.6f, 0.38f * PX, 0, rimMat);
                spokes(5, face, side, 0f, rin * 0.55f, 0.26f * PX, in, 0.24f * PX, 1.25f * PX, rimMat);
                spokes(5, face, side, 0f, rin * 0.55f, 0.26f * PX, in, 0.24f * PX, -1.25f * PX, rimMat);
            }
            case 12 -> spokes(7, face, side, 0f, hub * 0.7f, 0.5f * PX, in, 0.42f * PX, 0, rimMat);
            default -> {                                                            // punched holes
                disc(face, rin, side, rimMat, 8);
                spokes(8, face + eps, side, 0f, rin * 0.62f, 0.5f * PX, rin * 0.84f, 0.62f * PX, 0, UNDER);
            }
        }
        if (design != 1 && design != 2) {                                           // hub, nuts and centre cap
            float hx = design == 10 ? s * (hw - 1.3f * PX) + eps * 2 : face + eps * 2;
            if (design != 0) {
                disc(hx, hub, side, design == 13 || design == 8 ? SILVER : rimMat, 8);
            }
            float cx = design == 0 ? face + s * 0.62f * PX : hx + eps;
            disc(cx, 0.62f * PX, side, BADGE, 8);
        }
        ms.pop();
    }

    /** A flat ring facing +X (sign > 0) or -X between two radii. */
    private void annulus(float x, int sign, float r0, float r1, int mat) {
        float[] n = {sign, 0, 0};
        for (int i = 0; i < 8; i++) {
            double a0 = Math.PI * i / 4, a1 = Math.PI * (i + 1) / 4;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            quadN(mat, new float[][]{{x, r0 * c0, r0 * s0}, {x, r1 * c0, r1 * s0}, {x, r1 * c1, r1 * s1}, {x, r0 * c1, r0 * s1}}, new float[][]{n, n, n, n});
        }
    }

    /** Brake caliper seen through the spokes: a flat plate on the wheel face that does not spin. Drawn at the hub origin. */
    void caliper(int side, float r, float width, int mat) {
        float hw = width / 2f, R = r / 0.9239f - 2.2f * PX, x = side * (hw - Math.min(2.4f, width / PX * 0.45f) * PX + 0.012f);
        xPlate(x, side, R * 0.25f, -R * 0.75f, R * 0.70f, -R * 0.30f, mat);
    }

    /** Steering wheel: a ring tilted towards the driver, turned by the current steering angle. */
    void steeringWheel(float x, float y, float z, float tiltDeg, float turnDeg) {
        ms.push();
        ms.translate(x, y, z);
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-tiltDeg));
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90f));
        // positive steer (a left turn) turns the wheel anticlockwise as the driver sees it
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(turnDeg * 4f));
        float[][] ring = {{0.150f, -0.022f}, {0.172f, -0.010f}, {0.172f, 0.010f}, {0.150f, 0.022f}, {0.128f, 0.010f}, {0.128f, -0.010f}, {0.150f, -0.022f}};
        revolve(ring, new int[]{STEER, STEER, STEER, STEER, STEER, STEER}, new boolean[]{true, true, true, true, true, true, true}, 8, 0.15f);
        revolve(new float[][]{{0.05f, -0.03f}, {0.05f, 0.02f}, {0f, 0.03f}}, new int[]{STEER, BADGE}, new boolean[]{true, true, true}, 8, 0f);
        box(-0.012f, -0.02f, -0.13f, 0.012f, 0.02f, 0.13f, STEER);
        box(-0.012f, -0.13f, -0.02f, 0.012f, 0.0f, 0.02f, STEER);
        ms.pop();
    }

    // ------------------------------------------------------------ mirrors

    /**
     * Wing mirrors on both sides. Each has a tapered arm (deep where it meets the door, slimmer at the housing), a
     * housing whose front is narrowed like a real aero mirror, the mirror glass set into its back face with a frame
     * round it, and a flush amber indicator strip on the outer front corner. The housing is toed in so the glass looks
     * back and inward at the driver. (x0, y0, z0) is the arm's root on the left (+X) side (mirrored to the right);
     * the housing is w wide, h tall and about 1.7 t deep.
     */
    void mirrors(float x0, float y0, float z0, float reach, float rise, float w, float h, float t, float toe, int cap) {
        float d = t * 1.7f;
        for (int s = 1; s >= -1; s -= 2) {
            float xa = s * (x0 - 0.05f), xb = s * (x0 + reach);
            float xt = s * (x0 + reach + w * 0.16f);           // the arm runs into the housing, so there is no gap
            float yb = y0 + rise - h * 0.35f;
            // arm: a slim tapered stalk from the door to the housing
            float r0 = y0 - 0.07f, r1 = Math.max(y0 + 0.03f, yb + h * 0.30f);   // root sunk into the door top
            hull(new float[][]{
                    {xa, r0, z0 + d * 0.10f}, {xa, r0, z0 + d * 0.90f}, {xa, r1, z0 + d * 0.90f}, {xa, r1, z0 + d * 0.10f},
                    {xt, yb + h * 0.22f, z0 + d * 0.25f}, {xt, yb + h * 0.22f, z0 + d * 0.75f}, {xt, yb + h * 0.45f, z0 + d * 0.75f}, {xt, yb + h * 0.45f, z0 + d * 0.25f}},
                    GLOSS_BLACK);
            ms.push();
            ms.translate(xb, yb, z0);
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(s * toe));
            float lo = Math.min(0f, s * w), hi = Math.max(0f, s * w);
            float ix = w * 0.12f, iy = h * 0.14f;
            // housing: full-size back face, front face drawn in
            hull(new float[][]{
                    {lo, 0f, 0f}, {hi, 0f, 0f}, {hi, h, 0f}, {lo, h, 0f},
                    {lo + ix, iy, d}, {hi - ix, iy, d}, {hi - ix, h - iy, d}, {lo + ix, h - iy, d}}, cap);
            // mirror glass in a dark frame on the back face
            float f = Math.min(w, h) * 0.10f;
            box(lo + f * 0.5f, f * 0.5f, -0.005f, hi - f * 0.5f, h - f * 0.5f, 0f, GLOSS_BLACK);
            box(lo + f * 1.3f, f * 1.3f, -0.010f, hi - f * 1.3f, h - f * 1.3f, -0.006f, MIRROR);
            // amber indicator strip on the outer end of the front face
            float ox0 = s > 0 ? hi - ix - w * 0.30f : lo + ix, ox1 = s > 0 ? hi - ix : lo + ix + w * 0.30f;
            float[] n = {0, 0, 1};
            quadN(AMBER, new float[][]{{ox0, h * 0.40f, d + 0.004f}, {ox1, h * 0.40f, d + 0.004f}, {ox1, h * 0.56f, d + 0.004f},
                    {ox0, h * 0.56f, d + 0.004f}}, new float[][]{n, n, n, n});
            ms.pop();
        }
    }
}
