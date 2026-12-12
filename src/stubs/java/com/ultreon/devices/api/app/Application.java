package com.ultreon.devices.api.app;

import com.ultreon.devices.core.Laptop;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.nbt.NbtCompound;

/** Stub (Devices Mod). */
public abstract class Application {
    public Application() {
    }

    protected final void addComponent(Component c) {
    }

    protected final void setDefaultWidth(int width) {
    }

    protected final void setDefaultHeight(int height) {
    }

    public abstract void init(NbtCompound intent);

    public void onTick() {
    }

    public void render(DrawContext graphics, Laptop laptop, MinecraftClient mc, int x, int y, int mouseX, int mouseY, boolean active, float partialTicks) {
    }

    public abstract void load(NbtCompound tag);

    public abstract void save(NbtCompound tag);

    public final int getWidth() {
        return 0;
    }

    public final int getHeight() {
        return 0;
    }
}
