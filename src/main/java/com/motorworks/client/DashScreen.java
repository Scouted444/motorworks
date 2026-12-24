package com.motorworks.client;

import com.motorworks.CarEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.BlockPos;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Live content on the in-dash displays, drawn every frame as small glowing quads just in front of the screen faces:
 *
 * - Modern centre touchscreen: a heading-up map of the mapped roads around the car with your route, a car marker,
 *   the next GPS instruction, speed, gear and what's playing.
 * - Modern digital cluster: big speed readout, gear and an RPM bar.
 * - Older cars' head unit: a small display with the station or CD title.
 *
 * Text uses a built-in 3x5 pixel font, so it is crisp at any distance and needs no font texture.
 */
@Environment(EnvType.CLIENT)
public final class DashScreen {
    private static final int BG = 0xFF0C1220, ROAD = 0xFFE8ECF2, ROUTE = 0xFF3C96FF, TEXT = 0xFFE8F0FF, DIM = 0xFF7F8FA8,
            ACCENT = 0xFF5FD0FF, AMBERC = 0xFFFFB040;

    private DashScreen() {
    }

    static void render(CarEntity car, Gfx g, float tickDelta) {
        VertexConsumer vc = g.consumers().getBuffer(RenderLayer.getEntityCutoutNoCull(g.texture()));
        Painter p = new Painter(vc, g);
        if (g.era() != 2 && g.clusterRect != null) {
            dials(car, p.on(g.clusterMatrix, g.clusterRect), g.era() == com.motorworks.CarSpec.SEVENTIES);
        }
        if (g.era() == 2) {
            if (g.screenRect != null) {
                touchscreen(car, p.on(g.screenMatrix, g.screenRect), tickDelta);
            }
            if (g.clusterRect != null) {
                cluster(car, p.on(g.clusterMatrix, g.clusterRect));
            }
        } else if (g.era() == com.motorworks.CarSpec.SEVENTIES && g.screenRect != null) {
            amFmDial(car, p.on(g.screenMatrix, g.screenRect));
        } else if (g.screenRect != null) {
            Painter s = p.on(g.screenMatrix, g.screenRect);
            s.rect(0, 0, 1, 1, 0xFF0A2A2A);
            s.layer = 4;
            s.text(CarAudio.label(car), 0.04f, 0.22f, 0.56f, 0xFF7FFFD4);
        }
    }

    // ------------------------------------------------------------------ layouts

    /** 70s radio: a lit cream AM/FM dial with a red needle that slides to the station. */
    private static void amFmDial(CarEntity car, Painter s) {
        s.layer = 0;
        s.rect(0, 0, 1, 1, 0xFFE9DCB0);
        s.layer = 1;
        for (int i = 0; i <= 20; i++) {
            float u = 0.06f + 0.88f * i / 20f;
            boolean big = i % 4 == 0;
            s.rect(u - 0.003f, big ? 0.58f : 0.70f, u + 0.003f, 0.86f, 0xFF3A2A18);
        }
        String[] mhz = {"88", "92", "96", "100", "104", "108"};
        for (int i = 0; i < mhz.length; i++) {
            float u = 0.06f + 0.88f * i / 5f - 0.02f * mhz[i].length();
            s.text(mhz[i], Math.max(0.01f, u), 0.14f, 0.34f, 0xFF3A2A18);
        }
        int r = car.getRadio();
        s.layer = 3;
        if (r == CarEntity.RADIO_CD) {
            s.text("TAPE", 0.80f, 0.14f, 0.34f, 0xFFB02020);
        } else if (r >= 0) {
            float target = 0.06f + 0.88f * r / Math.max(1f, CarAudio.STATIONS.length - 1);
            needle = needle < 0 ? target : needle + (target - needle) * 0.15f;     // slides across like a real dial
            s.rect(needle - 0.006f, 0.06f, needle + 0.006f, 0.94f, 0xFFD02020);
        } else {
            needle = -1;
        }
    }

