package com.motorworks.client;

import com.motorworks.mc.Net;
import com.motorworks.Motorworks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** CD burner: pick a song from your motorworks_music folder to burn onto the blank CD you're holding. */
@Environment(EnvType.CLIENT)
public class BurnScreen extends Screen {
    private final InteractionHand hand;
    private final List<String> files = new ArrayList<>();
    private int page;
    private static final int PER_PAGE = 8;

    public BurnScreen(InteractionHand hand) {
        super(Component.literal("Burn a CD"));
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
            addRenderableWidget(Button.builder(Component.literal(shown), b -> burn(name))
                    .bounds(cx - 130, top + 34 + (i - from) * 22, 260, 20).build());
        }
        if (page > 0) {
            addRenderableWidget(Button.builder(Component.literal("<"), b -> {
                page--;
                rebuildWidgets();
            }).bounds(cx - 130, top + 34 + PER_PAGE * 22, 30, 20).build());
        }
        if (from + PER_PAGE < files.size()) {
            addRenderableWidget(Button.builder(Component.literal(">"), b -> {
                page++;
                rebuildWidgets();
            }).bounds(cx + 100, top + 34 + PER_PAGE * 22, 30, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Open music folder"), b -> com.mojang.blaze3d.Blaze3D.openPath(FileSoundInstance.musicFolder()))
                .bounds(cx - 95, top + 60 + PER_PAGE * 22, 110, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Refresh"), b -> rebuildWidgets())
                .bounds(cx + 20, top + 60 + PER_PAGE * 22, 75, 20).build());
    }

    private void burn(String file) {
        FriendlyByteBuf buf = Net.buf();
        buf.writeVarInt(hand == InteractionHand.OFF_HAND ? 1 : 0);
        buf.writeUtf(file, 200);
        NetClient.toServer(Motorworks.BURN_PACKET, buf);
        onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        int mouseX = ctx.mouseX(), mouseY = ctx.mouseY();
        int cx = width / 2, top = height / 2 - 110;
        ctx.centeredText(font, "Burn a song onto your blank CD", cx, top + 8, 0xFFFFFFFF);
        ctx.centeredText(font, files.isEmpty()
                ? "No songs yet: put MP3 or OGG files in .minecraft/motorworks_music, then Refresh"
                : "Pick a song (" + files.size() + " in your music folder)", cx, top + 20, 0xFFA0B0C8);
        super.extractRenderState(ctx);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
