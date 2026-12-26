package com.motorworks.client;

import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.Click;
import com.motorworks.mc.Net;
import com.motorworks.CarItem;
import com.motorworks.CarLibrary;
import com.motorworks.CarSpec;
import com.motorworks.CarType;
import com.motorworks.Dealer;
import com.motorworks.Palette;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/** The showroom catalogue: every car, by maker, decade and kind, on a turntable, ready to order. */
@Environment(EnvType.CLIENT)
public class CatalogueScreen extends Screen {
    private static final int LIST_W = 152, ROW = 11;
    /** What was open last time, so the catalogue falls open at the same page. */
    private static int brand, era, kind, color = -1;
    private static String search = "";
    private static Dealer.Version chosen;

    private final List<Dealer.Version> all = new ArrayList<>(), shown = new ArrayList<>();
    private final List<CarType.Brand> brands = new ArrayList<>();
    private final List<String> kinds = new ArrayList<>();
    private TextFieldWidget field;
    private int scroll;
    private boolean dragBar, dragCar;
    private float yaw = 35f, spin = 35f, lastYaw = 35f;
    private int rest;
    private int x, y, w, h;

    public CatalogueScreen() {
        super(Text.literal("Showroom Catalogue"));
        for (Dealer.Line line : Dealer.lines()) {
            all.addAll(line.versions());
        }
        brands.addAll(CarLibrary.brands());
        TreeSet<String> k = new TreeSet<>();
        for (Dealer.Version v : all) {
            k.add(kindOf(v.type()));
        }
        kinds.addAll(k);
        all.sort(java.util.Comparator.comparing((Dealer.Version v) -> v.type().brand.display).thenComparing(v -> v.type().design == null ? 1 : 0)
                .thenComparing(CatalogueScreen::plainName).thenComparing(v -> v.type().year(v.era())));
    }

    private static String plainName(Dealer.Version v) {
        return Text.translatable("item.motorworks." + v.type().id).getString();
    }

    private static String name(Dealer.Version v) {
        return v.type().year(v.era()) + " " + plainName(v);
    }

