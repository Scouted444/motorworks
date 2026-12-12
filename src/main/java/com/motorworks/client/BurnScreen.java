package com.motorworks.client;

import com.motorworks.Motorworks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** CD burner: pick a song from your motorworks_music folder to burn onto the blank CD you're holding. */
@Environment(EnvType.CLIENT)
public class BurnScreen extends Screen {
    private final Hand hand;
    private final List<String> files = new ArrayList<>();
    private int page;
    private static final int PER_PAGE = 8;

    public BurnScreen(Hand hand) {
        super(Text.literal("Burn a CD"));
        this.hand = hand;
    }

    private void scan() {
        files.clear();
        try (Stream<Path> list = Files.list(FileSoundInstance.musicFolder())) {
            list.filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .filter(n -> n.toLowerCase().endsWith(".mp3") || n.toLowerCase().endsWith(".ogg"))
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .forEach(files::add);
        } catch (IOException ignored) {
        }
    }

    @Override
    protected void init() {
        scan();
        int cx = width / 2, top = height / 2 - 110;
        int from = page * PER_PAGE;
        for (int i = from; i < Math.min(files.size(), from + PER_PAGE); i++) {
            String name = files.get(i);
            String shown = name.length() > 40 ? name.substring(0, 37) + "..." : name;
            addDrawableChild(ButtonWidget.builder(Text.literal(shown), b -> burn(name))
                    .dimensions(cx - 130, top + 34 + (i - from) * 22, 260, 20).build());
        }
        if (page > 0) {
            addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
                page--;
                clearAndInit();
            }).dimensions(cx - 130, top + 34 + PER_PAGE * 22, 30, 20).build());
        }
        if (from + PER_PAGE < files.size()) {
            addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
                page++;
                clearAndInit();
            }).dimensions(cx + 100, top + 34 + PER_PAGE * 22, 30, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Open music folder"), b -> Util.getOperatingSystem().open(FileSoundInstance.musicFolder().toFile()))
                .dimensions(cx - 95, top + 60 + PER_PAGE * 22, 110, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Refresh"), b -> clearAndInit())
                .dimensions(cx + 20, top + 60 + PER_PAGE * 22, 75, 20).build());
    }

    private void burn(String file) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(hand == Hand.OFF_HAND ? 1 : 0);
        buf.writeString(file, 200);
        ClientPlayNetworking.send(Motorworks.BURN_PACKET, buf);
        close();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        int cx = width / 2, top = height / 2 - 110;
        ctx.drawCenteredTextWithShadow(textRenderer, "Burn a song onto your blank CD", cx, top + 8, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, files.isEmpty()
                ? "No songs yet: put MP3 or OGG files in .minecraft/motorworks_music, then Refresh"
                : "Pick a song (" + files.size() + " in your music folder)", cx, top + 20, 0xA0B0C8);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
