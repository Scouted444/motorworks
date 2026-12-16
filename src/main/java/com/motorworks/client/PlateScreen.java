package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.LicensePlateItem;
import com.motorworks.Motorworks;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

/** Stamping a pair of License Plates: type the registration, pick a style, see a preview. */
public class PlateScreen extends Screen {
    /** Plate background, band and lettering colours per style (matches the car atlas tiles). */
    static final int[][] STYLE_COLORS = {
            {0xFFECECE6, 0xFF283E84, 0xFF1C2238},   // classic
            {0xFFF2C81E, 0xFFF2C81E, 0xFF141414},   // yellow
            {0xFF1A1A1C, 0xFF1A1A1C, 0xFFD8D8DC},   // black
            {0xFF2048A8, 0xFF183888, 0xFFF4F4F4},   // blue
            {0xFFECECE6, 0xFF2E8A3A, 0xFF1E6A2A}};  // green

    private final Hand hand;
    private TextFieldWidget field;
    private int style;

    public PlateScreen(Hand hand) {
        super(Text.literal("Stamp plates"));
        this.hand = hand;
    }

    @Override
    protected void init() {
        ItemStack s = client.player.getStackInHand(hand);
        String start = LicensePlateItem.text(s);
        if (field == null) {
            style = LicensePlateItem.style(s);
        } else {
            start = field.getText();
        }
        int cx = width / 2, cy = height / 2;
        field = new TextFieldWidget(textRenderer, cx - 70, cy - 10, 140, 20, Text.literal("Plate"));
        field.setMaxLength(CarEntity.PLATE_MAX);
        field.setText(start);
        field.setPlaceholder(Text.literal("blank = keep the car's"));
        addDrawableChild(field);
        setInitialFocus(field);
        int n = CarEntity.PLATE_STYLES.length, bw = 52;
        for (int i = 0; i < n; i++) {
            int st = i;
            ButtonWidget b = ButtonWidget.builder(Text.literal(CarEntity.PLATE_STYLES[i]), btn -> {
                style = st;
                clearAndInit();
            }).dimensions(cx - n * (bw + 4) / 2 + i * (bw + 4), cy + 18, bw, 20).build();
            b.active = i != style;
            addDrawableChild(b);
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Stamp"), b -> {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeBoolean(hand == Hand.OFF_HAND);
            buf.writeString(CarEntity.cleanPlate(field.getText()));
            buf.writeVarInt(style);
            ClientPlayNetworking.send(Motorworks.PLATE_ITEM_PACKET, buf);
            close();
        }).dimensions(cx - 50, cy + 46, 100, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        super.render(ctx, mouseX, mouseY, delta);
        int cx = width / 2, top = height / 2 - 70;
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Stamp your plates, then right-click a car to fit them"), cx, top - 14, 0xFFFFFF);
        // preview
        int[] c = STYLE_COLORS[style];
        int w = 120, h = 32, x = cx - w / 2;
        ctx.fill(x - 2, top - 2, x + w + 2, top + h + 2, 0xFF505055);
        ctx.fill(x, top, x + w, top + h, c[0]);
        ctx.fill(x, top, x + w, top + 4, c[1]);
        String t = CarEntity.cleanPlate(field.getText());
        if (t.isEmpty()) {
            t = "ABC-123";
        }
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, top + 10, 0);
        ctx.getMatrices().scale(2f, 2f, 1f);
        ctx.drawText(textRenderer, t, -textRenderer.getWidth(t) / 2, 0, c[2], false);
        ctx.getMatrices().pop();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