    private static float needle = -1;

    /** Analogue instruments: a speedometer and rev counter with live needles, and a fuel gauge between them. */
    private static void dials(CarEntity car, Painter s, boolean cream) {
        int face = cream ? 0xFFE6DCC0 : 0xFF14161A, ink = cream ? 0xFF2A241C : 0xFFE4E8EC, hand = cream ? 0xFFB02018 : 0xFFFF6A28;
        s.layer = 0;
        s.rect(0, 0, 1, 1, face);
        dial(s, 0.25f, ink, hand, (float) Math.min(1.0, Math.abs(car.getMeasuredSpeed()) / Math.max(0.2, car.maxSpeed() * 1.15)));
        dial(s, 0.75f, ink, hand, Math.max(0f, Math.min(1f, car.getRpm())));
        float fuel = (float) Math.max(0.0, Math.min(1.0, car.getFuel() / Math.max(1.0, car.fuelCapacity())));
        s.layer = 1;
        s.rect(0.485f, 0.22f, 0.515f, 0.84f, cream ? 0xFFC9BC98 : 0xFF2C3138);
        s.layer = 2;
        s.rect(0.485f, 0.84f - 0.62f * fuel, 0.515f, 0.84f, fuel < 0.15f ? 0xFFFF4030 : hand);
    }

    private static void dial(Painter s, float cu, int ink, int hand, float value) {
        float cv = 0.62f, r = 0.46f, k = 1f / s.aspect();
        s.layer = 1;
        for (int i = 0; i <= 8; i++) {
            double a = Math.toRadians(215 - 250 * i / 8.0);
            float c = (float) Math.cos(a), n = (float) Math.sin(a), in = i % 2 == 0 ? 0.72f : 0.84f;
            s.line(cu + c * r * k * in, cv - n * r * in, cu + c * r * k, cv - n * r, 0.010f, ink, 0, 0, 1, 1);
        }
        double a = Math.toRadians(215 - 250 * value);
        s.layer = 2;
        s.line(cu, cv, cu + (float) Math.cos(a) * r * 0.86f * k, cv - (float) Math.sin(a) * r * 0.86f, 0.014f, hand, 0, 0, 1, 1);
        s.layer = 3;
        s.rect(cu - 0.07f * k, cv - 0.07f, cu + 0.07f * k, cv + 0.07f, ink);
    }

    private static void cluster(CarEntity car, Painter s) {
        s.layer = 0;
        s.rect(0, 0, 1, 1, BG);
        s.layer = 5;
        int kmh = ClientPrefs.speed(car.getMeasuredSpeed());
        s.text(String.valueOf(kmh), 0.36f, 0.18f, 0.42f, TEXT);
        s.text(ClientPrefs.unit().toUpperCase(), 0.40f, 0.68f, 0.16f, DIM);
        int gear = car.getGear();
        s.text(gear < 0 ? "R" : gear == 0 ? "N" : "D" + gear, 0.80f, 0.30f, 0.26f, ACCENT);
        // rpm bar along the bottom
        float rpm = Math.max(0f, Math.min(1f, car.getRpm()));
        s.rect(0.05f, 0.88f, 0.95f, 0.94f, 0xFF1E2A3C);
        s.rect(0.05f, 0.88f, 0.05f + 0.90f * rpm, 0.94f, rpm > 0.85f ? 0xFFFF5040 : ACCENT);
        s.text(car.isCruising() ? "CRUISE" : "", 0.04f, 0.10f, 0.14f, 0xFF60FF90);
    }