    private static String kindOf(CarType t) {
        if (t.design != null) {
            return t.design.segmentName();
        }
        return switch (t.id) {
            case "sedan" -> "Sedan";
            case "sports" -> "Sports car";
            case "pickup" -> "Pickup";
            case "hatchback" -> "Hatchback";
            case "suv" -> "SUV";
            case "taxi" -> "Taxi";
            case "wagon" -> "Wagon";
            case "van" -> "Van";
            case "offroader" -> "4x4";
            case "arc", "coupe" -> "Coupe";
            case "apex" -> "Supercar";
            case "minivan" -> "Minivan";
            default -> t.isBoat() ? "Boat" : t.isBike() ? "Motorcycle" : "Working vehicle";
        };
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 440);
        h = Math.min(height - 14, 252);
        x = (width - w) / 2;
        y = (height - h) / 2;
        field = new TextFieldWidget(textRenderer, x + 12, y + 12, LIST_W - 18, 10, Text.literal("Search"));
        field.setDrawsBackground(false);
        field.setEditableColor(0xFF2A2520);
        field.setMaxLength(40);
        field.setText(search);
        field.setChangedListener(s -> {
            search = s;
            filter(true);
        });
        addSelectableChild(field);
        filter(false);
        if (chosen == null || !shown.contains(chosen)) {
            choose(shown.isEmpty() ? null : shown.get(0));
        }
        int at = shown.indexOf(chosen);
        scroll = MathHelper.clamp(at - rows() / 2, 0, maxScroll());
    }

    private void filter(boolean top) {
        shown.clear();
        String[] words = search.trim().toLowerCase(Locale.ROOT).split("\\s+");
        for (Dealer.Version v : all) {
            if (brand > 0 && v.type().brand != brands.get(brand - 1) || era > 0 && v.era() != CarSpec.DECADES[era - 1]
                    || kind > 0 && !kindOf(v.type()).equals(kinds.get(kind - 1))) {
                continue;
            }
            String text = (name(v) + " " + kindOf(v.type()) + " " + v.type().brand.country).toLowerCase(Locale.ROOT);
            boolean ok = true;
            for (String word : words) {
                ok &= text.contains(word);
            }
            if (ok) {
                shown.add(v);
            }
        }
        if (top) {
            scroll = 0;
            if (!shown.isEmpty() && !shown.contains(chosen)) {
                choose(shown.get(0));
            }
        }
    }

    private void choose(Dealer.Version v) {
        if (v != null && (chosen == null || v.type() != chosen.type())) {
            color = v.type().defaultColor;
        }
        chosen = v;
        if (color < 0 && v != null) {
            color = v.type().defaultColor;
        }
    }

    // ---- where everything is
    private int listY() { return y + 70; }
    private int rows() { return (y + h - 8 - listY()) / ROW; }
    private int maxScroll() { return Math.max(0, shown.size() - rows()); }
    private int px() { return x + LIST_W + 8; }
    private int pw() { return w - LIST_W - 16; }
    private int ph() { return h - 112; }
    private int infoY() { return y + 10 + ph() + 5; }
    private int chip() { return Math.max(6, Math.min(11, (pw() + 1) / 20 - 1)); }
    private int chipsY() { return y + h - 24 - 2 * (chip() + 1); }

    private String filterText(int i) {
        return switch (i) {
            case 0 -> brand == 0 ? "All makers" : brands.get(brand - 1).display;
            case 1 -> era == 0 ? "All years" : eraName(CarSpec.DECADES[era - 1]);
            default -> kind == 0 ? "All kinds" : kinds.get(kind - 1);
        };
    }

    private static String eraName(int e) {
        return switch (e) {
            case CarSpec.MODERN -> "2020s";
            case CarSpec.CONCEPT -> "Concept cars";
            default -> CarSpec.ERA_NAMES[e].length() == 3 ? "19" + CarSpec.ERA_NAMES[e] : CarSpec.ERA_NAMES[e];
        };
    }

    private void stepFilter(int i, int d) {
        if (i == 0) brand = Math.floorMod(brand + d, brands.size() + 1);
        if (i == 1) era = Math.floorMod(era + d, CarSpec.DECADES.length + 1);
        if (i == 2) kind = Math.floorMod(kind + d, kinds.size() + 1);
        filter(true);
        click();
    }

    private void click() {
        client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.2f));
    }

    private int spec() {
        return CarSpec.withEra(CarSpec.DEFAULT, chosen.era());
    }

    private boolean free() {
        return client.player.getAbilities().creativeMode;
    }

    private boolean canOrder() {
        return chosen != null && (free() || Showroom.emeralds() >= Dealer.price(chosen.type(), chosen.era()));
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void tick() {
        lastYaw = yaw;
        if (dragCar) {
            rest = 30;
        } else if (rest > 0) {
            rest--;
        } else {
            spin += 1.1f;
        }
        yaw = spin;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Paper.sheet(ctx, x, y, w, h);

        // search line
        ctx.fill(x + 8, y + 22, x + LIST_W, y + 23, Paper.INK);
        if (field.getText().isEmpty() && !field.isFocused()) {
            ctx.drawText(textRenderer, "Search...", x + 12, y + 12, Paper.FADED, false);
        }
        if (!field.getText().isEmpty() || field.isFocused()) {               // (drawn here: the vanilla field adds a shadow)
            boolean blink = field.isFocused() && System.currentTimeMillis() / 500 % 2 == 0;
            String t = field.getText();
            while (textRenderer.getWidth(t) > LIST_W - 20) {
                t = t.substring(1);
            }
            ctx.drawText(textRenderer, t + (blink ? "_" : ""), x + 12, y + 12, Paper.INK, false);
        }

        // maker / years / kind
        for (int i = 0; i < 3; i++) {
            int fy = y + 27 + i * 13;
            boolean over = Paper.in(mouseX, mouseY, x + 8, fy, LIST_W - 8, 12);
            if (over) {
                ctx.fill(x + 8, fy, x + LIST_W, fy + 12, Paper.HOVER);
            }
            ctx.drawText(textRenderer, "<", x + 11, fy + 2, Paper.SPOT, false);
            ctx.drawText(textRenderer, ">", x + LIST_W - 8, fy + 2, Paper.SPOT, false);
            String t = filterText(i);
            ctx.drawText(textRenderer, t, x + 8 + (LIST_W - 8 - textRenderer.getWidth(t)) / 2, fy + 2, Paper.INK, false);
        }
        ctx.fill(x + 8, y + 67, x + LIST_W, y + 68, Paper.RULE);

        // the list
        int ly = listY(), n = rows();
        for (int i = 0; i < n && scroll + i < shown.size(); i++) {
            Dealer.Version v = shown.get(scroll + i);
            int ry = ly + i * ROW;
            boolean sel = v.equals(chosen), over = Paper.in(mouseX, mouseY, x + 8, ry, LIST_W - 14, ROW);
            if (sel || over) {
                ctx.fill(x + 8, ry, x + LIST_W - 6, ry + ROW, sel ? Paper.SPOT : Paper.HOVER);
            }
            String year = String.valueOf(v.type().year(v.era()));
            ctx.drawText(textRenderer, year, x + 11, ry + 2, sel ? 0xFFF3C9B8 : Paper.FADED, false);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(plainName(v), LIST_W - 48), x + 38, ry + 2, sel ? 0xFFFFFFFF : Paper.INK, false);
        }
        if (shown.isEmpty()) {
            ctx.drawText(textRenderer, "Nothing like that here", x + 11, ly + 4, Paper.FADED, false);
        }
        if (maxScroll() > 0) {
            int track = n * ROW, bar = Math.max(10, track * n / shown.size()), by = ly + (track - bar) * scroll / maxScroll();
            ctx.fill(x + LIST_W - 4, ly, x + LIST_W - 1, ly + track, Paper.HOVER);
            ctx.fill(x + LIST_W - 4, by, x + LIST_W - 1, by + bar, Paper.FADED);
        }

        if (chosen == null) {
            return;
        }
        CarType t = chosen.type();

        // the picture
        int px = px(), pw = pw(), py = y + 10, ph = ph();
        Paper.plate(ctx, px, py, pw, ph);
        ctx.fill(px + 1, py + ph * 7 / 10, px + pw - 1, py + ph - 1, 0xFFE3DAC2);
        ctx.enableScissor(px + 1, py + 1, px + pw - 1, py + ph - 1);
        if (CarPreview.supports(t)) {
            float[] ext = t.extent();
            float len = ext[2] - ext[1], scale = Math.min((pw - 14) / (len * 0.98f), (ph - 8) / (ext[3] * 0.95f + len * 0.30f));
            CarPreview.draw(ctx, t, color, spec(), px + pw / 2f, py + ph / 2f + 1, scale, MathHelper.lerp(delta, lastYaw, yaw), 14f);
        } else {
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(px + pw / 2f - 32, py + ph / 2f - 34);
            ctx.getMatrices().scale(4f, 4f);
            ctx.drawItem(CarItem.create(t, color, spec()), 0, 0);
            ctx.getMatrices().popMatrix();
        }
        ctx.disableScissor();

        // the words
        int iy = infoY();
        ctx.drawText(textRenderer, textRenderer.trimToWidth(name(chosen), pw), px, iy, Paper.INK, false);
        String kindLine = kindOf(t) + (t.brand.country.isEmpty() ? "" : ", " + t.brand.country) + (t.electric ? ", electric" : "") + ", " + t.seats.length + (t.seats.length == 1 ? " seat" : " seats");
        ctx.drawText(textRenderer, textRenderer.trimToWidth(kindLine, pw), px, iy + 10, Paper.FADED, false);
        int half = (pw - 8) / 2;
        int spec = spec();
        bar(ctx, px, iy + 22, half, "Speed", t.maxSpeed * CarSpec.speedMul(spec) / 2.1, ClientPrefs.speed(t.maxSpeed * CarSpec.speedMul(spec)) + " " + ClientPrefs.unit());
        bar(ctx, px + half + 8, iy + 22, half, "Pull", t.accel * CarSpec.accelMul(spec) / 0.095, "");

        // paint chips
        int c = chip(), cy = chipsY();
        for (int i = 0; i < Palette.NAMES.length; i++) {
            int cx = px + i % 20 * (c + 1), yy = cy + i / 20 * (c + 1);
            if (i == color) {
                ctx.fill(cx - 1, yy - 1, cx + c + 1, yy + c + 1, Paper.INK);
            }
            ctx.fill(cx, yy, cx + c, yy + c, 0xFF000000 | Palette.rgb(i));
        }

        // price and order
        int oy = y + h - 21, bw = 74;
        String price = free() ? "Free in creative" : Dealer.price(t, chosen.era()) + " emeralds";
        int over = chipAt(mouseX, mouseY);
        ctx.drawText(textRenderer, over >= 0 ? Palette.NAMES[over] : price, px, oy + 4, over >= 0 ? Paper.FADED : canOrder() ? Paper.INK : Paper.SPOT, false);
        if (!free() && over < 0) {
            String have = "you have " + Showroom.emeralds();
            int wx = px + textRenderer.getWidth(price) + 6;
            if (wx + textRenderer.getWidth(have) < px + pw - bw - 4) {
                ctx.drawText(textRenderer, have, wx, oy + 4, Paper.FADED, false);
            }
        }
        boolean can = canOrder(), hov = Paper.in(mouseX, mouseY, px + pw - bw, oy, bw, 15);
        ctx.fill(px + pw - bw, oy, px + pw, oy + 15, !can ? Paper.RULE : hov ? 0xFFCB3A2D : Paper.SPOT);
        ctx.drawText(textRenderer, "Order", px + pw - bw / 2 - textRenderer.getWidth("Order") / 2, oy + 4, can ? 0xFFFFFFFF : Paper.SHEET, false);
    }

    private void bar(DrawContext ctx, int bx, int by, int bw, String label, double part, String value) {
        ctx.drawText(textRenderer, label, bx, by, Paper.FADED, false);
        if (!value.isEmpty()) {
            ctx.drawText(textRenderer, value, bx + bw - textRenderer.getWidth(value), by, Paper.INK, false);
        }
        ctx.fill(bx, by + 10, bx + bw, by + 13, Paper.HOVER);
        ctx.fill(bx, by + 10, bx + (int) (bw * MathHelper.clamp(part, 0.04, 1)), by + 13, Paper.INK);
    }

    private int chipAt(double mx, double my) {
        int c = chip();
        int cx = (int) Math.floor((mx - px()) / (c + 1)), cy = (int) Math.floor((my - chipsY()) / (c + 1));
        int i = cy * 20 + cx;
        return cx >= 0 && cx < 20 && cy >= 0 && i < Palette.NAMES.length ? i : -1;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(Click click, boolean twice) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        boolean onField = Paper.in(mx, my, x + 8, y + 6, LIST_W - 8, 17);
        field.setFocused(onField);
        setFocused(onField ? field : null);
        if (onField) {
            field.mouseClicked(click, twice);
            return true;
        }
        for (int i = 0; i < 3; i++) {
            if (Paper.in(mx, my, x + 8, y + 27 + i * 13, LIST_W - 8, 12)) {
                stepFilter(i, button == 1 || mx < x + 8 + (LIST_W - 8) / 3.0 ? -1 : 1);
                return true;
            }
        }
        if (maxScroll() > 0 && Paper.in(mx, my, x + LIST_W - 6, listY(), 8, rows() * ROW)) {
            dragBar = true;
            dragTo(my);
            return true;
        }
        if (Paper.in(mx, my, x + 8, listY(), LIST_W - 14, rows() * ROW)) {
            int i = scroll + (int) (my - listY()) / ROW;
            if (i < shown.size()) {
                choose(shown.get(i));
                click();
            }
            return true;
        }
        if (chosen == null) {
            return false;
        }
        int c = chipAt(mx, my);
        if (c >= 0) {
            color = c;
            client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1.3f));
            return true;
        }
        if (Paper.in(mx, my, px(), y + 10, pw(), ph())) {
            dragCar = true;
            return true;
        }
        if (Paper.in(mx, my, px() + pw() - 74, y + h - 21, 74, 15) && canOrder()) {
            PacketByteBuf buf = Net.buf();
            buf.writeString(chosen.type().id);
            buf.writeVarInt(chosen.era());
            buf.writeVarInt(color);
            NetClient.toServer(Dealer.ORDER_PACKET, buf);
            client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1f));
            close();
            return true;
        }
        return false;
    }

    private void dragTo(double my) {
        int track = rows() * ROW, bar = Math.max(10, track * rows() / Math.max(1, shown.size()));
        scroll = MathHelper.clamp((int) Math.round((my - listY() - bar / 2.0) / Math.max(1, track - bar) * maxScroll()), 0, maxScroll());
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        if (dragBar) {
            dragTo(my);
            return true;
        }
        if (dragCar) {
            spin += (float) dx * 1.4f;
            yaw = lastYaw = spin;
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        dragBar = dragCar = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sideways, double amount) {
        scroll = MathHelper.clamp(scroll - (int) Math.signum(amount) * 3, 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput press) {
        int key = press.key();
        if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP) {
            int i = MathHelper.clamp(shown.indexOf(chosen) + (key == GLFW.GLFW_KEY_DOWN ? 1 : -1), 0, shown.size() - 1);
            if (!shown.isEmpty()) {
                choose(shown.get(i));
                scroll = MathHelper.clamp(scroll, Math.max(0, i - rows() + 1), Math.max(0, Math.min(i, maxScroll())));
            }
            return true;
        }
        return super.keyPressed(press);
    }

    /** Just start typing to search. */
    @Override
    public boolean charTyped(CharInput typed) {
        if (!field.isFocused()) {
            field.setFocused(true);
            setFocused(field);
        }
        return field.charTyped(typed);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
