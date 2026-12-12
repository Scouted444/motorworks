package com.motorworks;

/**
 * Sixteen car paint colours. The index matches vanilla {@code DyeColor#getId()},
 * so right-clicking a car with any dye repaints it.
 *
 * The RGB values must stay in sync with tools/gen_assets.py (which bakes them into the entity palette texture).
 */
public final class Palette {
    public static final String[] NAMES = {
            "White", "Orange", "Magenta", "Light Blue", "Yellow", "Lime", "Pink", "Gray",
            "Light Gray", "Cyan", "Purple", "Blue", "Brown", "Green", "Red", "Black"
    };

    public static final int[] RGB = {
            0xECEEF0, 0xE8781E, 0xB43296, 0x5AAAE1, 0xF5C828, 0x78BE32, 0xEB8CAA, 0x5A5F64,
            0xAAAFB4, 0x1E96A0, 0x643CA0, 0x1E50BE, 0x6E462D, 0x236E3C, 0xC81E23, 0x1C1C20
    };

    private Palette() {
    }

    public static int clamp(int color) {
        return Math.floorMod(color, NAMES.length);
    }

    public static int rgb(int color) {
        return RGB[clamp(color)];
    }
}
