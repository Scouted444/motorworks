package com.motorworks;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/**
 * The three trailers. Model space is the same as the cars' (+x left, +y up, +z forward, blocks) with the origin on the
 * ground under the axle(s), so a trailer pivots about its wheels while the tongue tip follows the car's hitch.
 */
public enum TrailerType {
    /** An open box trailer with a 27-slot load bed. */
    UTILITY("utility_trailer", 0.95f, -1.10f, 0.90f, 1.90f, 1.10f, 0.30f, 6),
    /** A little travel trailer: bed, kitchen, dinette, three seats, one door on the kerb side. */
    CAMPER("camper_trailer", 1.10f, -2.20f, 1.60f, 2.60f, 2.90f, 0.35f, 10),
    /** A flat car hauler on tandem axles: drive a car up onto the deck, get out, and it's strapped down. */
    HAULER("car_hauler", 1.15f, -3.00f, 1.70f, 2.60f, 0.80f, 0.33f, 13);

    public final String id;
    /** Half width, rear and front of the body, tongue tip (the hitch point), height, wheel radius. */
    public final float halfWidth, rearZ, frontZ, hitchZ, height, wheelR;
    /** Default paint colour (Palette index). */
    public final int defaultColor;

    public EntityType<TrailerEntity> entityType;
    public Item item;

    TrailerType(String id, float halfWidth, float rearZ, float frontZ, float hitchZ, float height, float wheelR, int defaultColor) {
        this.id = id;
        this.halfWidth = halfWidth;
        this.rearZ = rearZ;
        this.frontZ = frontZ;
        this.hitchZ = hitchZ;
        this.height = height;
        this.wheelR = wheelR;
        this.defaultColor = defaultColor;
    }

    /** Storage slots (utility trailer only). */
    public int slots() {
        return this == HAULER ? 0 : 27;              // the camper's 27 are its pantry
    }

    /** Camper seats: {x (right +), z, y} like CarType seats. */
    public static final double[][] CAMPER_SEATS = {{-0.69, 0.19, 0.55}, {-0.69, 1.31, 0.55}, {0.0, -1.70, 0.86}};

    /** Car hauler: where a loaded car sits (z, deck height). */
    public static final float DECK_Z = -0.70f, DECK_Y = 0.72f;

    /** Camper door (kerb side, -x): z range and the height you can click it at. */
    public static final float DOOR_ZR = 0.4375f, DOOR_ZF = 1.4375f, DOOR_Y0 = 0.81f, DOOR_Y1 = 2.69f;
}
