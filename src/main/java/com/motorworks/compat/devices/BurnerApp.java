package com.motorworks.compat.devices;

import com.motorworks.client.Showroom;
import com.ultreon.devices.api.app.Application;
import com.ultreon.devices.api.app.component.Button;
import com.ultreon.devices.core.Laptop;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.nbt.NbtCompound;

import java.util.List;

/** Laptop app: burns songs from your motorworks_music folder onto Blank CDs in your inventory. */
public class BurnerApp extends Application {
    private static final int W = 232, H = 140, ROWS = 5;
    private final Button[] rows = new Button[ROWS];
    private int page;

    @Override
    public void init(NbtCompound intent) {
        setDefaultWidth(W);
        setDefaultHeight(H);
        for (int i = 0; i < ROWS; i++) {
            int row = i;
            rows[i] = new Button(6, 20 + i * 18, W - 12, 16, "");
            rows[i].setClickListener((mx, my, b) -> {
                List<String> songs = Showroom.songs();
                int idx = page * ROWS + row;
                if (idx < songs.size() && Showroom.blankCds() > 0) {
                    Showroom.burn(songs.get(idx));
                }
            });
            addComponent(rows[i]);
        }
        Button prev = new Button(6, H - 22, 20, 16, "<");
        prev.setClickListener((mx, my, b) -> page = Math.max(0, page - 1));
        Button next = new Button(30, H - 22, 20, 16, ">");
        next.setClickListener((mx, my, b) -> page++);
        Button folder = new Button(W - 96, H - 22, 90, 16, "Music folder");
        folder.setClickListener((mx, my, b) -> Showroom.openMusicFolder());
        addComponent(prev);
        addComponent(next);
        addComponent(folder);
    }

    @Override
    public void onTick() {
        List<String> songs = Showroom.songs();
        int pages = Math.max(1, (songs.size() + ROWS - 1) / ROWS);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < ROWS; i++) {
            int idx = page * ROWS + i;
            boolean has = idx < songs.size();
            rows[i].setVisible(has);
            if (has) {
                String t = Showroom.title(songs.get(idx));
                rows[i].setText((t.length() > 30 ? t.substring(0, 29) + "..." : t));
                rows[i].setEnabled(Showroom.blankCds() > 0);
            }
        }
    }

    @Override
    public void render(DrawContext ctx, Laptop laptop, MinecraftClient mc, int x, int y, int mouseX, int mouseY, boolean active, float partialTicks) {
        ctx.fill(x, y, x + W, y + H, 0xFF1B222E);
        super.render(ctx, laptop, mc, x, y, mouseX, mouseY, active, partialTicks);
        int blanks = Showroom.blankCds();
        ctx.drawText(mc.textRenderer, blanks > 0 ? "Click a song to burn it (" + blanks + " blank CDs)" : "You need Blank CDs in your inventory",
                x + 6, y + 6, blanks > 0 ? 0xFFB8C8E0 : 0xFFFF8080, false);
        List<String> songs = Showroom.songs();
        if (songs.isEmpty()) {
            ctx.drawText(mc.textRenderer, "No songs yet: put .mp3 files in", x + 6, y + 34, 0xFF8FA3C0, false);
            ctx.drawText(mc.textRenderer, ".minecraft/motorworks_music", x + 6, y + 46, 0xFFFFD27F, false);
        } else {
            int pages = Math.max(1, (songs.size() + ROWS - 1) / ROWS);
            ctx.drawText(mc.textRenderer, (page + 1) + "/" + pages, x + 56, y + H - 18, 0xFF8FA3C0, false);
        }
    }

    @Override
    public void load(NbtCompound tag) {
    }

    @Override
    public void save(NbtCompound tag) {
    }
}
