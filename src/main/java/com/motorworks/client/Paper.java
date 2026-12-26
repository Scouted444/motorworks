package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The printed-brochure look shared by the catalogue and the paint chart: paper, ink and one spot colour. */
@Environment(EnvType.CLIENT)
final class Paper {
    static final int SHEET = 0xFFE8DFC8, PLATE = 0xFFF4EEDD, INK = 0xFF2A2520, FADED = 0xFF7C715C, RULE = 0xFFBFB396, SPOT = 0xFFB0281E, HOVER = 0xFFDACFB2;

    private Paper() {
    }

    static void sheet(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
        ctx.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x70000000);
        ctx.fill(x, y, x + w, y + h, SHEET);
        ctx.fill(x, y, x + w, y + 3, SPOT);
    }

    static void plate(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + h, RULE);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, PLATE);
    }

    static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