    private static void touchscreen(CarEntity car, Painter s, float tickDelta) {
        s.layer = 0;
        s.rect(0, 0, 1, 1, BG);
        // --- map (left 62%), heading-up
        float mx0 = 0.02f, my0 = 0.04f, mx1 = 0.62f, my1 = 0.96f;
        s.layer = 1;
        s.rect(mx0, my0, mx1, my1, 0xFF15241C);
        float cx = (mx0 + mx1) / 2, cy = my0 + (my1 - my0) * 0.66f;
        float range = 64f;                              // blocks from the car to the map edge (horizontally)
        float k = (mx1 - mx0) / 2 / range;
        double yaw = Math.toRadians(car.getYaw(tickDelta));
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);     // car forward in world
        double rx = -fz, rz = fx;                            // car right in world
        double ox = car.getX(), oz = car.getZ();
        float aspect = s.aspect();
        boolean mine = MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().player.getVehicle() == car;
        if (RearCamera.showing(car)) {                      // reversing: the backup camera fills the map area
            s.layer = 2;
            boolean soft = RearCamera.soft();               // the built-in camera's picture is already mirrored and upright
            s.image(s.g.consumers().getBuffer(RenderLayer.getEntityCutoutNoCull(RearCamera.texture())), mx0, my0, mx1, my1,
                    soft ? new float[][]{{0f, 0f}, {1f, 0f}, {1f, 1f}, {0f, 1f}} : new float[][]{{1f, 1f}, {0f, 1f}, {0f, 0f}, {1f, 0f}});
            s.layer = 5;
            s.text("REAR", mx0 + 0.02f, my0 + 0.04f, 0.10f, 0xFFFFFFFF);
        } else {
            if (SatMap.ready()) {                               // satellite picture, turning with the car
                s.layer = 2;
                float[][] uv = new float[4][];
                float[][] corners = {{mx0, my0}, {mx1, my0}, {mx1, my1}, {mx0, my1}};
                for (int i = 0; i < 4; i++) {
                    double right = (corners[i][0] - cx) / k, ahead = (cy - corners[i][1]) / (k * aspect);
                    double wx = ox + ahead * fx + right * rx, wz = oz + ahead * fz + right * rz;
                    uv[i] = new float[]{(float) ((wx - SatMap.originX()) / SatMap.SIZE), (float) ((wz - SatMap.originZ()) / SatMap.SIZE)};
                }
                s.image(s.g.consumers().getBuffer(RenderLayer.getEntityCutoutNoCull(SatMap.TEXTURE)), mx0, my0, mx1, my1, uv);
            }
            s.layer = 2;
            for (long[] e : ClientRoads.EDGES) {
                BlockPos a = ClientRoads.NODES.get((int) e[0]), b = ClientRoads.NODES.get((int) e[1]);
                if (a == null || b == null) continue;
                float[] pa = mapPt(a.getX() + 0.5 - ox, a.getZ() + 0.5 - oz, fx, fz, rx, rz, cx, cy, k, aspect);
                float[] pb = mapPt(b.getX() + 0.5 - ox, b.getZ() + 0.5 - oz, fx, fz, rx, rz, cx, cy, k, aspect);
                s.layer = 3;
                s.line(pa[0], pa[1], pb[0], pb[1], 0.012f, ROAD, mx0, my0, mx1, my1);
            }
            s.layer = 4;
            if (mine && Navigator.active()) {
                List<Integer> route = Navigator.route();
                float[] prev = {cx, cy};
                for (int id : route) {
                    BlockPos n = ClientRoads.NODES.get(id);
                    if (n == null) continue;
                    float[] pn = mapPt(n.getX() + 0.5 - ox, n.getZ() + 0.5 - oz, fx, fz, rx, rz, cx, cy, k, aspect);
                    s.line(prev[0], prev[1], pn[0], pn[1], 0.02f, ROUTE, mx0, my0, mx1, my1);
                    prev = pn;
                }
                s.layer = 5;
                float[] d = mapPt(Navigator.destination().x - ox, Navigator.destination().z - oz, fx, fz, rx, rz, cx, cy, k, aspect);
                if (route.isEmpty()) {
                    s.line(cx, cy, d[0], d[1], 0.01f, ROUTE, mx0, my0, mx1, my1);
                }
                if (d[0] > mx0 && d[0] < mx1 && d[1] > my0 && d[1] < my1) {
                    s.rect(d[0] - 0.015f, d[1] - 0.03f, d[0] + 0.015f, d[1] + 0.03f, 0xFFFF4040);
                }
            }
            // car marker: a small arrow pointing up (the way you're driving)
            s.layer = 5;
            s.rect(cx - 0.012f, cy - 0.02f, cx + 0.012f, cy + 0.04f, 0xFFFFFFFF);
            s.rect(cx - 0.006f, cy - 0.05f, cx + 0.006f, cy - 0.02f, 0xFFFFFFFF);
        }

