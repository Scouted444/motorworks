package com.motorworks;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;

/**
 * Everything that differs between vehicles: handling numbers, hitbox, seats, how it is rendered.
 *
 * Speeds are in blocks per tick (x20 for blocks/second). Seat arrays are {right, forward, feetY}:
 * "right" is towards the vehicle's right-hand side, so a negative value is the left (driver's) side.
 * feetY is where the rider's feet go, relative to the vehicle's origin on the ground.
 *
 * Ten built-in procedural vehicles are declared here; the imported mesh models are appended from
 * data/motorworks/imported_cars.json by {@link ImportedCars} before registration.
 */
public final class CarType {
    private static final List<CarType> ALL = new ArrayList<>();

    /** How a vehicle is drawn. */
    public enum Render {
        /** Built from code in CarModels (palette texture, always paintable). */
        PROCEDURAL,
        /** Baked mesh, white/black atlas multiplied by the paint colour (paintable). */
        MESH_TINT,
        /** Baked mesh, no atlas: every face uses the paint palette (paintable). */
        MESH_PALETTE,
        /** Baked mesh with a full-colour atlas, drawn as is (livery fixed, not paintable). */
        MESH_COLOR
    }

    public static final CarType SEDAN = register(new CarType("sedan", 1.10, 0.040, 0.065, 2.64, 0.36f, 2.0f, 1.7f, 11, 0.90f,
            new double[][]{{-0.41, -0.05, -0.26}, {0.41, -0.05, -0.26}, {-0.41, -0.60, -0.26}, {0.41, -0.60, -0.26}},
            Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType SPORTS = register(new CarType("sports", 1.55, 0.062, 0.090, 2.46, 0.36f, 2.0f, 1.55f, 14, 1.10f,
            new double[][]{{-0.36, -0.25, -0.38}, {0.36, -0.25, -0.38}},
            Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType PICKUP = register(new CarType("pickup", 0.92, 0.030, 0.055, 2.80, 0.44f, 2.1f, 1.9f, 13, 0.70f,
            new double[][]{{-0.41, -0.05, -0.08}, {0.41, -0.05, -0.08}, {-0.40, -1.30, 0.15}, {0.40, -1.30, 0.15}},
            Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType HATCH = register(new CarType("hatchback", 1.02, 0.045, 0.068, 2.25, 0.36f, 2.0f, 1.7f, 5, 1.05f,
            new double[][]{{-0.38, -0.05, -0.26}, {0.38, -0.05, -0.26}, {-0.38, -0.60, -0.26}, {0.38, -0.60, -0.26}},
            Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType SUV = register(new CarType("suv", 1.00, 0.036, 0.058, 2.81, 0.44f, 2.1f, 1.9f, 0, 0.75f,
            new double[][]{{-0.41, -0.05, -0.08}, {0.41, -0.05, -0.08}, {-0.41, -0.62, -0.08}, {0.41, -0.62, -0.08}},
            Render.PROCEDURAL, "car", 1.0f, true));

    public static final CarType TAXI = register(new CarType("taxi", 1.10, 0.040, 0.065, 2.64, 0.36f, 2.0f, 1.9f, 4, 0.95f,
            new double[][]{{-0.41, -0.05, -0.26}, {0.41, -0.05, -0.26}, {-0.41, -0.60, -0.26}, {0.41, -0.60, -0.26}},
            Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType POLICE = register(new CarType("police", 1.32, 0.050, 0.080, 2.64, 0.36f, 2.0f, 1.8f, 15, 0.85f,
            new double[][]{{-0.41, -0.05, -0.26}, {0.41, -0.05, -0.26}, {-0.41, -0.60, -0.26}, {0.41, -0.60, -0.26}},
            Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType WAGON = register(new CarType("wagon", 1.05, 0.040, 0.064, 2.64, 0.36f, 2.0f, 1.7f, 0, 0.95f,
            new double[][]{{-0.41, -0.05, -0.26}, {0.41, -0.05, -0.26}, {-0.41, -0.60, -0.26}, {0.41, -0.60, -0.26}},
            Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType VAN = register(new CarType("van", 0.90, 0.032, 0.055, 2.81, 0.44f, 2.1f, 2.2f, 8, 0.7f,
            new double[][]{{-0.41, -0.05, -0.08}, {0.41, -0.05, -0.08}},
            Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType OFFROAD = register(new CarType("offroader", 0.95, 0.040, 0.060, 2.81, 0.50f, 2.1f, 2.0f, 13, 0.8f,
            new double[][]{{-0.41, -0.05, 0.045}, {0.41, -0.05, 0.045}, {-0.41, -0.62, 0.045}, {0.41, -0.62, 0.045}},
            Render.PROCEDURAL, "car", 1.0f, true));

    public static final CarType ARC = register(new CarType("arc", 1.28, 0.062, 0.075, 2.50, 0.36f, 1.95f, 1.75f, 0, 1.1f,
            new double[][]{{-0.40, -0.05, -0.26}, {0.40, -0.05, -0.26}, {-0.40, -0.60, -0.26}, {0.40, -0.60, -0.26}},
            Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType APEX = register(new CarType("apex", 1.75, 0.070, 0.090, 2.56, 0.37f, 2.0f, 1.5f, 1, 1.2f,
            new double[][]{{-0.36, -0.25, -0.38}, {0.36, -0.25, -0.38}},
            Render.PROCEDURAL, "car", 1.0f, true));

    // ---- bigger family: a two-door coupe, a six-seat minivan, a box truck, a school bus and a motorhome
    public static final CarType COUPE = register(new CarType("coupe", 1.25, 0.050, 0.075, 2.64, 0.36f, 2.0f, 1.55f, 14, 0.95f,
            new double[][]{{-0.41, -0.05, -0.26}, {0.41, -0.05, -0.26}, {-0.36, -0.62, -0.24}, {0.36, -0.62, -0.24}},
            Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType MINIVAN = register(new CarType("minivan", 0.98, 0.036, 0.058, 2.81, 0.44f, 2.1f, 1.9f, 8, 0.85f,
            new double[][]{{-0.41, -0.05, -0.08}, {0.41, -0.05, -0.08}, {-0.41, -0.80, -0.08}, {0.41, -0.80, -0.08},
                    {-0.41, -1.55, -0.08}, {0.41, -1.55, -0.08}},
            Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType BOX_TRUCK = register(new CarType("box_truck", 0.80, 0.026, 0.050, 4.44, 0.50f, 2.5f, 3.3f, 0, 0.62f,
            new double[][]{{-0.41, 0.76, -0.08}, {0.41, 0.76, -0.08}},
            Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType BUS = register(new CarType("school_bus", 0.78, 0.024, 0.050, 4.75, 0.55f, 2.6f, 3.2f, 4, 0.55f,
            busSeats(), Render.PROCEDURAL, "car", 1.0f, true));
    public static final CarType RV = register(new CarType("rv", 0.80, 0.026, 0.052, 5.56, 0.50f, 2.6f, 3.3f, 0, 0.6f,
            new double[][]{{-0.41, 1.95, -0.08}, {0.41, 1.95, -0.08}, {-0.75, 0.75, 0.48}, {-0.75, -0.05, 0.48},
                    {-0.45, -3.0, 0.79}, {0.45, -3.0, 0.79}},
            Render.PROCEDURAL, "car", 1.0f, true));

    // ---------------------------------------------------------------- motorcycles (two wheels, lean into corners)
    /** Vantera Strada: a faired sport bike, tucked riding position, rear-set pegs. */
    public static final CarType SPORT_BIKE = register(new CarType("sport_bike", 1.70, 0.075, 0.085, 1.44, 0.27f, 0.9f, 1.3f, 14, 1.25f,
            new double[][]{{0, -0.20, 0.08}, {0, -0.66, 0.16}}, Render.PROCEDURAL, "bike", 3.0f, true));
    /** Halden Ranger: a low, long cruiser with a raked fork, wide bars and forward pegs. */
    public static final CarType CRUISER = register(new CarType("cruiser", 1.20, 0.050, 0.070, 1.65, 0.29f, 1.0f, 1.3f, 15, 0.75f,
            new double[][]{{0, -0.30, -0.02}, {0, -0.72, 0.07}}, Render.PROCEDURAL, "bike", 3.0f, true));
    /** Ironside Trail: a tall, light dirt bike with long-travel forks and knobbly tyres. */
    public static final CarType DIRT_BIKE = register(new CarType("dirt_bike", 1.15, 0.068, 0.070, 1.50, 0.31f, 0.9f, 1.4f, 4, 1.35f,
            new double[][]{{0, -0.12, 0.20}}, Render.PROCEDURAL, "bike", 3.0f, true));

    // ---------------------------------------------------------------- boats (float, steer with a rudder)
    /** Kestrel Rapide: an open speedboat with a windscreen, a helm and a rear bench. */
    public static final CarType SPEEDBOAT = register(new CarType("speedboat", 1.30, 0.028, 0.030, 3.0, 0.12f, 2.2f, 1.6f, 15, 0.8f,
            new double[][]{{-0.45, 0.30, 0.17}, {0.45, 0.30, 0.17}, {-0.45, -1.35, 0.17}, {0.45, -1.35, 0.17}},
            Render.PROCEDURAL, "boat", 1.0f, true).boat(0.375f, 4.5f));
    /** Nordvik Breeze: a small cruising sailboat. Goes where the wind lets it; no fuel. */
    public static final CarType SAILBOAT = register(new CarType("sailboat", 0.80, 0.010, 0.010, 3.0, 0.12f, 2.3f, 2.0f, 0, 1.0f,
            new double[][]{{0, -2.25, 0.25}, {-0.72, -1.30, 0.25}, {0.72, -1.30, 0.25}, {-0.72, -0.75, 0.25}, {0.72, -0.75, 0.25}},
            Render.PROCEDURAL, "boat", 1.0f, true).boat(0.5625f, 3.0f).sail());
    /** Halden Mariner: a small motor yacht with a walk-around deck, a cabin with the helm inside, and a sun deck. */
    public static final CarType YACHT = register(new CarType("yacht", 1.00, 0.018, 0.020, 4.0, 0.15f, 3.3f, 3.3f, 0, 0.55f,
            new double[][]{{-0.40, 0.95, 1.13}, {0.40, 0.95, 1.13}, {0.42, -0.45, 1.13}, {-0.90, -3.25, 1.13}, {0.90, -3.25, 1.13},
                    {0.0, 2.6, 1.17}},
            Render.PROCEDURAL, "boat", 1.0f, true).boat(0.5f, 2.5f));
    /** Ironside Wave: a two-seat jet ski. Ridden like a motorcycle and leans hard into turns. */
    public static final CarType JET_SKI = register(new CarType("jet_ski", 1.45, 0.045, 0.040, 1.6, 0.08f, 1.2f, 1.1f, 4, 1.3f,
            new double[][]{{0, -0.19, 0.21}, {0, -0.62, 0.22}}, Render.PROCEDURAL, "boat", 3.0f, true).boat(0.25f, 7.0f));

    /** How deep the hull sits (keel below the waterline, blocks) and the rudder's turn rate (degrees per tick). */
    public float draft, turnRate;
    /** Sail-powered: needs wind, not fuel. */
    public boolean sail;

    private CarType boat(float draft, float turnRate) {
        this.draft = draft;
        this.turnRate = turnRate;
        return this;
    }

    private CarType sail() {
        this.sail = true;
        return this;
    }

    public boolean isBoat() {
        return "boat".equals(kind);
    }

    /** Ridden astride (motorcycles and the jet ski): leans into corners, riders sit like on a bike. */
    public boolean straddle() {
        return isBike() || this == JET_SKI;
    }

    /** The driver, then one rider per bench, six rows each side. */
    /** How much higher the bus seats over the rear wheels sit, pixels. */
    public static final float OVER_WHEEL = 3f;

    private static double[][] busSeats() {
        double[][] s = new double[13][];
        s[0] = new double[]{-0.75, 1.45, 0.40};
        int k = 1;
        for (int row = 0; row < 6; row++) {
            double z = (14 - 14 * row) / 16.0 + 0.05;
            double y = 0.48 + (row == 3 || row == 4 ? OVER_WHEEL / 16.0 : 0);
            s[k++] = new double[]{-0.75, z, y};
            s[k++] = new double[]{0.75, z, y};
        }
        return s;
    }

    static {
        ARC.brand(Brand.VOLTA, 2025, 2025, 2025, 2025);
        ARC.modernOnly = true;
        ARC.electric = true;
        APEX.brand(Brand.VANTERA, 2026, 2026, 2026, 2026);
        APEX.modernOnly = true;
        SEDAN.brand(Brand.HALDEN, 1973, 1984, 2004, 2024);
        HATCH.brand(Brand.NORDVIK, 1975, 1986, 2006, 2025);
        SPORTS.brand(Brand.VANTERA, 1972, 1988, 2005, 2026);
        SUV.brand(Brand.KESTREL, 1974, 1987, 2007, 2024);
        PICKUP.brand(Brand.IRONSIDE, 1971, 1985, 2003, 2025);
        TAXI.brand(Brand.HALDEN, 1973, 1984, 2004, 2024);
        POLICE.brand(Brand.HALDEN, 1974, 1983, 2005, 2024);
        WAGON.brand(Brand.NORDVIK, 1972, 1982, 2004, 2023);
        VAN.brand(Brand.IRONSIDE, 1970, 1985, 2005, 2024);
        OFFROAD.brand(Brand.KESTREL, 1975, 1984, 2006, 2025);
        COUPE.brand(Brand.HALDEN, 1971, 1986, 2004, 2024);
        MINIVAN.brand(Brand.NORDVIK, 1978, 1987, 2005, 2025);
        BOX_TRUCK.brand(Brand.IRONSIDE, 1972, 1986, 2004, 2024);
        BUS.brand(Brand.IRONSIDE, 1974, 1988, 2006, 2024);
        RV.brand(Brand.KESTREL, 1976, 1989, 2006, 2025);
        SPORT_BIKE.brand(Brand.VANTERA, 2024, 2024, 2024, 2024);
        CRUISER.brand(Brand.HALDEN, 2023, 2023, 2023, 2023);
        DIRT_BIKE.brand(Brand.IRONSIDE, 2025, 2025, 2025, 2025);
        SPEEDBOAT.brand(Brand.KESTREL, 2024, 2024, 2024, 2024);
        SAILBOAT.brand(Brand.NORDVIK, 2022, 2022, 2022, 2022);
        YACHT.brand(Brand.HALDEN, 2025, 2025, 2025, 2025);
        JET_SKI.brand(Brand.IRONSIDE, 2025, 2025, 2025, 2025);
        for (CarType t : new CarType[]{SPORT_BIKE, CRUISER, DIRT_BIKE, SPEEDBOAT, SAILBOAT, YACHT, JET_SKI}) {
            t.modernOnly = true;
        }
    }

    public final String id;
    public final double maxSpeed;
    public final double accel;
    public final double brake;
    public final double wheelbase;
    public final float wheelRadius;
    public final float width;
    public final float height;
    public final int defaultColor;
    public final float hornPitch;
    public final double[][] seats;
    public final Render render;
    /** "car", "bike" (two wheels, leans into corners) or "quad". */
    public final String kind;
    /** How strongly the body leans in corners (1 = normal car, ~3 = motorcycle). */
    public final float lean;
    /** Whether dye repaints it (imported models are drawn exactly as supplied, so they are not paintable). */
    public final boolean paintable;
    /** Mock brand (badge colour, name) and model years for the classic, 2000s and modern versions. */
    public Brand brand = Brand.NONE;
    /** Indexed by CarSpec era: 80s, 2000s, modern, 70s. */
    public int[] years = {1984, 2004, 2024, 1974};

    /**
     * The (made-up) car makers. The four style strings say what each brand was fitting in every decade from the 1930s to
     * the concept cars (one character per decade: 30s 40s 50s 60s 70s 80s 90s 2000s 2010s 2020s concept): grilles, lamps,
     * tail lamps and wheels, as numbered in client/StudioModels. The numbers after them are the brand's habits: roof and
     * belt height, overall length and how much the nose slopes (pixels, against the average car), and engine tune.
     */
    public enum Brand {
        NONE("", "", 0xD6D9DE, "11111111111", "00000000000", "00000000000", "00000000000", 0, 0, 0, 0, 1),
        //                                      grilles        lamps          tails          wheels
        HALDEN("Halden", "USA", 0xD8B04A,       "3315512766c", "dd011324567", "00933334546", "01111d345b8", 0, 0, 1.5f, 0, 1.0, 11, 14, 0, 28, 29),
        NORDVIK("Nordvik", "Norway", 0x4A86D8,  "3322112d66c", "dd00022b56c", "0003223225a", "00000d3458b", 0.6f, 0.2f, -0.5f, -0.2f, 0.97, 0, 33, 11, 32, 28),
        VANTERA("Vantera", "Italy", 0xD84A4A,   "e3f7f77afa0", "dd00008b555", "00011333566", "222a5a5b5b6", -0.4f, -0.3f, -1, 0.8f, 1.08, 14, 4, 15, 28, 39),
        KESTREL("Kestrel", "Kenya", 0x4AA86A,   "3318888b88c", "dd00000066c", "0008888227a", "00000999999", 0.4f, 0.4f, -1, -0.4f, 0.98, 13, 37, 36, 26, 0),
        IRONSIDE("Ironside", "USA", 0xB8BCC4,   "33b1b1bbbbc", "dd00112a6a7", "0008222222c", "00000999999", 0.4f, 0.4f, 1.5f, -0.4f, 1.0, 13, 15, 14, 0, 30),
        VOLTA("Volta", "Switzerland", 0x3FD8C8, "33115117000", "dd000022577", "00000333466", "00000d44888", -0.2f, 0.2f, -0.5f, 0.5f, 1.12, true, 0, 38, 30, 32, 11),
        BRANNOCK("Brannock", "USA", 0xE07820,   "33251c12d2a", "dd011334655", "00997373757", "0011a3a5359", -0.4f, 0.2f, 2, 0, 1.12, 23, 14, 15, 11, 10),
        MARLOWE("Marlowe", "USA", 0xC8CCD8,     "33223333333", "dd1133324a7", "009c22222c6", "01111124b46", 0.2f, 0, 4, -0.2f, 1.02, true, false, 15, 25, 27, 31, 29),
        TAMARACK("Tamarack", "USA", 0x7A9A48,   "33858222b8c", "dd00022006c", "00022222c2a", "00000999979", 0.6f, 0.2f, 0, -0.5f, 0.96, 21, 26, 24, 37, 36),
        DUNMORE("Dunmore", "USA", 0x5AA0D0,     "31117117717", "dd000222b52", "00003333333", "00000001034", 0.2f, 0, -1.5f, 0, 0.9, 3, 5, 0, 20, 7),
        ROURKE("Rourke", "USA", 0xF0D020,       "3322a5a2a6a", "dd0011b4555", "01177731766", "0a11aa3a5b3", -0.6f, 0, 0.5f, 0.2f, 1.16, 4, 10, 15, 39, 14),
        LODESTAR("Lodestar", "USA", 0x60D0E8,   "33c5500b070", "dd119832777", "00991444466", "01111616668", -0.6f, -0.2f, 2.5f, 0.6f, 1.02, true, false, 16, 19, 38, 28, 6),
        PEMBERTON("Pemberton", "England", 0xD0C088, "33333333333", "dd0111100a5", "00000222222", "22100044bb6", 0.3f, 0.3f, 2.5f, -0.4f, 1.04, 26, 27, 25, 31, 34),
        THORNBURY("Thornbury", "England", 0x2E7D4F, "eee9979eeea", "dd00000b006", "00000003015", "222221277b7", -0.6f, -0.4f, -1, 0.6f, 1.06, 26, 31, 14, 27, 20),
        EASTWICK("Eastwick", "England", 0xC05050,   "33e2712179c", "dd00022000c", "00002222200", "0000000da80", 0.8f, 0, -2, -0.2f, 0.92, 14, 26, 0, 32, 20),
        WEISSBERG("Weissberg", "Germany", 0xD4D8DE, "33e222222e0", "dd0a22aa566", "00003333336", "00000da4b56", 0.2f, 0.2f, 1, -0.2f, 1.05, 28, 15, 27, 26, 30),
        BERGMANN("Bergmann", "Germany", 0x3A78D0,   "44444444444", "dd001111566", "00003355556", "0000d7755b5", -0.2f, 0, 0, 0.1f, 1.1, 0, 28, 11, 27, 35),
        KLEINHAUS("Kleinhaus", "Germany", 0xE8E0B0, "0ff00100007", "dd000200b05", "00000220466", "0000000dd88", 0.6f, -0.2f, -1.5f, 0.3f, 0.92, false, true, 22, 32, 31, 14, 19),
        ORSINO("Orsino", "Italy", 0xF0C818,         "efffffaaaa0", "dd008888555", "00011331156", "222a5a5b5bb", -0.5f, -0.3f, 0, 0.9f, 1.12, 4, 14, 39, 23, 0),
        TESSARO("Tessaro", "Italy", 0x50B070,       "e0007711767", "dd000022b0c", "00008223300", "0000000d3b8", 0.4f, 0, -2.5f, 0.2f, 0.92, 31, 14, 38, 16, 17),
        CASTELLAN("Castellan", "Italy", 0x8898D8,   "eedaa22aaea", "dd00121b555", "00011333156", "2222a5557b6", -0.4f, -0.2f, 1, 0.4f, 1.1, 27, 28, 25, 14, 33),
        DELACOUR("Delacour", "France", 0xD0A0C0,    "330070c7cc0", "dd0020b4576", "00000332a55", "00000060b68", 0.4f, -0.2f, 0.5f, 1.1f, 0.96, 34, 33, 36, 38, 19),
        VALMONT("Valmont", "France", 0x4868C0,      "33e1112767c", "dd00022b456", "00002223c75", "00000dc3558", 0.2f, 0, -0.5f, 0.2f, 0.95, 11, 0, 28, 22, 3),
        FJELLGARD("Fjellgard", "Sweden", 0x486898,  "33e1212ddd0", "dd000222a56", "0000222cccc", "0000000c358", 0.6f, 0.2f, 0.5f, -0.5f, 1.0, 33, 0, 25, 22, 28),
        MIZUHARA("Mizuhara", "Japan", 0xC84848,     "33121112167", "dd0112b4566", "00013333356", "00000d44548", 0, 0, -0.5f, 0.1f, 0.97, 0, 28, 11, 25, 7),
        KURODA("Kuroda", "Japan", 0xE03030,         "33e1117aaa0", "dd001884566", "00011311156", "0000a337455", -0.5f, -0.1f, 0, 0.4f, 1.12, 0, 15, 11, 14, 39),
        HAYAKAZE("Hayakaze", "Japan", 0x58C0A0,     "33017117071", "dd0000200cc", "00000222200", "0000000cd8d", 1.2f, 0, -3, 0, 0.88, false, true, 0, 3, 6, 5, 20),
        NAMSAN("Namsan", "Korea", 0x5870D8,         "33111112667", "dd000224567", "00003333466", "00000004554", 0.2f, 0, 0, 0.1f, 0.96, 28, 0, 14, 7, 32),
        LUMENAR("Lumenar", "Canada", 0xA8E8FF,      "33111110000", "dd000022577", "00000333666", "00000d44688", -0.4f, 0.3f, 0, 0.9f, 1.12, true, 28, 0, 38, 30, 25),
        QUILLON("Quillon", "USA", 0x9098A8,         "33111110000", "dd00002200c", "0000033300a", "00000d44888", 0.4f, 0.6f, 0, -0.6f, 1.1, true, 37, 26, 36, 33, 30),
        ZAVODNY("Zavodny", "Russia", 0xB03838,      "33318881171", "dd000002a50", "00000222230", "00000000009", 0.8f, 0, 0.5f, -0.4f, 0.88, 21, 33, 36, 25, 17);

        public final String display, country;
        public final int badge;
        private final String grilles, lamps, tails, wheels;
        public final float roof, belt, length, slope;
        public final double power;
        public final boolean electric, fins, cabover;
        /** Paint colours its cars usually left the factory in (Palette). */
        public final int[] colors;
        /** The grille its pickups and 4x4s wear. */
        public final int truckGrille;

        Brand(String display, String country, int badge, String grilles, String lamps, String tails, String wheels,
              float roof, float belt, float length, float slope, double power, int... colors) {
            this(display, country, badge, grilles, lamps, tails, wheels, roof, belt, length, slope, power, false, false, false, colors);
        }

        Brand(String display, String country, int badge, String grilles, String lamps, String tails, String wheels,
              float roof, float belt, float length, float slope, double power, boolean electric, int... colors) {
            this(display, country, badge, grilles, lamps, tails, wheels, roof, belt, length, slope, power, electric, false, false, colors);
        }

        Brand(String display, String country, int badge, String grilles, String lamps, String tails, String wheels,
              float roof, float belt, float length, float slope, double power, boolean fins, boolean cabover, int... colors) {
            this(display, country, badge, grilles, lamps, tails, wheels, roof, belt, length, slope, power, false, fins, cabover, colors);
        }

        Brand(String display, String country, int badge, String grilles, String lamps, String tails, String wheels,
              float roof, float belt, float length, float slope, double power, boolean electric, boolean fins, boolean cabover, int[] colors) {
            this.display = display;
            this.country = country;
            this.badge = badge;
            this.grilles = grilles;
            this.lamps = lamps;
            this.tails = tails;
            this.wheels = wheels;
            this.roof = roof;
            this.belt = belt;
            this.length = length;
            this.slope = slope;
            this.power = power;
            this.electric = electric;
            this.fins = fins;
            this.cabover = cabover;
            this.colors = colors.length == 0 ? new int[]{0} : colors;
            this.truckGrille = new int[]{1, 2, 8, 11, 12, 13}[(int) (Math.abs((long) display.hashCode()) % 6)];
        }

        /** Mostly the brand's own part for the decade; now and then one a sister model or the next decade used. */
        private static int part(String parts, int decade, java.util.Random q, int[] others) {
            int own = Character.digit(parts.charAt(decade), 36);
            return q.nextInt(5) == 0 ? others[q.nextInt(others.length)] : own;
        }

        int grille(int e, java.util.Random q) {
            return part(grilles, e, q, e <= 1 ? new int[]{3, 14} : e <= 3 ? new int[]{1, 2, 13, 5} : e <= 5 ? new int[]{1, 2, 13} : e <= 7 ? new int[]{1, 7, 13} : new int[]{6, 13, 10, 1});
        }

        int lamp(int e, java.util.Random q) {
            return part(lamps, e, q, e <= 1 ? new int[]{13} : e <= 3 ? new int[]{0, 1} : e == 4 ? new int[]{0, 1, 2} : e == 5 ? new int[]{2, 3} : e == 6 ? new int[]{11, 2} : e == 7 ? new int[]{4, 11} : new int[]{5, 6, 4});
        }

        int tail(int e, java.util.Random q) {
            return part(tails, e, q, e <= 2 ? new int[]{0, 8} : e <= 4 ? new int[]{3, 1, 2} : e <= 7 ? new int[]{3, 2} : new int[]{5, 4, 6});
        }

        int wheel(int e, java.util.Random q) {
            return part(wheels, e, q, e <= 3 ? new int[]{0, 1} : e <= 5 ? new int[]{10, 13, 0} : e <= 7 ? new int[]{3, 4, 12} : new int[]{4, 5, 11, 3});
        }
    }

    /** Only built as a modern car (no classic / 2000s versions). */
    public boolean modernOnly;
    /** Electric: one gear, instant torque. */
    public boolean electric;

    private CarType brand(Brand b, int seventies, int eighties, int mid, int modern) {
        this.brand = b;
        this.years = new int[]{eighties, mid, modern, seventies};
        return this;
    }

    /** Model year for an era (0 classic, 1 2000s, 2 modern). */
    public int year(int era) {
        return years[Math.max(0, Math.min(years.length - 1, era))];
    }

    /** Showroom cars (CarLibrary): the full design, or null for the hand-built models. */
    public Design design;

    /** A car type made from a design: one model of one brand, one model year. */
    CarType(Design d) {
        // (the design's numbers already allow for its age, so undo the era factors CarSpec applies)
        this(d.id, d.maxSpeed / CarSpec.speedMul(CarSpec.withEra(0, CarSpec.DECADES[d.decade])),
                d.accel / CarSpec.accelMul(CarSpec.withEra(0, CarSpec.DECADES[d.decade])),
                d.brake / CarSpec.brakeMul(CarSpec.withEra(0, CarSpec.DECADES[d.decade])), d.wheelbase(), d.wr / 16f, d.width(), d.height(), d.color, d.horn, d.seats(),
                Render.PROCEDURAL, "car", 1.0f, true);
        this.design = d;
        this.electric = d.electric;
        this.brand = d.brand;
        int era = CarSpec.DECADES[d.decade];
        this.years = new int[CarSpec.ERA_NAMES.length];
        java.util.Arrays.fill(years, d.year);
        this.onlyEra = era;
        this.extraDoors = d.doorList();
    }

    /** The one era this car was built in (CarSpec), or -1 if it comes in several model years. */
    public int onlyEra = -1;

    /** What a plain, unmodified one of these is (CarSpec): its own era, or the modern version. */
    public int defaultSpec() {
        return onlyEra >= 0 ? CarSpec.withEra(CarSpec.DEFAULT, onlyEra) : CarSpec.DEFAULT;
    }

    /** Filled in during registration. */
    public EntityType<CarEntity> entityType;
    public CarItem item;

    public CarType(String id, double maxSpeed, double accel, double brake, double wheelbase, float wheelRadius,
                   float width, float height, int defaultColor, float hornPitch, double[][] seats,
                   Render render, String kind, float lean, boolean paintable) {
        this.id = id;
        this.maxSpeed = maxSpeed;
        this.accel = accel;
        this.brake = brake;
        this.wheelbase = wheelbase;
        this.wheelRadius = wheelRadius;
        this.width = width;
        this.height = height;
        this.defaultColor = defaultColor;
        this.hornPitch = hornPitch;
        this.seats = seats;
        this.render = render;
        this.kind = kind;
        this.lean = lean;
        this.paintable = paintable;
    }

    /**
     * Where the fuel filler sits, in the car's model space (+x left, +y up, +z forward): on the right-hand rear quarter
     * panel just ahead of the back wheel, flush with the body (measured off each model).
     */
    public float[] fuelCap() {
        if (design != null) {
            return design.fuelCapAt();
        }
        switch (id) {
            case "sport_bike": return new float[]{0f, 0.945f, 0.22f};         // on top of the tank
            case "cruiser": return new float[]{0f, 0.955f, 0.22f};
            case "dirt_bike": return new float[]{0f, 1.08f, 0.16f};
            case "speedboat": return new float[]{-1.035f, 0.80f, -1.80f};
            case "sailboat": return new float[]{-1.125f, 0.78f, -2.0f};
            case "yacht": return new float[]{-1.56f, 1.10f, -3.0f};
            case "jet_ski": return new float[]{-0.625f, 0.40f, -0.40f};
            case "hatchback": return new float[]{-0.9375f, 0.84f, -0.5675f};
            case "wagon": return new float[]{-0.9375f, 0.84f, -0.9425f};
            case "sports": return new float[]{-0.9375f, 0.78f, -0.75f};
            case "arc": return new float[]{-0.9375f, 0.78f, -0.77f};
            case "apex": return new float[]{-0.9375f, 0.80f, -0.84f};
            case "offroader": return new float[]{-1.0f, 1.24f, -1.005f};
            case "pickup": case "suv": case "van": return new float[]{-1.0f, 1.12f, -1.005f};
            case "coupe": return new float[]{-0.9375f, 0.90f, -1.0625f};
            case "minivan": return new float[]{-1.0f, 1.12f, -1.62f};
            case "box_truck": return new float[]{-1.0f, 0.55f, -0.30f};
            case "school_bus": return new float[]{-1.25f, 0.95f, -1.40f};
            case "rv": return new float[]{-1.25f, 0.95f, -1.30f};
            default: return new float[]{-0.9375f, 0.90f, -0.9825f};   // sedan, taxi, police
        }
    }

    /**
     * One door on the car's left (+x) side; the right side mirrors it. Model space, blocks. The lower door runs zr..zf
     * (rear and front edges) from the sill to the belt line with its outer skin at xo and its inner door card at xin;
     * the window above (if any) has its glass corners at the belt (bzr..bzf, x xb) and the top (tzr..tzf, x xt), and
     * uzr..uzf is the stretch of side glass the door takes with it. Sliding doors slide back instead of swinging.
     */
    public static final class Door {
        public final float zr, zf, sill, belt, xo, xin, top, uzr, uzf, bzr, bzf, tzr, tzf, xb, xt;
        public final boolean window, sliding;
        /** Which sides have this door: bit 0 left, bit 1 right. */
        public int sides = 3;
        /** Leads to any free seat (bus and camper doors), not just the ones beside it. */
        public boolean anySeat;
        /** The door skin is white (the camper's entry door) rather than the body colour. */
        public boolean white;

        public Door white() {
            white = true;
            return this;
        }

        public Door rightOnly() {
            sides = 2;
            return this;
        }

        public Door anySeat() {
            anySeat = true;
            return this;
        }

        public boolean on(int side) {
            return (sides & (1 << side)) != 0;
        }

        Door(float zr, float zf, float sill, float belt, float xo, float xin, boolean sliding) {
            this(zr, zf, sill, belt, xo, xin, sliding, false, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }

        Door(float zr, float zf, float sill, float belt, float xo, float xin, boolean sliding, boolean window, float top,
             float uzr, float uzf, float bzr, float bzf, float tzr, float tzf, float xb, float xt) {
            float u = 1 / 16f;
            this.zr = zr * u; this.zf = zf * u; this.sill = sill * u; this.belt = belt * u; this.xo = xo * u; this.xin = xin;
            this.sliding = sliding; this.window = window; this.top = top * u; this.uzr = uzr * u; this.uzf = uzf * u;
            this.bzr = bzr * u; this.bzf = bzf * u; this.tzr = tzr * u; this.tzf = tzf * u; this.xb = xb * u; this.xt = xt * u;
        }

        /** Where the handle is (left side), for reaching out to it. */
        public float handleZ() {
            return sliding ? zf - 0.12f : zr + 0.14f;
        }
    }

    private static final Door[] NO_DOORS = {};

    /** The doors on one side, front first (pixels, measured off each model's seams, pillars and side glass). */
    public Door[] doors() {
        if (design != null) {
            return extraDoors;
        }
        float sedanIn = 0.75f - 0.103f, bigIn = 13 / 16f - 0.103f, lowIn = 0.70f - 0.103f;
        Door sedanFront = new Door(-3, 14, 4.5f, 15, 15, sedanIn, false, true, 25, -2.05f, 14.05f, -2, 14, -2, 5, 12.5f, 11);
        switch (id) {
            case "sedan": case "taxi": case "police":
                return new Door[]{sedanFront, new Door(-14, -3, 4.5f, 15, 15, sedanIn, false, true, 25, -21.95f, -3.95f, -21.9f, -4, -13, -4, 12.5f, 11)};
            case "hatchback":
                return new Door[]{sedanFront, new Door(-9, -3, 4.5f, 15, 15, sedanIn, false, true, 25, -22.05f, -3.95f, -22, -4, -19, -4, 12.5f, 11)};
            case "wagon":
                return new Door[]{sedanFront, new Door(-12.5f, -3, 4.5f, 15, 15, sedanIn, false, true, 25, -12.55f, -3.95f, -12.5f, -4, -12.5f, -4, 12.5f, 11)};
            case "arc":
                return new Door[]{new Door(-2.5f, 13, 4.5f, 14, 15, sedanIn, false, true, 25, -1.8f, 13.05f, -1.75f, 13, -1.75f, 4, 11.2f, 10.2f),
                        new Door(-14, -2.5f, 4.5f, 14, 15, sedanIn, false)};
            case "sports":
                return new Door[]{new Door(-10, 11, 3, 14, 15, lowIn, false, true, 23, -5.05f, 13.05f, -5, 13, -5, 1, 11.2f, 10.2f)};
            case "apex":
                return new Door[]{new Door(-12, 12, 3, 11, 15, lowIn, false, true, 23, -12.05f, 12.55f, -12, 12.5f, -8, 2, 11.2f, 10.2f)};
            case "pickup":
                return new Door[]{new Door(-8, 13, 7, 20, 16, bigIn, false, true, 28, -7.05f, 13.05f, -7, 13, -7, 6, 13.5f, 12.5f)};
            case "suv":
                return new Door[]{new Door(0, 13, 7, 20, 16, bigIn, false, true, 28, 0.95f, 13.05f, 1, 13, 1, 6, 13.5f, 12.5f),
                        new Door(-11.25f, 0, 7, 20, 16, bigIn, false)};
            case "van":
                return new Door[]{new Door(-1, 13, 7, 20, 16, bigIn, false, true, 28, 0.95f, 13.05f, 1, 13, 1, 6, 13.5f, 12.5f),
                        new Door(-11.5f, -1, 7, 20, 16, bigIn, true)};
            case "offroader":
                return new Door[]{new Door(-11.5f, 12.5f, 7, 20, 16, bigIn, false)};    // (drawn inside the 2 px lift)
            case "coupe":
                return new Door[]{new Door(-9, 14, 4.5f, 15, 15, sedanIn, false, true, 23, -7.05f, 14.05f, -7, 14, -7, 4, 12.5f, 11)};
            case "minivan":
                return new Door[]{new Door(-1, 13, 7, 20, 16, bigIn, false, true, 28, 0.95f, 13.05f, 1, 13, 1, 6, 13.5f, 12.5f),
                        new Door(-11.5f, -1, 7, 20, 16, bigIn, true, true, 28, -11.55f, -1.45f, -11.5f, -1.5f, -11.5f, -1.5f, 13.5f, 12.5f)};
            case "box_truck":
                return new Door[]{new Door(5, 26, 7, 20, 16, bigIn, false, true, 28, 5.95f, 26.05f, 6, 26, 6, 19, 13.5f, 12.5f)};
            case "school_bus":
                return new Door[]{new Door(18, 28, 10, 30, 20, 1.12f, true, true, 44, 18.5f, 27.5f, 18.5f, 27.5f, 18.5f, 27.5f, 20, 20)
                        .rightOnly().anySeat()};
            case "rv":
                return new Door[]{new Door(27, 45, 7, 20, 16, bigIn, false, true, 28, 26.95f, 45.05f, 27, 45, 27, 38, 13.5f, 12.5f),
                        new Door(-16, 0, 10.4f, 44, 20, 1.12f, false).rightOnly().anySeat().white()};
            default:
                return extraDoors != null ? extraDoors : NO_DOORS;
        }
    }

    /** The body's real footprint for aiming at it: {half width, rear z, front z, height} (blocks, model space). */
    public float[] extent() {
        if (design != null) {
            return new float[]{design.hw / 16f, design.tail / 16f, design.nose / 16f, height};
        }
        switch (id) {
            case "school_bus": return new float[]{1.3f, -4.05f, 3.25f, 3.2f};
            case "sport_bike": case "cruiser": case "dirt_bike": return new float[]{0.36f, -1.05f, 1.10f, 1.3f};
            case "speedboat": return new float[]{1.1f, -2.5f, 2.5f, 1.6f};
            case "sailboat": return new float[]{1.15f, -2.75f, 2.75f, 2.2f};
            case "yacht": return new float[]{1.65f, -4.5f, 4.0f, 3.4f};
            case "jet_ski": return new float[]{0.65f, -1.05f, 1.0f, 1.1f};
            case "rv": return new float[]{1.3f, -3.8f, 4.45f, 3.3f};
            case "box_truck": return new float[]{1.25f, -3.15f, 3.25f, 3.3f};
            case "minivan": case "van": case "suv": case "pickup": case "offroader": return new float[]{width / 2f, -2.5f, 2.45f, height};
            default: return new float[]{width / 2f, -2.15f, 2.15f, height};
        }
    }

    /** Box trucks carry cargo: inventory slots (0 = none). */
    public int cargoSlots() {
        if (design != null) {
            return design.cargo;
        }
        return "box_truck".equals(id) ? 54 : "rv".equals(id) ? 27 : 0;
    }

    /** How far the body is lifted above its model coordinates (the off-roader's lift kit), blocks. */
    public float bodyLift() {
        return "offroader".equals(id) ? 2 / 16f : 0f;
    }

    /** Doors for vehicles defined elsewhere (set by their model code). */
    public Door[] extraDoors;

    /** How thirsty the engine is, compared with the sedan. */
    public double fuelUse() {
        if (design != null) {
            return design.fuelUse;
        }
        switch (id) {
            case "sport_bike": case "dirt_bike": return 0.55;
            case "cruiser": return 0.6;
            case "speedboat": return 1.6;
            case "yacht": return 2.2;
            case "jet_ski": return 0.9;
            case "sailboat": return 0.0;
            case "hatchback": return 0.8;
            case "arc": return 0.85;
            case "wagon": case "taxi": return 1.05;
            case "police": case "sports": return 1.3;
            case "suv": case "van": return 1.4;
            case "pickup": case "offroader": return 1.5;
            case "apex": return 1.6;
            case "coupe": return 1.15;
            case "minivan": return 1.2;
            case "box_truck": case "rv": return 1.9;
            case "school_bus": return 2.0;
            default: return isBike() ? 0.5 : 1.0;
        }
    }

    /** Litres the tank holds (for the electric Arc: charge, still filled at a pump). */
    public double fuelCapacity() {
        if (design != null) {
            return design.tank;
        }
        switch (id) {
            case "sport_bike": case "dirt_bike": return 18;
            case "cruiser": return 22;
            case "speedboat": return 90;
            case "yacht": return 220;
            case "jet_ski": return 45;
            case "hatchback": return 40;
            case "sports": return 55;
            case "suv": return 70;
            case "pickup": return 80;
            case "police": return 60;
            case "wagon": return 55;
            case "van": return 75;
            case "offroader": return 70;
            case "apex": return 65;
            case "arc": return 60;
            case "coupe": return 55;
            case "minivan": return 70;
            case "box_truck": return 150;
            case "school_bus": return 200;
            case "rv": return 180;
            default: return isBike() ? 15 : 50;
        }
    }

    /** What sort of vehicle it is, for handling: a showroom segment, or the nearest one to a hand-built model. */
    public String segment() {
        if (design != null) {
            return design.segment;
        }
        return switch (id) {
            case "sports", "coupe" -> "sport";
            case "apex" -> "super";
            case "hatchback" -> "small";
            case "wagon" -> "wagon";
            case "taxi" -> "taxi";
            case "police" -> "exec";
            case "pickup" -> "pickup";
            case "suv" -> "suv";
            case "offroader" -> "offroad";
            case "van", "box_truck", "school_bus", "rv" -> "van";
            case "minivan" -> "mpv";
            default -> isBike() ? "dirt_bike".equals(id) ? "offroad" : "bike" : "sedan";
        };
    }

    /** Share of the engine's push that goes to the front wheels: 0 rear-wheel drive, 1 front-wheel drive, between = all four. */
    public double driveFront(int era) {
        int decade = 0;
        while (decade < CarSpec.DECADES.length - 1 && CarSpec.DECADES[decade] != era) {
            decade++;
        }
        boolean old = decade < Design.E80;
        return switch (segment()) {
            case "suv", "offroad", "pickup" -> isBike() ? 0 : 0.45;
            case "small", "micro", "compact", "mpv" -> old && decade < Design.E70 ? 0 : 1;
            case "wagon" -> old ? 0 : 0.5;
            case "sedan" -> old ? 0 : 1;
            case "super" -> decade >= Design.E20 ? 0.3 : 0;
            default -> electric ? 0.45 : 0;
        };
    }

    /** 0 = low sports car on road tyres .. 1 = built for mud. */
    public double offroad() {
        return switch (segment()) {
            case "offroad" -> 1.0;
            case "pickup" -> 0.75;
            case "suv" -> 0.65;
            case "wagon", "van", "mpv" -> 0.35;
            case "sport", "coupe", "roadster", "muscle", "hotrod" -> 0.1;
            case "super" -> 0.0;
            default -> 0.25;
        };
    }

    /** Weight compared with an ordinary saloon, for shunts and towing. */
    public double mass() {
        if (isBike()) {
            return 0.2;
        }
        float[] e = extent();
        return Math.max(0.4, 2 * e[0] * (e[2] - e[1]) * Math.min(3.0, e[3]) / 14.6);
    }

    public boolean isMesh() {
        return render != Render.PROCEDURAL;
    }

    public boolean isPaintable() {
        return paintable;
    }

    public boolean isBike() {
        return "bike".equals(kind);
    }

    static CarType register(CarType type) {
        ALL.add(type);
        return type;
    }

    /** All vehicle types, built-ins first. Call after {@link ImportedCars#load()}. */
    public static CarType[] values() {
        return ALL.toArray(new CarType[0]);
    }
}
