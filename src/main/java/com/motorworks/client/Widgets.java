package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;

import java.util.List;

/** Since 1.20.2 Screen.render paints the background again before the buttons, over anything drawn so far: this draws only the buttons. */
@Environment(EnvType.CLIENT)
final class Widgets {
    private Widgets() {
    }

    static void draw(List<Drawable> drawables, DrawContext ctx, int mouseX, int mouseY, float delta) {
        for (Drawable d : drawables) {
            d.render(ctx, mouseX, mouseY, delta);
        }
    }
}
