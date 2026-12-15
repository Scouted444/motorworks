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
            case "hatchback": return new float[]{-0.9375f, 0.84f, -0.5675f};
            case "wagon": return new float[]{-0.9375f, 0.84f, -0.9425f};
            case "sports": return new float[]{-0.9375f, 0.78f, -0.75f};
            case "arc": return new float[]{-0.9375f, 0.78f, -0.77f};
            case "apex": return new float[]{-0.9375f, 0.80f, -0.84f};
            case "offroader": return new float[]{-1.0f, 1.24f, -1.005f};
            case "pickup": case "suv": case "van": return new float[]{-1.0f, 1.12f, -1.005f};
            default: return new float[]{-0.9375f, 0.90f, -0.9825f};   // sedan, taxi, police
        }
    }

    /** How thirsty the engine is, compared with the sedan. */
    public double fuelUse() {
        switch (id) {
            case "hatchback": return 0.8;
            case "arc": return 0.85;
            case "wagon": case "taxi": return 1.05;
            case "police": case "sports": return 1.3;
            case "suv": case "van": return 1.4;
            case "pickup": case "offroader": return 1.5;
            case "apex": return 1.6;
            default: return isBike() ? 0.5 : 1.0;
        }
    }

    /** Litres the tank holds (for the electric Arc: charge, still filled at a pump). */
    public double fuelCapacity() {
        switch (id) {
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
