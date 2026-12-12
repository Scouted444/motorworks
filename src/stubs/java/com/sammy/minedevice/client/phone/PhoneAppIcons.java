package com.sammy.minedevice.client.phone;

/** Stub (MineDevice). */
final class PhoneAppIcons {
    static Glyph glyph(String key, int[] palette, String... rows) {
        return null;
    }

    record AppIcon(int[] bands, Glyph glyph) {
    }

    record Glyph(int width, int height, int[][] runs) {
    }
}