        // --- right panel: speed, gear, directions, music
        float px = 0.66f;
        int kmh = ClientPrefs.speed(car.getMeasuredSpeed());
        s.text(String.valueOf(kmh), px, 0.06f, 0.20f, TEXT);
        s.text(ClientPrefs.unit().toUpperCase(), px + 0.17f, 0.12f, 0.09f, DIM);
        int gear = car.getGear();
        s.text(gear < 0 ? "R" : gear == 0 ? "N" : "D" + gear, px, 0.30f, 0.11f, ACCENT);
        if (mine && Navigator.active()) {
            String[] ins = Navigator.shortInstruction();
            s.text(ins[0], px, 0.46f, 0.16f, ROUTE);
            s.text(ins[1], px + 0.08f, 0.48f, 0.09f, TEXT);
        } else {
            s.text("NO ROUTE", px, 0.48f, 0.09f, DIM);
        }
        s.text(CarAudio.label(car), px, 0.64f, 0.08f, AMBERC);
        s.text("N: MENU", px, 0.78f, 0.07f, DIM);
    }

    private static float[] mapPt(double dx, double dz, double fx, double fz, double rx, double rz, float cx, float cy, float k, float aspect) {
        double ahead = dx * fx + dz * fz, right = dx * rx + dz * rz;
        return new float[]{(float) (cx + right * k), (float) (cy - ahead * k * aspect)};
    }

    // ------------------------------------------------------------------ painter

    /** Draws flat glowing shapes on a display, in display units: (0,0) top-left .. (1,1) bottom-right. */
    private static final class Painter {
        private final VertexConsumer vc;
        private final Gfx g;
        private Matrix4f m;
        private float[] r;                 // {x0, y0, x1, y1, z} of the display in model space
        /** Draw layer: 0 background, 1 map, 2 roads, 3 route, 4 markers and text (each a hair nearer the driver). */
        int layer;
        private static final float U0, V0;

        static {
            U0 = ((Gfx.WHITE & 15) * 16f + 4f) / 256f;
            V0 = ((Gfx.WHITE >> 4) * 16f + 4f) / 256f;
        }

        Painter(VertexConsumer vc, Gfx g) {
            this.vc = vc;
            this.g = g;
        }

        Painter on(Matrix4f m, float[] r) {
            Painter p = new Painter(vc, g);
            p.m = m;
            p.r = r;
            return p;
        }

        /** Height over width of the display, so map distances come out square. */
        float aspect() {
            return Math.abs(r[2] - r[0]) / Math.abs(r[3] - r[1]);
        }

        // display units -> model space. The face looks towards -z (the driver), whose right is the car's -x side.
        private float mxp(float u) {
            return r[2] - u * (r[2] - r[0]);
        }

        private float myp(float v) {
            return r[3] - v * (r[3] - r[1]);
        }

        void rect(float u0, float v0, float u1, float v1, int argb) {
            float z = r[4] - 0.0015f * (1 + layer);
            quad(mxp(u0), myp(v0), mxp(u1), myp(v0), mxp(u1), myp(v1), mxp(u0), myp(v1), z, argb);
        }

        /** A picture on the display: corners top-left, top-right, bottom-right, bottom-left with their texture UVs. */
        void image(VertexConsumer ivc, float u0, float v0, float u1, float v1, float[][] uv) {
            float z = r[4] - 0.0015f * (1 + layer);
            float[][] p = {{mxp(u0), myp(v0)}, {mxp(u1), myp(v0)}, {mxp(u1), myp(v1)}, {mxp(u0), myp(v1)}};
            int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
            for (int i = 0; i < 4; i++) {
                ivc.vertex(m, p[i][0], p[i][1], z).color(255, 255, 255, 255).texture(uv[i][0], uv[i][1])
                        .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 0, -1).next();
            }
            // the picture has its own texture: switch the shared buffer back, or everything after it is drawn with that
            g.consumers().getBuffer(RenderLayer.getEntityCutoutNoCull(g.texture()));
        }

        private void quad(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, float z, int argb) {
            int a = (argb >>> 24) & 255, rr = (argb >> 16) & 255, gg = (argb >> 8) & 255, b = argb & 255;
            int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
            vc.vertex(m, x0, y0, z).color(rr, gg, b, a).texture(U0, V0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 0, -1).next();
            vc.vertex(m, x1, y1, z).color(rr, gg, b, a).texture(U0, V0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 0, -1).next();
            vc.vertex(m, x2, y2, z).color(rr, gg, b, a).texture(U0, V0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 0, -1).next();
            vc.vertex(m, x3, y3, z).color(rr, gg, b, a).texture(U0, V0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0, 0, -1).next();
        }

        /** A line of the given thickness (display units), clipped to a box. */
        void line(float u0, float v0, float u1, float v1, float t, int argb, float bx0, float by0, float bx1, float by1) {
            // Liang-Barsky clip
            float du = u1 - u0, dv = v1 - v0, t0 = 0f, t1 = 1f;
            float[] p = {-du, du, -dv, dv}, q = {u0 - bx0, bx1 - u0, v0 - by0, by1 - v0};
            for (int i = 0; i < 4; i++) {
                if (p[i] == 0) {
                    if (q[i] < 0) return;
                } else {
                    float tt = q[i] / p[i];
                    if (p[i] < 0) t0 = Math.max(t0, tt);
                    else t1 = Math.min(t1, tt);
                }
            }
            if (t0 > t1) return;
            float a0 = u0 + du * t0, b0 = v0 + dv * t0, a1 = u0 + du * t1, b1 = v0 + dv * t1;
            float len = (float) Math.hypot(a1 - a0, (b1 - b0) / aspect());
            if (len < 1e-5f) return;
            float nu = -(b1 - b0) / aspect() / len * t / 2, nv = (a1 - a0) / len * t / 2 * aspect();
            float z = r[4] - 0.0015f * (1 + layer);
            quad(mxp(a0 + nu), myp(b0 + nv), mxp(a1 + nu), myp(b1 + nv), mxp(a1 - nu), myp(b1 - nv), mxp(a0 - nu), myp(b0 - nv), z, argb);
        }

        /** Text in the 3x5 pixel font; size = letter height in display units. */
        void text(String s, float u, float v, float size, int argb) {
            if (s == null || s.isEmpty()) return;
            float px = size / 5f, pu = px / aspect();
            float x = u;
            String up = s.toUpperCase();
            int fits = Math.max(1, (int) ((0.98f - u) / (4 * pu) + 0.25f));
            if (up.length() > fits) {                       // too long: scroll it like a real head unit
                String loop = up + "   " + up;
                int start = (int) ((System.currentTimeMillis() / 300) % (up.length() + 3));
                up = loop.substring(start, start + fits);
            }
            for (char ch : up.toCharArray()) {
                String[] glyph = PixelFont.glyph(ch);
                for (int row = 0; row < 5; row++) {
                    for (int col = 0; col < 3; col++) {
                        if (glyph[row].charAt(col) == '#') {
                            rect(x + col * pu, v + row * px, x + (col + 1) * pu, v + (row + 1) * px, argb);
                        }
                    }
                }
                x += 4 * pu;
            }
        }
    }
}
