package com.motorworks;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything about one particular car beyond its model and paint, packed into a single int so it syncs in one tracked
 * value and rides along on the item: model year (era), engine and tyre upgrade levels, suspension, window tint and
 * neon underglow.
 *
 * bits 0-1 era (0 80s, 1 2000s, 2 modern, 3 70s) | 2-3 engine 0..3 | 4-5 tyres 0..3 | 6-7 suspension (0 stock, 1 sport,
 * 2 lifted) | 8-9 tint 0..2 | 10-14 neon colour + 1 (0 = none) | 15 neon switched off
 */
public final class CarSpec {
    /** Model years. The numbers are what's saved; the 70s came last, so it's 3. */
    public static final int CLASSIC = 0, MID = 1, MODERN = 2, SEVENTIES = 3;
    /** Model years oldest first, for lists. */
    public static final int[] ORDER = {SEVENTIES, CLASSIC, MID, MODERN};
    /** Crafted and creative cars are the modern version; body kits rebuild them as older ones. */
    public static final int DEFAULT = MODERN;
    public static final String[] ERA_NAMES = {"80s", "2000s", "Modern", "70s"};
    public static final String[] SUSPENSION_NAMES = {"Stock", "Sport (lowered)", "Lifted"};
    public static final String[] TINT_NAMES = {"None", "Light", "Limo"};

    private CarSpec() {
    }

    public static int era(int s) { return s & 3; }
    public static int engine(int s) { return (s >> 2) & 3; }
    public static int tyres(int s) { return (s >> 4) & 3; }
    public static int suspension(int s) { return Math.min(2, (s >> 6) & 3); }
    public static int tint(int s) { return Math.min(2, (s >> 8) & 3); }
    /** Neon colour (dye id 0..15), or -1 if no neon is fitted. */
    public static int neon(int s) { return ((s >> 10) & 31) - 1; }
    public static boolean neonOff(int s) { return ((s >> 15) & 1) != 0; }

    public static int withEra(int s, int v) { return (s & ~3) | (v & 3); }
    public static int withEngine(int s, int v) { return (s & ~(3 << 2)) | ((v & 3) << 2); }
    public static int withTyres(int s, int v) { return (s & ~(3 << 4)) | ((v & 3) << 4); }
    public static int withSuspension(int s, int v) { return (s & ~(3 << 6)) | ((v & 3) << 6); }
    public static int withTint(int s, int v) { return (s & ~(3 << 8)) | ((v & 3) << 8); }
    public static int withNeon(int s, int colour) { return (s & ~(31 << 10)) | (((colour + 1) & 31) << 10); }
    public static int withNeonOff(int s, boolean off) { return (s & ~(1 << 15)) | ((off ? 1 : 0) << 15); }

    /** Multipliers on the model's base numbers. */
    public static double speedMul(int s) {
        double era = new double[]{0.88, 1.0, 1.06, 0.82}[era(s)];
        return era * (1.0 + 0.10 * engine(s));
    }

    public static double accelMul(int s) {
        double era = new double[]{0.85, 1.0, 1.12, 0.78}[era(s)];
        return era * (1.0 + 0.15 * engine(s));
    }

    public static double brakeMul(int s) {
        double era = new double[]{0.85, 1.0, 1.15, 0.72}[era(s)];
        return era * (1.0 + 0.08 * tyres(s));
    }

    public static double gripMul(int s) {
        double era = new double[]{0.90, 1.0, 1.08, 0.84}[era(s)];
        double susp = new double[]{1.0, 1.06, 0.96}[suspension(s)];
        return era * susp * (1.0 + 0.10 * tyres(s));
    }

    /** Body ride height change from the suspension (blocks). */
    public static float rideOffset(int s) {
        return switch (suspension(s)) {
            case 1 -> -1f / 16f;
            case 2 -> 2f / 16f;
            default -> 0f;
        };
    }

    /** Tooltip lines describing the fitted upgrades. */
    public static List<Text> describe(int s) {
        List<Text> lines = new ArrayList<>();
        if (engine(s) > 0) lines.add(line("Engine", "Stage " + engine(s)));
        if (tyres(s) > 0) lines.add(line("Tyres", "Stage " + tyres(s)));
        if (suspension(s) > 0) lines.add(line("Suspension", SUSPENSION_NAMES[suspension(s)]));
        if (tint(s) > 0) lines.add(line("Window tint", TINT_NAMES[tint(s)]));
        if (neon(s) >= 0) lines.add(line("Neon", Palette.NAMES[neon(s)]));
        if (era(s) == MODERN) lines.add(Text.literal("Touchscreen & navigation").formatted(Formatting.AQUA));
        return lines;
    }

    private static Text line(String key, String value) {
        MutableText t = Text.literal(key + ": ").formatted(Formatting.GRAY);
        return t.append(Text.literal(value).formatted(Formatting.WHITE));
    }
}
