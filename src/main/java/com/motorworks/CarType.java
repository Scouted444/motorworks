package com.motorworks;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.EntityType;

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
            new double[][]{{-0.62, 0.95, 1.13}, {0.62, 0.95, 1.13}, {0.66, -0.45, 1.13}, {-0.90, -3.25, 1.13}, {0.90, -3.25, 1.13},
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
    private static double[][] busSeats() {
        double[][] s = new double[13][];
        s[0] = new double[]{-0.75, 1.45, 0.40};
        int k = 1;
        for (int row = 0; row < 6; row++) {
            double z = (14 - 14 * row) / 16.0 + 0.05;
            s[k++] = new double[]{-0.75, z, 0.48};
            s[k++] = new double[]{0.75, z, 0.48};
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

    public enum Brand {
        NONE("", 0xD6D9DE), HALDEN("Halden", 0xD8B04A), NORDVIK("Nordvik", 0x4A86D8), VANTERA("Vantera", 0xD84A4A),
        KESTREL("Kestrel", 0x4AA86A), IRONSIDE("Ironside", 0xB8BCC4), VOLTA("Volta", 0x3FD8C8);

        public final String display;
        public final int badge;

        Brand(String display, int badge) {
            this.display = display;
            this.badge = badge;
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
        return years[Math.max(0, Math.min(3, era))];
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
        switch (id) {
            case "sport_bike": return new float[]{0f, 0.945f, 0.22f};         // on top of the tank
            case "cruiser": return new float[]{0f, 0.955f, 0.22f};
            case "dirt_bike": return new float[]{0f, 1.08f, 0.16f};
            case "speedboat": return new float[]{-1.0625f, 0.80f, -1.80f};
            case "sailboat": return new float[]{-1.125f, 0.78f, -2.0f};
            case "yacht": return new float[]{-1.625f, 1.10f, -3.0f};
            case "jet_ski": return new float[]{-0.625f, 0.50f, -0.40f};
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
                return new Door[]{new Door(27, 45, 7, 20, 16, bigIn, false, true, 28, 27.05f, 45.05f, 27, 45, 27, 38, 13.5f, 12.5f),
                        new Door(-16, 0, 10.4f, 44, 20, 1.12f, false).rightOnly().anySeat().white()};
            default:
                return extraDoors != null ? extraDoors : NO_DOORS;
        }
    }

    /** The body's real footprint for aiming at it: {half width, rear z, front z, height} (blocks, model space). */
    public float[] extent() {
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
