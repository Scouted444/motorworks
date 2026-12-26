package com.motorworks.client;
import com.motorworks.*;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import java.nio.*; import java.nio.file.*; import java.util.*;

/** Writes every vehicle's faces, in each pose and lamp state, for tools/bedrock to turn into the Bedrock add-on. args: outDir */
public class BedrockExport {
    static final int F = 13;
    static float[] V = new float[1 << 21]; static int n;
    static class Cap implements VertexConsumer {
        float x, y, z, u, v, nx, ny, nz; int r, g, b, l; final float glass;
        Cap(float glass) { this.glass = glass; }
        public VertexConsumer vertex(double a, double b, double c) { x = (float) a; y = (float) b; z = (float) c; return this; }
        public VertexConsumer color(int a, int bb, int c, int d) { r = a; g = bb; b = c; return this; }
        public VertexConsumer texture(float a, float b) { u = a; v = b; return this; }
        public VertexConsumer overlay(int a, int b) { return this; }
        public VertexConsumer light(int a, int b) { l = a; return this; }
        public VertexConsumer normal(float a, float b, float c) { nx = a; ny = b; nz = c; return this; }
        public void next() { if (n + F > V.length) V = Arrays.copyOf(V, V.length * 2); float[] q = {x, y, z, u, v, r, g, b, nx, ny, nz, l, glass}; System.arraycopy(q, 0, V, n, F); n += F; }
        public void fixedColor(int a, int b, int c, int d) {} public void unfixColor() {}
    }
    static List<Object[]> plates, signs;
    record S(float steer, float spin, float door, int which, boolean lamps, boolean brake, boolean reverse, int beacon, float extra) {}
    static void draw(CarType t, S s) {
        n = 0; MatrixStack ms = new MatrixStack(); Cap solid = new Cap(0), glass = new Cap(1);
        VertexConsumerProvider vcp = l -> Dump.isGlass(l) ? glass : solid;
        Gfx g = new Gfx(ms, vcp, new Identifier("motorworks", "x"), 0x100010, 0, t.defaultColor, s.lamps, s.brake);
        int spec = CarSpec.DEFAULT; g.literal = t.design != null; int fam = t.design != null ? CarSpec.family(t.onlyEra) : CarSpec.family(CarSpec.era(spec));
        g.setSpec(fam, 0, t.brand.badge); g.setSeventies(false, t.design != null && fam == CarSpec.SEVENTIES); g.reversing = s.reverse;
        g.setAnimation(s.beacon == 2 ? 6f : 1f, s.beacon > 0);
        if (t.isBike()) { BikeModels.draw(g, t, s.steer, s.spin, s.extra, 0, s.lamps); }
        else if (t == CarType.JET_SKI) { BoatModels.jetSki(g, s.steer, s.lamps); CarModels.fuelCap(g, t, 0, false); }
        else if (t == CarType.SPEEDBOAT) { BoatModels.speedboat(g, s.steer, s.spin, s.lamps); CarModels.fuelCap(g, t, 0, false); }
        else if (t == CarType.YACHT) { BoatModels.yacht(g, s.steer, 0f, s.lamps); CarModels.fuelCap(g, t, 0, false); }
        else if (t == CarType.SAILBOAT) { BoatModels.sailboat(g, s.steer, s.extra, true, 0f, 1f, s.lamps); }
        else {
            CarModels.wheels(g, t, -1, s.steer, s.spin); float[] d = new float[8]; Arrays.fill(d, 0.0021f);
            if (s.which >= 0) d[s.which] = s.door;
            CarModels.body(g, t, s.steer, d); CarModels.fuelCap(g, t, 0, false);
        }
        g.finish(); plates = g.plates; signs = g.signs;
    }
    static void trailer(TrailerType t, float spin, float door) {
        n = 0; MatrixStack ms = new MatrixStack(); Cap solid = new Cap(0), glass = new Cap(1);
        Gfx g = new Gfx(ms, l -> Dump.isGlass(l) ? glass : solid, new Identifier("motorworks", "x"), 0x100010, 0, t.defaultColor, false, false);
        TrailerModels.draw(g, t, spin, door); g.finish(); plates = g.plates; signs = g.signs;
    }
    static String nums(float[] a) { return Arrays.toString(a); }
    static String boards(List<Object[]> l) { StringBuilder b = new StringBuilder("["); for (Object[] p : l) { org.joml.Matrix4f m = (org.joml.Matrix4f) p[0]; if (b.length() > 1) b.append(','); b.append("{\"dir\":").append(p[2]).append(",\"v\":["); int k = 0; for (float[] q : (float[][]) p[1]) { org.joml.Vector3f w = m.transformPosition(new org.joml.Vector3f(q[0], q[1], q[2])); b.append(k++ > 0 ? "," : "").append("[" + w.x + "," + w.y + "," + w.z + "]"); } b.append("]}"); } return b.append(']').toString(); }
    static java.io.DataOutputStream out;
    static void write(String name, float[] v, int len) throws Exception { ByteBuffer b = ByteBuffer.allocate(len * 4).order(ByteOrder.LITTLE_ENDIAN); b.asFloatBuffer().put(v, 0, len); byte[] h = name.getBytes(); out.writeByte(h.length); out.write(h); out.writeInt(len); out.write(b.array()); }
    public static void main(String[] a) throws Exception {
        CarLibrary.load(); Path dir = Path.of(a[0]); Files.createDirectories(dir); StringBuilder j = new StringBuilder("[");
        for (CarType t : CarType.values()) {
            if (t.isMesh()) continue;
            draw(t, new S(0, 0, 0, -1, false, false, false, 0, 0)); if (n == 0) { System.out.println("empty " + t.id); continue; }
            out = new java.io.DataOutputStream(new java.io.BufferedOutputStream(Files.newOutputStream(dir.resolve(t.id + ".bin"))));
            write("base", V, n); String pl = boards(plates), si = boards(signs);
            draw(t, new S(0, 40, 0, -1, false, false, false, 0, 0)); write("spin", V, n);
            draw(t, new S(20, 0, 0, -1, false, false, false, 0, 0)); write("steer", V, n);
            CarType.Door[] ds = t.doors(); StringBuilder dj = new StringBuilder("[");
            if (!t.isBoat() && !t.isBike()) for (int i = 0; i < ds.length * 2 && i < 8; i++) if (ds[i / 2].on(i % 2)) { draw(t, new S(0, 0, 1, i, false, false, false, 0, 0)); write("door" + i, V, n); dj.append(dj.length() > 1 ? "," : "").append("{\"i\":" + i + ",\"sliding\":" + ds[i / 2].sliding + "}"); }
            draw(t, new S(0, 0, 0, -1, true, false, false, 0, 0)); write("lamps", V, n);
            draw(t, new S(0, 0, 0, -1, false, true, false, 0, 0)); write("brake", V, n);
            draw(t, new S(0, 0, 0, -1, false, false, true, 0, 0)); write("reverse", V, n);
            if (t == CarType.POLICE) { draw(t, new S(0, 0, 0, -1, false, false, false, 1, 0)); write("beacon1", V, n); draw(t, new S(0, 0, 0, -1, false, false, false, 2, 0)); write("beacon2", V, n); }
            if (t.isBike() || t == CarType.SAILBOAT) { draw(t, new S(0, 0, 0, -1, false, false, false, 0, t.isBike() ? 1 : 40)); write("extra", V, n); }
            out.close();
            StringBuilder st = new StringBuilder("["); for (double[] q : t.seats) st.append(st.length() > 1 ? "," : "").append(Arrays.toString(q)); st.append(']');
            String nm = t.design != null ? t.design.year + " " + t.design.fullName() : null;
            j.append(j.length() > 1 ? ",\n" : "\n").append("{\"id\":\"" + t.id + "\",\"name\":" + (nm == null ? "null" : "\"" + nm + "\"") + ",\"boat\":" + t.isBoat() + ",\"bike\":" + t.isBike() + ",\"straddle\":" + t.straddle() + ",\"width\":" + t.width + ",\"height\":" + t.height + ",\"color\":" + t.defaultColor + ",\"seats\":" + st + ",\"plates\":" + pl + ",\"signs\":" + si + ",\"doors\":" + dj + "],\"extent\":" + nums(t.extent()) + ",\"brand\":\"" + t.brand.display + "\",\"decade\":" + (t.design == null ? -1 : t.design.decade) + ",\"segment\":\"" + (t.design == null ? "" : t.design.segment) + "\"" + extra(t) + "}");
        }
        for (TrailerType t : TrailerType.values()) {
            out = new java.io.DataOutputStream(new java.io.BufferedOutputStream(Files.newOutputStream(dir.resolve(t.id + ".bin"))));
            trailer(t, 0, 0); write("base", V, n); String pl = boards(plates); trailer(t, 40, 0); write("spin", V, n); out.close();
            j.append(",\n{\"id\":\"" + t.id + "\",\"trailer\":true,\"color\":" + t.defaultColor + ",\"plates\":" + pl + ",\"signs\":[]}");
        }
        Files.writeString(dir.resolve("vehicles.json"), j.append("\n]")); System.out.println("done"); System.exit(0);
    }
    /** Every plain number on CarType, so the add-on's driving script has the same figures. */
    static String extra(CarType t) throws Exception { StringBuilder b = new StringBuilder(); for (var f : CarType.class.getFields()) { if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue; Class<?> c = f.getType(); if (c == float.class || c == double.class || c == int.class || c == boolean.class) b.append(",\"f_" + f.getName() + "\":" + f.get(t)); } int era = t.design != null ? t.onlyEra : CarSpec.DEFAULT;
        b.append(",\"tank\":" + t.fuelCapacity() + ",\"use\":" + t.fuelUse() * (t.design == null ? 0.8 : 1) * (t.electric ? 0.7 : 1) + ",\"front\":" + t.driveFront(era) + ",\"offroad\":" + t.offroad() + ",\"price\":" + Dealer.price(t, CarSpec.DEFAULT) + ",\"mass\":" + t.mass() + ",\"family\":" + CarSpec.family(era)); return b.toString(); }
}
