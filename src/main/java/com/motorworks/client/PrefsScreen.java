package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Your own settings for Motorworks (opened from Mod Menu, or the gear on a car's touchscreen). */
@Environment(EnvType.CLIENT)
public class PrefsScreen extends Screen {
    private final Screen parent;

    public PrefsScreen(Screen parent) {
        super(Component.translatable("config.motorworks.title"));
        this.parent = parent;
    }

    private static Component label(ClientPrefs.Pref p) {
        return Component.literal(p.title + ": ").append(Component.literal(p == ClientPrefs.Pref.MPH ? (p.on() ? "mph" : "km/h") : p.on() ? "On" : "Off"));
    }

    @Override
    protected void init() {
        ClientPrefs.Pref[] all = ClientPrefs.Pref.values();
        int w = Math.min(240, width - 40), y = Math.max(36, height / 2 - all.length * 12);
        for (ClientPrefs.Pref p : all) {
            addRenderableWidget(Button.builder(label(p), b -> {
                p.toggle();
                b.setMessage(label(p));
            }).bounds(width / 2 - w / 2, y, w, 20).tooltip(Tooltip.create(Component.literal(p.help))).build());
            y += 24;
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 75, Math.min(height - 28, y + 14), 150, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        int mouseX = ctx.mouseX(), mouseY = ctx.mouseY();
        ctx.centeredText(font, title, width / 2, 14, 0xFFFFFFFF);
        super.extractRenderState(ctx);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.gui.setScreen(parent);
        }
    }
}
