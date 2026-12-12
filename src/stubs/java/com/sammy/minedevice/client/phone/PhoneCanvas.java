package com.sammy.minedevice.client.phone;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Stub (MineDevice). */
public final class PhoneCanvas {
    public static int mix(int a, int b, float t) {
        return 0;
    }

    public static boolean isDark() {
        return false;
    }

    public int width() {
        return 0;
    }

    public int height() {
        return 0;
    }

    public TextRenderer font() {
        return null;
    }

    public DrawContext graphics() {
        return null;
    }

    public boolean button(String id, int x, int y, int w, int h, Runnable onClick) {
        return false;
    }

    public float hover(String id) {
        return 0f;
    }

    public void fill(int x, int y, int w, int h, int color) {
    }

    public void roundRect(int x, int y, int w, int h, int radius, int color) {
    }

    public int textWidth(String s) {
        return 0;
    }

    public void text(String s, int x, int y, int color) {
    }

    public void text(String s, int x, int y, int color, int scale) {
    }

    public float unit() {
        return 1f;
    }
}
