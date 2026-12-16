package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.CarSpec;
import com.motorworks.Motorworks;
import com.motorworks.Palette;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Map;

/**
 * The touchscreen in modern cars (open with N while seated). Four tabs:
 * Map - the mapped roads around you, your route and destination; click anywhere on the map to drive there.
 * Navigate - type coordinates, save and return home, or clear the route.
 * Radio - music-disc stations.
 * Car - speed, gear, model year and upgrades; switch the neon on or off.
 */
@Environment(EnvType.CLIENT)
public class CarScreen extends Screen {
    private static final int W = 340, H = 210;
    private static int tab = 0;
    private static int zoom = 2;
    private static boolean satellite = true;                 // pixels per 8 blocks... see scale()
    private int left, top;
    private TextFieldWidget xField, zField, radioField, plateField;

    public CarScreen() {
        super(Text.literal("Car screen"));
    }

    private static float scale() {
        return new float[]{0.25f, 0.5f, 1f, 2f}[zoom];   // screen pixels per block
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        String[] tabs = {"Map", "Navigate", "Radio", "Car", "Police"};
        boolean modern = modern(), police = police();
        if (!modern && tab < 2) {
            tab = 2;
        }
        if (!police && tab == 4) {
            tab = 3;
        }
        int count = tabs.length - (modern ? 0 : 2) - (police ? 0 : 1);
        int tabW = (W - 16) / count;
        int slot = 0;
        for (int i = modern ? 0 : 2; i < tabs.length; i++) {
            if (i == 4 && !police) {
                continue;
            }
            int t = i;
            ButtonWidget b = ButtonWidget.builder(Text.literal(tabs[i]), btn -> {
                tab = t;
                clearAndInit();
            }).dimensions(left + 8 + slot * tabW, top + 8, tabW - 4, 18).build();
            b.active = tab != i;
            addDrawableChild(b);
            slot++;
        }
        int cx = left + 12, cy = top + 36;
        if (tab == 0) {
            addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> zoom = Math.min(3, zoom + 1)).dimensions(left + W - 30, cy + 4, 20, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> zoom = Math.max(0, zoom - 1)).dimensions(left + W - 30, cy + 28, 20, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal(satellite ? "Sat" : "Plain"), b -> {
                satellite = !satellite;
                b.setMessage(Text.literal(satellite ? "Sat" : "Plain"));
            }).dimensions(left + W - 32, cy + 56, 28, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Clear"), b -> Navigator.clear()).dimensions(left + W - 54, top + H - 28, 44, 20).build());
        } else if (tab == 1) {
            xField = new TextFieldWidget(textRenderer, cx + 20, cy + 16, 90, 18, Text.literal("X"));
            zField = new TextFieldWidget(textRenderer, cx + 140, cy + 16, 90, 18, Text.literal("Z"));
            Vec3d d = Navigator.destination();
            ClientPlayerEntity p = MinecraftClient.getInstance().player;
            xField.setText(String.valueOf((int) (d != null ? d.x : p != null ? p.getX() : 0)));
            zField.setText(String.valueOf((int) (d != null ? d.z : p != null ? p.getZ() : 0)));
            addDrawableChild(xField);
            addDrawableChild(zField);
            addDrawableChild(ButtonWidget.builder(Text.literal("Go"), b -> {
                try {
                    Navigator.navigateTo(Double.parseDouble(xField.getText().trim()) + 0.5, Double.parseDouble(zField.getText().trim()) + 0.5);
                    tab = 0;
                    clearAndInit();
                } catch (NumberFormatException ignored) {
                }
            }).dimensions(cx + 240, cy + 15, 60, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Set home here"), b -> {
                if (p != null) {
                    Navigator.setHome(p.getPos());
                }
            }).dimensions(cx, cy + 56, 120, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Drive home"), b -> {
                if (Navigator.home() != null) {
                    Navigator.navigateTo(Navigator.home().x, Navigator.home().z);
                    tab = 0;
                    clearAndInit();
                }
            }).dimensions(cx + 126, cy + 56, 100, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Clear route"), b -> Navigator.clear()).dimensions(cx, cy + 82, 120, 20).build());
        } else if (tab == 2) {
            CarEntity car = car();
            for (int i = 0; i < CarAudio.STATIONS.length; i++) {
                int st = i;
                ButtonWidget b = ButtonWidget.builder(Text.literal(CarAudio.STATIONS[i]), btn -> setting(1, st))
                        .dimensions(cx + (i % 4) * 80, cy + (i / 4) * 22, 76, 20).build();
                b.active = car == null || car.getRadio() != i;
                addDrawableChild(b);
            }
            addDrawableChild(ButtonWidget.builder(Text.literal("Radio off"), b -> setting(1, -1)).dimensions(cx + 160, cy + 66, 76, 20).build());
            if (car != null && !car.getCd().isEmpty()) {
                addDrawableChild(ButtonWidget.builder(Text.literal("Play CD"), b -> setting(1, CarEntity.RADIO_CD)).dimensions(cx, top + H - 30, 76, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("Eject CD"), b -> {
                    setting(2, 0);
                    clearAndInit();
                }).dimensions(cx + 80, top + H - 30, 76, 20).build());
            }
        } else if (tab == 4) {
            CarEntity car = car();
            if (car != null) {
                String[] modes = {"Lights: OFF", "Lights: ON", "Lights + SIREN"};
                addDrawableChild(ButtonWidget.builder(Text.literal(modes[car.getPoliceMode()]), b -> {
                    setting(4, car.getPoliceMode() + 1);
                }).dimensions(cx, cy, 104, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> setting(5, car.getRadioChannel() - 1)).dimensions(cx + 112, cy, 20, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> setting(5, car.getRadioChannel() + 1)).dimensions(cx + 190, cy, 20, 20).build());
                radioField = new TextFieldWidget(textRenderer, cx, cy + 26, 250, 18, Text.literal("Message"));
                radioField.setMaxLength(com.motorworks.PoliceRadio.MAX_LENGTH);
                radioField.setPlaceholder(Text.literal("Type a radio call...").formatted(net.minecraft.util.Formatting.DARK_GRAY));
                addDrawableChild(radioField);
                addDrawableChild(ButtonWidget.builder(Text.literal("Send"), b -> sendRadio()).dimensions(cx + 256, cy + 25, 60, 20).build());
                for (int i = 0; i < PoliceRadioClient.CODES.length; i++) {
                    String code = PoliceRadioClient.CODES[i];
                    addDrawableChild(ButtonWidget.builder(Text.literal(code), b -> PoliceRadioClient.send(code))
                            .dimensions(cx + (i % 3) * 82, cy + 50 + (i / 3) * 22, 78, 20).build());
                }
                addDrawableChild(ButtonWidget.builder(Text.literal("Share location"), b -> PoliceRadioClient.shareLocation())
                        .dimensions(cx + 246, cy + 50, 70, 20).build());
                if (PoliceRadioClient.lastLocation() != null) {
                    addDrawableChild(ButtonWidget.builder(Text.literal("Go there"), b -> {
                        BlockPos p = PoliceRadioClient.lastLocation();
                        Navigator.navigateTo(p.getX() + 0.5, p.getZ() + 0.5);
                    }).dimensions(cx + 246, cy + 72, 70, 20).build());
                }
                if (!car.getLaptop().isEmpty()) {
                    addDrawableChild(ButtonWidget.builder(Text.literal("Open laptop"), b -> client.setScreen(new MdtScreen()))
                            .dimensions(cx, top + H - 28, 100, 20).build());
                    addDrawableChild(ButtonWidget.builder(Text.literal("Take laptop"), b -> {
                        setting(6, 0);
                        close();
                    }).dimensions(cx + 106, top + H - 28, 90, 20).build());
                }
            }
        } else if (tab == 3) {
            CarEntity plateCar = car();
            if (plateCar != null) {
                plateField = new TextFieldWidget(textRenderer, left + W - 206, top + H - 56, 120, 18, Text.literal("Plate"));
                plateField.setMaxLength(CarEntity.PLATE_MAX);
                plateField.setText(plateCar.getPlate());
                addDrawableChild(plateField);
                addDrawableChild(ButtonWidget.builder(Text.literal("Set plate"), b -> {
                    net.minecraft.network.PacketByteBuf buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
                    buf.writeVarInt(plateCar.getId());
                    buf.writeString(CarEntity.cleanPlate(plateField.getText()));
                    buf.writeVarInt(plateCar.getPlateStyle());
                    ClientPlayNetworking.send(Motorworks.PLATE_PACKET, buf);
                }).dimensions(left + W - 82, top + H - 56, 70, 18).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("Style: " + CarEntity.PLATE_STYLES[plateCar.getPlateStyle()]), b -> {
                    int next = (plateCar.getPlateStyle() + 1) % CarEntity.PLATE_STYLES.length;
                    net.minecraft.network.PacketByteBuf buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
                    buf.writeVarInt(plateCar.getId());
                    buf.writeString(plateCar.getPlate());
                    buf.writeVarInt(next);
                    ClientPlayNetworking.send(Motorworks.PLATE_PACKET, buf);
                    b.setMessage(Text.literal("Style: " + CarEntity.PLATE_STYLES[next]));
                }).dimensions(left + W - 206, top + H - 80, 120, 18).build());
            }
            addDrawableChild(ButtonWidget.builder(Text.literal("Units: " + ClientPrefs.unit()), b -> {
                ClientPrefs.toggleMph();
                b.setMessage(Text.literal("Units: " + ClientPrefs.unit()));
            }).dimensions(left + W - 112, top + H - 30, 100, 20).build());
            CarEntity car = car();
            if (car != null && CarSpec.neon(car.getSpec()) >= 0) {
                boolean off = CarSpec.neonOff(car.getSpec());
                addDrawableChild(ButtonWidget.builder(Text.literal(off ? "Neon: OFF" : "Neon: ON"), b -> {
                    setting(0, off ? 1 : 0);
                    b.setMessage(Text.literal(off ? "Neon: ON" : "Neon: OFF"));
                }).dimensions(cx, top + H - 30, 100, 20).build());
            }
        }
    }

    /** Sends a car setting to the server: 0 neon, 1 radio (-1 off / station / RADIO_CD), 2 eject CD. */
    private static void setting(int id, int value) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(id);
        buf.writeVarInt(value);
        ClientPlayNetworking.send(Motorworks.CAR_SETTING_PACKET, buf);
    }

    private void sendRadio() {
        if (radioField != null && !radioField.getText().isBlank()) {
            PoliceRadioClient.send(radioField.getText());
            radioField.setText("");
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (tab == 4 && radioField != null && radioField.isFocused() && (keyCode == 257 || keyCode == 335)) {   // Enter sends
            sendRadio();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static boolean police() {
        CarEntity c = car();
        return c != null && c.getCarType() == com.motorworks.CarType.POLICE;
    }

    /** Opens the touchscreen straight on the Police tab (the police radio key). */
    public static CarScreen openPolice() {
        tab = 4;
        return new CarScreen();
    }

    private int shownMode = -1, shownChannel = -1, shownLog = -1;
    private boolean shownLaptop;

    @Override
    public void tick() {
        super.tick();
        CarEntity car = car();
        if (car == null) {
            close();
            return;
        }
        if (tab == 4) {             // refresh the buttons when the lights, channel, laptop or last location change
            boolean lap = !car.getLaptop().isEmpty();
            int logSize = PoliceRadioClient.LOG.size() + (PoliceRadioClient.lastLocation() != null ? 1000 : 0);
            if (shownMode >= 0 && (car.getPoliceMode() != shownMode || car.getRadioChannel() != shownChannel
                    || lap != shownLaptop || logSize != shownLog)) {
                String typed = radioField != null ? radioField.getText() : "";
                clearAndInit();
                if (radioField != null) {
                    radioField.setText(typed);
                }
            }
            shownMode = car.getPoliceMode();
            shownChannel = car.getRadioChannel();
            shownLaptop = lap;
            shownLog = logSize;
        }
    }

    private static boolean modern() {
        CarEntity c = car();
        return c != null && CarSpec.era(c.getSpec()) == CarSpec.MODERN;
    }

    private static CarEntity car() {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        return p != null && p.getVehicle() instanceof CarEntity c ? c : null;
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        // the tablet: bezel, glass, status bar
        ctx.fill(left - 4, top - 4, left + W + 4, top + H + 4, 0xFF0A0A0C);
        ctx.fill(left, top, left + W, top + H, 0xFF141A24);
        ctx.fill(left, top + 30, left + W, top + 31, 0xFF2A3446);
        if (tab == 0) {
            drawMap(ctx);
        } else if (tab == 1) {
            ctx.drawText(textRenderer, "X", left + 22, top + 57, 0xFFB0C4E0, false);
            ctx.drawText(textRenderer, "Z", left + 142, top + 57, 0xFFB0C4E0, false);
            ctx.drawText(textRenderer, "Destination", left + 12, top + 40, 0xFFFFFFFF, false);
            Vec3d home = Navigator.home();
            ctx.drawText(textRenderer, home == null ? "No home saved" : "Home: " + (int) home.x + ", " + (int) home.z,
                    left + 12, top + 145, 0xFF8090A8, false);
            ctx.drawText(textRenderer, ClientRoads.NODES.isEmpty() ? "No roads mapped here yet - use a Road Surveyor"
                    : ClientRoads.NODES.size() + " road points mapped in this dimension", left + 12, top + 160, 0xFF8090A8, false);
        } else if (tab == 2) {
            CarEntity car = car();
            if (car != null) {
                ctx.drawText(textRenderer, "Now: " + CarAudio.label(car), left + 12, top + 130, 0xFFFFD27F, false);
                String cd = car.getCd();
                if (cd.isEmpty()) {
                    ctx.drawText(textRenderer, "CD slot empty - right-click the car with a CD or music disc", left + 12, top + 146, 0xFF8090A8, false);
                } else {
                    ctx.drawText(textRenderer, "CD: " + com.motorworks.CdItem.slotTitle(cd), left + 12, top + 146, 0xFFFFFFFF, false);
                    if (Boolean.FALSE.equals(CarAudio.fileAvailable(cd))) {
                        ctx.drawText(textRenderer, "(that song isn't in your motorworks_music folder)", left + 12, top + 158, 0xFFFF8080, false);
                    }
                }
            }
        } else if (tab == 4) {
            drawPolice(ctx);
        } else {
            drawCarInfo(ctx);
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawPolice(DrawContext ctx) {
        CarEntity car = car();
        if (car == null) {
            return;
        }
        ctx.drawCenteredTextWithShadow(textRenderer, "Ch " + car.getRadioChannel(), left + 12 + 161, top + 42, 0xFF7FD0FF);
        int y = top + 36 + 98;
        ctx.drawText(textRenderer, "Radio (everyone in a police car on channel " + car.getRadioChannel() + "):", left + 12, y - 12, 0xFF8090A8, false);
        List<String> log = PoliceRadioClient.LOG;
        int shown = Math.min(log.size(), 3);
        for (int i = 0; i < shown; i++) {
            String line = log.get(log.size() - shown + i);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(line, W - 24), left + 12, y + i * 10, 0xFFFFFFFF, false);
        }
        if (log.isEmpty()) {
            ctx.drawText(textRenderer, "No calls yet", left + 12, y, 0xFF606A7A, false);
        }
        if (car.getLaptop().isEmpty()) {
            ctx.drawText(textRenderer, "Laptop stand: right-click the car holding a Police Laptop", left + 12, top + H - 22, 0xFF606A7A, false);
        }
    }

    private void drawCarInfo(DrawContext ctx) {
        CarEntity car = car();
        if (car == null) {
            return;
        }
        int spec = car.getSpec();
        int y = top + 40;
        String name = car.getCarType().year(CarSpec.era(spec)) + " " + car.getCarType().brand.display + " "
                + Text.translatable("item.motorworks." + car.getCarType().id).getString().replaceFirst("^" + car.getCarType().brand.display + " ", "");
        ctx.drawText(textRenderer, name, left + 12, y, 0xFFFFFFFF, false);
        ctx.drawText(textRenderer, ClientPrefs.speed(car.getMeasuredSpeed()) + " " + ClientPrefs.unit() + "   gear " + (car.getGear() < 0 ? "R" : car.getGear() == 0 ? "N" : String.valueOf(car.getGear())),
                left + 12, y + 14, 0xFF7FD0FF, false);
        ctx.drawText(textRenderer, "Paint: " + Palette.NAMES[car.getColor()], left + 12, y + 30, 0xFFB0C4E0, false);
        List<Text> lines = CarSpec.describe(spec);
        for (int i = 0; i < lines.size(); i++) {
            ctx.drawText(textRenderer, lines.get(i), left + 12, y + 44 + i * 11, 0xFFFFFFFF, false);
        }
        if (lines.isEmpty()) {
            ctx.drawText(textRenderer, "No upgrades fitted", left + 12, y + 44, 0xFF8090A8, false);
        }
    }

    private int mapX0() { return left + 8; }
    private int mapY0() { return top + 36; }
    private int mapX1() { return left + W - 36; }
    private int mapY1() { return top + H - 8; }

    private void drawMap(DrawContext ctx) {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) {
            return;
        }
        int x0 = mapX0(), y0 = mapY0(), x1 = mapX1(), y1 = mapY1();
        ctx.fill(x0, y0, x1, y1, 0xFF1C2A22);
        ctx.enableScissor(x0, y0, x1, y1);
        float s = scale();
        double cxw = p.getX(), czw = p.getZ();
        int mx = (x0 + x1) / 2, my = (y0 + y1) / 2;
        SatMap.want();
        if (satellite && SatMap.ready()) {          // the satellite picture under everything
            int tx = (int) Math.round(mx + (SatMap.originX() - cxw) * s), ty = (int) Math.round(my + (SatMap.originZ() - czw) * s);
            int ts = Math.round(SatMap.SIZE * s);
            ctx.drawTexture(SatMap.TEXTURE, tx, ty, ts, ts, 0f, 0f, SatMap.SIZE, SatMap.SIZE, SatMap.SIZE, SatMap.SIZE);
        }
        // roads
        for (long[] e : ClientRoads.EDGES) {
            BlockPos a = ClientRoads.NODES.get((int) e[0]), b = ClientRoads.NODES.get((int) e[1]);
            if (a != null && b != null) {
                double ax = mx + (a.getX() - cxw) * s, ay = my + (a.getZ() - czw) * s, bx = mx + (b.getX() - cxw) * s, by = my + (b.getZ() - czw) * s;
                line(ctx, ax, ay, bx, by, 0xFF2A2E36, 4);          // dark edge so roads read over the picture
                line(ctx, ax, ay, bx, by, 0xFFE8ECF2, 2);
            }
        }
        // route
        List<Integer> route = Navigator.route();
        double px = mx, py = my;
        for (int id : route) {
            BlockPos n = ClientRoads.NODES.get(id);
            if (n == null) continue;
            double nx = mx + (n.getX() - cxw) * s, ny = my + (n.getZ() - czw) * s;
            line(ctx, px, py, nx, ny, 0xFF3C96FF, 3);
            px = nx;
            py = ny;
        }
        Vec3d dest = Navigator.destination();
        if (dest != null) {
            double dx = mx + (dest.x - cxw) * s, dy = my + (dest.z - czw) * s;
            line(ctx, px, py, dx, dy, 0xFF3C96FF, 1);
            ctx.fill((int) dx - 3, (int) dy - 3, (int) dx + 3, (int) dy + 3, 0xFFFF4040);
        }
        // you: a white marker with a nose pointing the way the car faces (north is up)
        double yaw = Math.toRadians(p.getVehicle() != null ? p.getVehicle().getYaw() : p.getYaw());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        ctx.fill(mx - 3, my - 3, mx + 3, my + 3, 0xFFFFFFFF);
        line(ctx, mx, my, mx + fx * 9, my + fz * 9, 0xFFFFFFFF, 2);
        ctx.disableScissor();
        ctx.drawText(textRenderer, "N", (x0 + x1) / 2 - 2, y0 + 3, 0xFFFFFFFF, false);
        ctx.drawText(textRenderer, ClientRoads.NODES.isEmpty() ? "No roads mapped - you can still click to set a destination"
                : "Click the map to set a destination", x0 + 4, y1 - 11, 0xFFB0C4E0, false);
    }

    private static void line(DrawContext ctx, double ax, double ay, double bx, double by, int color, int thick) {
        double len = Math.hypot(bx - ax, by - ay);
        int steps = Math.max(1, (int) Math.ceil(len));
        int h = thick / 2;
        for (int i = 0; i <= steps; i++) {
            int x = (int) Math.round(ax + (bx - ax) * i / steps), y = (int) Math.round(ay + (by - ay) * i / steps);
            ctx.fill(x - h, y - h, x - h + thick, y - h + thick, color);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (tab == 0 && p != null && mouseX >= mapX0() && mouseX < mapX1() && mouseY >= mapY0() && mouseY < mapY1()) {
            int mx = (mapX0() + mapX1()) / 2, my = (mapY0() + mapY1()) / 2;
            double wx = p.getX() + (mouseX - mx) / scale(), wz = p.getZ() + (mouseY - my) / scale();
            Navigator.navigateTo(wx, wz);
            return true;
        }
        return false;
    }
}
