package com.motorworks;

/**
 * Car paint colours. The first sixteen match vanilla {@code DyeColor#getId()},
 * so right-clicking a car with any dye repaints it; the rest are factory shades, mixed with the spray gun.
 *
 * The RGB values must stay in sync with tools/gen_assets.py (which bakes them into the entity palette texture).
 */
public final class Palette {
    public static final String[] NAMES = {
            "White", "Orange", "Magenta", "Light Blue", "Yellow", "Lime", "Pink", "Gray",
            "Light Gray", "Cyan", "Purple", "Blue", "Brown", "Green", "Red", "Black",
            "Seafoam", "Cream", "Coral", "Powder Blue", "Butter", "Avocado", "Harvest Gold", "Burnt Orange",
            "Cocoa", "Maroon", "Racing Green", "Midnight Blue", "Silver", "Champagne", "Graphite", "Ivory",
            "Teal", "Slate Blue", "Plum", "Copper", "Sand", "Olive", "Ice Blue", "Acid Green"
    };

    public static final int[] RGB = {
            0xECEEF0, 0xE8781E, 0xB43296, 0x5AAAE1, 0xF5C828, 0x78BE32, 0xEB8CAA, 0x5A5F64,
            0xAAAFB4, 0x1E96A0, 0x643CA0, 0x1E50BE, 0x6E462D, 0x236E3C, 0xC81E23, 0x1C1C20,
            0x9FD8C0, 0xEFE3C0, 0xEE8C78, 0xA9CBE4, 0xF3E08C, 0x7C8A3C, 0xD09A2C, 0xBE5A22,
            0x4E3428, 0x6E1A24, 0x12442C, 0x18244E, 0xC4C8CE, 0xD6C6A4, 0x3C4046, 0xF4F0E2,
            0x1C6E72, 0x55708E, 0x4C2450, 0xA8623A, 0xCDB78C, 0x5C6034, 0xC6E2EE, 0xB4DC28
    };

    /** How many of the colours are dyes (the rest need the spray gun). */
    public static final int DYES = 16;

    private Palette() {
    }

    public static int clamp(int color) {
        return Math.floorMod(color, NAMES.length);
    }

    public static int rgb(int color) {
        return RGB[clamp(color)];
    }
}
