package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;

/** Your own settings for Motorworks (opened from Mod Menu, or the gear on a car's touchscreen). */
@Environment(EnvType.CLIENT)
public class PrefsScreen extends Screen {
    private final Screen parent;

    public PrefsScreen(Screen parent) {
        super(Text.translatable("config.motorworks.title"));
        this.parent = parent;
    }

    private static Text label(ClientPrefs.Pref p) {
        return Text.literal(p.title + ": ").append(Text.literal(p == ClientPrefs.Pref.MPH ? (p.on() ? "mph" : "km/h") : p.on() ? "On" : "Off"));
    }

    @Override
    protected void init() {
        ClientPrefs.Pref[] all = ClientPrefs.Pref.values();
        int w = Math.min(240, width - 40), y = Math.max(36, height / 2 - all.length * 12);
        for (ClientPrefs.Pref p : all) {
            addDrawableChild(ButtonWidget.builder(label(p), b -> {
                p.toggle();
                b.setMessage(label(p));
            }).dimensions(width / 2 - w / 2, y, w, 20).tooltip(Tooltip.of(Text.literal(p.help))).build());
            y += 24;
        }
        addDrawableChild(ButtonWidget.builder(ScreenTexts.DONE, b -> close()).dimensions(width / 2 - 75, Math.min(height - 28, y + 14), 150, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 14, 0xFFFFFF);
        Widgets.draw(drawables, ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (client != null) {
            client.setScreen(parent);
        }
    }
}
