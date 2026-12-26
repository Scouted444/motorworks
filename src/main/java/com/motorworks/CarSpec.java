package com.motorworks;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Everything about one particular car beyond its model and paint, packed into a single int so it syncs in one tracked
 * value and rides along on the item: model year (era), engine and tyre upgrade levels, suspension, window tint and
 * neon underglow.
 *
 * bits 0-1 era (0 80s, 1 2000s, 2 modern, 3 70s; bits 16-17 add 4 and 8 for the showroom cars' other decades) | 2-3 engine 0..3 | 4-5 tyres 0..3 | 6-7 suspension (0 stock, 1 sport,
 * 2 lifted) | 8-9 tint 0..2 | 10-14 neon colour + 1 (0 = none) | 15 neon switched off | 18-21 wheel design + 1 (0 = the car's own)
 */
public final class CarSpec {
    /** Model years. The numbers are what's saved; the 70s came last, so it's 3. */
    public static final int CLASSIC = 0, MID = 1, MODERN = 2, SEVENTIES = 3;
    /** Model years oldest first, for lists. */
    public static final int[] ORDER = {SEVENTIES, CLASSIC, MID, MODERN};
    /** Decades only the showroom cars were built in. */
    public static final int THIRTIES = 4, FORTIES = 5, FIFTIES = 6, SIXTIES = 7, NINETIES = 8, TENS = 9, CONCEPT = 10;
    /** Every era, oldest first (indexed by Design.decade). */
    public static final int[] DECADES = {THIRTIES, FORTIES, FIFTIES, SIXTIES, SEVENTIES, CLASSIC, NINETIES, MID, TENS, MODERN, CONCEPT};
    /** Crafted and creative cars are the modern version; body kits rebuild them as older ones. */
    public static final int DEFAULT = MODERN;
    public static final String[] ERA_NAMES = {"80s", "2000s", "Modern", "70s", "30s", "40s", "50s", "60s", "90s", "2010s", "Concept"};
    public static final String[] SUSPENSION_NAMES = {"Stock", "Sport (lowered)", "Lifted"};
    public static final String[] TINT_NAMES = {"None", "Light", "Limo"};

    /** Wheel designs the rim wrench can fit (numbered as in client/Gfx.wheel). */
    public static final String[] WHEEL_NAMES = {"Steel with hubcaps", "Chrome discs", "Wire", "Five-spoke", "Ten-spoke", "Twin five-spoke",
            "Turbine", "Mesh", "Aero discs", "Six-spoke truck", "Slot mags", "Y-spoke", "Seven-spoke", "Punched holes"};

    private CarSpec() {
    }

    public static int era(int s) { return Math.min(CONCEPT, (s & 3) | ((s >> 16) & 3) << 2); }
    /** The era whose looks and gadgets it's closest to among the original four (dials, radio, steering feel). */
    public static int family(int era) {
        return switch (era) {
            case THIRTIES, FORTIES, FIFTIES, SIXTIES, SEVENTIES -> SEVENTIES;
            case NINETIES, MID -> MID;
            case TENS, MODERN, CONCEPT -> MODERN;
            default -> CLASSIC;
        };
    }
    /** Touchscreen, navigation and reversing camera. */
    public static boolean hasScreen(int s) { return family(era(s)) == MODERN; }
    /** Wheel design fitted with the rim wrench, or -1 for the car's own. */
    public static int wheel(int s) { return ((s >> 18) & 15) - 1; }
    public static int withWheel(int s, int v) { return (s & ~(15 << 18)) | (((v + 1) & 15) << 18); }
    public static int engine(int s) { return (s >> 2) & 3; }
    public static int tyres(int s) { return (s >> 4) & 3; }
    public static int suspension(int s) { return Math.min(2, (s >> 6) & 3); }
    public static int tint(int s) { return Math.min(2, (s >> 8) & 3); }
    /** Neon colour (dye id 0..15), or -1 if no neon is fitted. */
    public static int neon(int s) { return ((s >> 10) & 31) - 1; }
    public static boolean neonOff(int s) { return ((s >> 15) & 1) != 0; }

    public static int withEra(int s, int v) { return (s & ~(3 | 3 << 16)) | (v & 3) | ((v >> 2) & 3) << 16; }
    public static int withEngine(int s, int v) { return (s & ~(3 << 2)) | ((v & 3) << 2); }
    public static int withTyres(int s, int v) { return (s & ~(3 << 4)) | ((v & 3) << 4); }
    public static int withSuspension(int s, int v) { return (s & ~(3 << 6)) | ((v & 3) << 6); }
    public static int withTint(int s, int v) { return (s & ~(3 << 8)) | ((v & 3) << 8); }
    public static int withNeon(int s, int colour) { return (s & ~(31 << 10)) | (((colour + 1) & 31) << 10); }
    public static int withNeonOff(int s, boolean off) { return (s & ~(1 << 15)) | ((off ? 1 : 0) << 15); }

    /** Multipliers on the model's base numbers. */
    public static double speedMul(int s) {
        double era = new double[]{0.88, 1.0, 1.06, 0.82, 1, 1, 1, 1, 1, 1, 1}[era(s)];
        return era * (1.0 + 0.10 * engine(s));
    }

    public static double accelMul(int s) {
        double era = new double[]{0.85, 1.0, 1.12, 0.78, 1, 1, 1, 1, 1, 1, 1}[era(s)];
        return era * (1.0 + 0.15 * engine(s));
    }

    public static double brakeMul(int s) {
        double era = new double[]{0.85, 1.0, 1.15, 0.72, 1, 1, 1, 1, 1, 1, 1}[era(s)];
        return era * (1.0 + 0.08 * tyres(s));
    }

    public static double gripMul(int s) {
        double era = new double[]{0.90, 1.0, 1.08, 0.84, 0.74, 0.76, 0.79, 0.82, 0.96, 1.05, 1.16}[era(s)];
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
    public static List<Component> describe(int s) {
        List<Component> lines = new ArrayList<>();
        if (engine(s) > 0) lines.add(line("Engine", "Stage " + engine(s)));
        if (tyres(s) > 0) lines.add(line("Tyres", "Stage " + tyres(s)));
        if (suspension(s) > 0) lines.add(line("Suspension", SUSPENSION_NAMES[suspension(s)]));
        if (tint(s) > 0) lines.add(line("Window tint", TINT_NAMES[tint(s)]));
        if (neon(s) >= 0) lines.add(line("Neon", Palette.NAMES[neon(s)]));
        if (wheel(s) >= 0 && wheel(s) < WHEEL_NAMES.length) lines.add(line("Wheels", WHEEL_NAMES[wheel(s)]));
        if (hasScreen(s)) lines.add(Component.literal("Touchscreen & navigation").withStyle(ChatFormatting.AQUA));
        return lines;
    }

    private static Component line(String key, String value) {
        MutableComponent t = Component.literal(key + ": ").withStyle(ChatFormatting.GRAY);
        return t.append(Component.literal(value).withStyle(ChatFormatting.WHITE));
    }
}
