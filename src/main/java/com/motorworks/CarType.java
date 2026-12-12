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
