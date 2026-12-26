package com.motorworks.client;

import com.motorworks.mc.Net;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import com.motorworks.CarEntity;
import com.motorworks.LicensePlateItem;
import com.motorworks.Motorworks;

/** Stamping a pair of License Plates: type the registration, pick a style, see a preview. */
public class PlateScreen extends Screen {
    /** Plate background, band and lettering colours per style (matches the car atlas tiles). */
    static final int[][] STYLE_COLORS = {
            {0xFFECECE6, 0xFF283E84, 0xFF1C2238},   // classic
            {0xFFF2C81E, 0xFFF2C81E, 0xFF141414},   // yellow
            {0xFF1A1A1C, 0xFF1A1A1C, 0xFFD8D8DC},   // black
            {0xFF2048A8, 0xFF183888, 0xFFF4F4F4},   // blue
            {0xFFECECE6, 0xFF2E8A3A, 0xFF1E6A2A}};  // green

    private final InteractionHand hand;
    private EditBox field;
    private int style;

    public PlateScreen(InteractionHand hand) {
        super(Component.literal("Stamp plates"));
        this.hand = hand;
    }

    @Override
    protected void init() {
        ItemStack s = minecraft.player.getItemInHand(hand);
        String start = LicensePlateItem.text(s);
        if (field == null) {
            style = LicensePlateItem.style(s);
        } else {
            start = field.getValue();
        }
        int cx = width / 2, cy = height / 2;
        field = new EditBox(font, cx - 70, cy - 10, 140, 20, Component.literal("Plate"));
        field.setMaxLength(CarEntity.PLATE_MAX);
        field.setValue(start);
        field.setHint(Component.literal("blank = keep the car's"));
        addRenderableWidget(field);
        setInitialFocus(field);
        int n = CarEntity.PLATE_STYLES.length, bw = 52;
        for (int i = 0; i < n; i++) {
            int st = i;
            Button b = Button.builder(Component.literal(CarEntity.PLATE_STYLES[i]), btn -> {
                style = st;
                rebuildWidgets();
            }).bounds(cx - n * (bw + 4) / 2 + i * (bw + 4), cy + 18, bw, 20).build();
            b.active = i != style;
            addRenderableWidget(b);
        }
        addRenderableWidget(Button.builder(Component.literal("Stamp"), b -> {
            FriendlyByteBuf buf = Net.buf();
            buf.writeBoolean(hand == InteractionHand.OFF_HAND);
            buf.writeUtf(CarEntity.cleanPlate(field.getValue()));
            buf.writeVarInt(style);
            NetClient.toServer(Motorworks.PLATE_ITEM_PACKET, buf);
            onClose();
        }).bounds(cx - 50, cy + 46, 100, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        int mouseX = ctx.mouseX(), mouseY = ctx.mouseY();
        super.extractRenderState(ctx);
        int cx = width / 2, top = height / 2 - 70;
        ctx.centeredText(font, Component.literal("Stamp your plates, then right-click a car to fit them"), cx, top - 14, 0xFFFFFFFF);
        // preview
        int[] c = STYLE_COLORS[style];
        int w = 120, h = 32, x = cx - w / 2;
        ctx.fill(x - 2, top - 2, x + w + 2, top + h + 2, 0xFF505055);
        ctx.fill(x, top, x + w, top + h, c[0]);
        ctx.fill(x, top, x + w, top + 4, c[1]);
        String t = CarEntity.cleanPlate(field.getValue());
        if (t.isEmpty()) {
            t = "ABC-123";
        }
        ctx.pose().pushMatrix();
        ctx.pose().translate(cx, top + 10);
        ctx.pose().scale(2f, 2f);
        ctx.text(font, t, -font.width(t) / 2, 0, c[2], false);
        ctx.pose().popMatrix();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
