package com.motorworks.client;

import com.motorworks.Motorworks;
import com.motorworks.Palette;
import com.motorworks.ToolItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

/** The spray gun's paint chart: click a chip to load that colour. */
@Environment(EnvType.CLIENT)
public class PaletteScreen extends Screen {
    private static final int COLS = 8, CHIP = 24, GAP = 4;
    private final Hand hand;

    public PaletteScreen(Hand hand) {
        super(Text.literal("Paint chart"));
        this.hand = hand;
    }

    private int rows() { return (Palette.NAMES.length + COLS - 1) / COLS; }
    private int w() { return COLS * (CHIP + GAP) + GAP + 12; }
    private int h() { return rows() * (CHIP + GAP) + GAP + 34; }
    private int x0() { return (width - w()) / 2; }
    private int y0() { return (height - h()) / 2; }

    private int chipAt(double mx, double my) {
        int gx = x0() + 6 + GAP, gy = y0() + 18 + GAP;
        for (int i = 0; i < Palette.NAMES.length; i++) {
            if (Paper.in(mx, my, gx + i % COLS * (CHIP + GAP), gy + i / COLS * (CHIP + GAP), CHIP, CHIP)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        int x = x0(), y = y0(), at = chipAt(mouseX, mouseY), now = ToolItem.color(client.player.getStackInHand(hand));
        Paper.sheet(ctx, x, y, w(), h());
        ctx.drawText(textRenderer, "Paint chart", x + 10, y + 8, Paper.INK, false);
        String name = Palette.NAMES[at >= 0 ? at : now];
        ctx.drawText(textRenderer, name, x + w() - 10 - textRenderer.getWidth(name), y + 8, at >= 0 ? Paper.SPOT : Paper.FADED, false);
        int gx = x + 6 + GAP, gy = y + 18 + GAP;
        for (int i = 0; i < Palette.NAMES.length; i++) {
            int cx = gx + i % COLS * (CHIP + GAP), cy = gy + i / COLS * (CHIP + GAP);
            int edge = i == now ? Paper.SPOT : i == at ? Paper.INK : Paper.RULE, b = i == now || i == at ? 2 : 1;
            ctx.fill(cx - b, cy - b, cx + CHIP + b, cy + CHIP + b, edge);
            ctx.fill(cx, cy, cx + CHIP, cy + CHIP, 0xFF000000 | Palette.rgb(i));
        }
        ctx.drawText(textRenderer, "Sneak + right-click a car to copy its colour", x + 10, y + h() - 13, Paper.FADED, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int at = chipAt(mouseX, mouseY);
        if (at < 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(hand == Hand.OFF_HAND);
        buf.writeVarInt(at);
        ClientPlayNetworking.send(Motorworks.SPRAY_PACKET, buf);
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.2f));
        close();
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
