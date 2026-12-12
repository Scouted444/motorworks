package com.motorworks.compat.devices;

import com.motorworks.client.Showroom;
import com.ultreon.devices.api.app.Application;
import com.ultreon.devices.api.app.component.Button;
import com.ultreon.devices.core.Laptop;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.nbt.NbtCompound;

/** Laptop app: the Motorworks dealership. Pick a car, year and colour, pay in emeralds, and it's delivered to you. */
public class DealerApp extends Application {
    private static final int W = 232, H = 132;
    private Button order;

    @Override
    public void init(NbtCompound intent) {
        setDefaultWidth(W);
        setDefaultHeight(H);
        arrows(6, d -> Showroom.nextModel(d));
        arrows(28, d -> Showroom.nextYear(d));
        arrows(50, d -> Showroom.nextColor(d));
        order = new Button(6, H - 22, W - 12, 16, "Order");
        order.setClickListener((mx, my, b) -> Showroom.order());
        addComponent(order);
    }

    private void arrows(int y, java.util.function.IntConsumer step) {
        Button prev = new Button(6, y, 16, 16, "<");
        prev.setClickListener((mx, my, b) -> step.accept(-1));
        Button next = new Button(128, y, 16, 16, ">");
        next.setClickListener((mx, my, b) -> step.accept(1));
        addComponent(prev);
        addComponent(next);
    }

    @Override
    public void onTick() {
        if (order != null) {
            order.setText(Showroom.canAfford() ? "Order and deliver" : "Not enough emeralds");
            order.setEnabled(Showroom.canAfford());
        }
    }

    @Override
    public void render(DrawContext ctx, Laptop laptop, MinecraftClient mc, int x, int y, int mouseX, int mouseY, boolean active, float partialTicks) {
        ctx.fill(x, y, x + W, y + H, 0xFF1B222E);
        ctx.fill(x + 150, y + 4, x + W - 4, y + 86, 0xFF273142);
        super.render(ctx, laptop, mc, x, y, mouseX, mouseY, active, partialTicks);
        centred(ctx, mc, Showroom.modelName(), x + 75, y + 10, 0xFFFFFFFF);
        centred(ctx, mc, Showroom.yearName(), x + 75, y + 32, 0xFFB8C8E0);
        ctx.fill(x + 30, y + 52, x + 42, y + 64, 0xFF000000);
        ctx.fill(x + 31, y + 53, x + 41, y + 63, Showroom.colorArgb());
        ctx.drawText(mc.textRenderer, Showroom.colorName(), x + 46, y + 54, 0xFFB8C8E0, false);
        ctx.drawText(mc.textRenderer, "Top speed " + Showroom.topSpeed(), x + 6, y + 74, 0xFF8FA3C0, false);
        ctx.drawText(mc.textRenderer, Showroom.priceText(), x + 6, y + 88, Showroom.canAfford() ? 0xFF7CFC9A : 0xFFFF8080, false);
        // the car itself, big
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x + 158, y + 13, 0);
        ctx.getMatrices().scale(4f, 4f, 1f);
        ctx.drawItem(Showroom.preview(), 0, 0);
        ctx.getMatrices().pop();
    }

    private static void centred(DrawContext ctx, MinecraftClient mc, String s, int cx, int y, int color) {
        ctx.drawText(mc.textRenderer, s, cx - mc.textRenderer.getWidth(s) / 2, y, color, false);
    }

    @Override
    public void load(NbtCompound tag) {
    }

    @Override
    public void save(NbtCompound tag) {
    }
}
