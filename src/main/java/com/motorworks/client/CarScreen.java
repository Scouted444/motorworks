package com.motorworks.client;

import com.motorworks.mc.Net;
import com.motorworks.CarEntity;
import com.motorworks.CarSpec;
import com.motorworks.Motorworks;
import com.motorworks.Palette;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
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
    private EditBox xField, zField, radioField, plateField;

    public CarScreen() {
        super(Component.literal("Car screen"));
    }

    private static float scale() {
        return new float[]{0.25f, 0.5f, 1f, 2f}[zoom];   // screen pixels per block
    }

    @Override
    public boolean isPauseScreen() {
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
            Button b = Button.builder(Component.literal(tabs[i]), btn -> {
                tab = t;
                rebuildWidgets();
            }).bounds(left + 8 + slot * tabW, top + 8, tabW - 4, 18).build();
            b.active = tab != i;
            addRenderableWidget(b);
            slot++;
        }
        int cx = left + 12, cy = top + 36;
        if (tab == 0) {
            addRenderableWidget(Button.builder(Component.literal("+"), b -> zoom = Math.min(3, zoom + 1)).bounds(left + W - 30, cy + 4, 20, 20).build());
            addRenderableWidget(Button.builder(Component.literal("-"), b -> zoom = Math.max(0, zoom - 1)).bounds(left + W - 30, cy + 28, 20, 20).build());
            addRenderableWidget(Button.builder(Component.literal(satellite ? "Sat" : "Plain"), b -> {
                satellite = !satellite;
                b.setMessage(Component.literal(satellite ? "Sat" : "Plain"));
            }).bounds(left + W - 32, cy + 56, 28, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Clear"), b -> Navigator.clear()).bounds(left + W - 54, top + H - 28, 44, 20).build());
        } else if (tab == 1) {
            xField = new EditBox(font, cx + 20, cy + 16, 90, 18, Component.literal("X"));
            zField = new EditBox(font, cx + 140, cy + 16, 90, 18, Component.literal("Z"));
            Vec3 d = Navigator.destination();
            LocalPlayer p = Minecraft.getInstance().player;
            xField.setValue(String.valueOf((int) (d != null ? d.x : p != null ? p.getX() : 0)));
            zField.setValue(String.valueOf((int) (d != null ? d.z : p != null ? p.getZ() : 0)));
            addRenderableWidget(xField);
            addRenderableWidget(zField);
            addRenderableWidget(Button.builder(Component.literal("Go"), b -> {
                try {
                    Navigator.navigateTo(Double.parseDouble(xField.getValue().trim()) + 0.5, Double.parseDouble(zField.getValue().trim()) + 0.5);
                    tab = 0;
                    rebuildWidgets();
                } catch (NumberFormatException ignored) {
                }
            }).bounds(cx + 240, cy + 15, 60, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Set home here"), b -> {
                if (p != null) {
                    Navigator.setHome(p.position());
                }
            }).bounds(cx, cy + 56, 120, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Drive home"), b -> {
                if (Navigator.home() != null) {
                    Navigator.navigateTo(Navigator.home().x, Navigator.home().z);
                    tab = 0;
                    rebuildWidgets();
                }
            }).bounds(cx + 126, cy + 56, 100, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Clear route"), b -> Navigator.clear()).bounds(cx, cy + 82, 120, 20).build());
        } else if (tab == 2) {
            CarEntity car = car();
            for (int i = 0; i < CarAudio.STATIONS.length; i++) {
                int st = i;
                Button b = Button.builder(Component.literal(CarAudio.STATIONS[i]), btn -> setting(1, st))
                        .bounds(cx + (i % 4) * 80, cy + (i / 4) * 22, 76, 20).build();
                b.active = car == null || car.getRadio() != i;
                addRenderableWidget(b);
            }
            addRenderableWidget(Button.builder(Component.literal("Radio off"), b -> setting(1, -1)).bounds(cx + 160, cy + 66, 76, 20).build());
            if (car != null && !car.getCd().isEmpty()) {
                addRenderableWidget(Button.builder(Component.literal("Play CD"), b -> setting(1, CarEntity.RADIO_CD)).bounds(cx, top + H - 30, 76, 20).build());
                addRenderableWidget(Button.builder(Component.literal("Eject CD"), b -> {
                    setting(2, 0);
                    rebuildWidgets();
                }).bounds(cx + 80, top + H - 30, 76, 20).build());
            }
        } else if (tab == 4) {
            CarEntity car = car();
            if (car != null) {
                String[] modes = {"Lights: OFF", "Lights: ON", "Lights + SIREN"};
                addRenderableWidget(Button.builder(Component.literal(modes[car.getPoliceMode()]), b -> {
                    setting(4, car.getPoliceMode() + 1);
                }).bounds(cx, cy, 104, 20).build());
                addRenderableWidget(Button.builder(Component.literal("<"), b -> setting(5, car.getRadioChannel() - 1)).bounds(cx + 112, cy, 20, 20).build());
                addRenderableWidget(Button.builder(Component.literal(">"), b -> setting(5, car.getRadioChannel() + 1)).bounds(cx + 190, cy, 20, 20).build());
                radioField = new EditBox(font, cx, cy + 26, 250, 18, Component.literal("Message"));
                radioField.setMaxLength(com.motorworks.PoliceRadio.MAX_LENGTH);
                radioField.setHint(Component.literal("Type a radio call...").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
                addRenderableWidget(radioField);
                addRenderableWidget(Button.builder(Component.literal("Send"), b -> sendRadio()).bounds(cx + 256, cy + 25, 60, 20).build());
                for (int i = 0; i < PoliceRadioClient.CODES.length; i++) {
                    String code = PoliceRadioClient.CODES[i];
                    addRenderableWidget(Button.builder(Component.literal(code), b -> PoliceRadioClient.send(code))
                            .bounds(cx + (i % 3) * 82, cy + 50 + (i / 3) * 22, 78, 20).build());
                }
                addRenderableWidget(Button.builder(Component.literal("Share location"), b -> PoliceRadioClient.shareLocation())
                        .bounds(cx + 246, cy + 50, 70, 20).build());
                if (PoliceRadioClient.lastLocation() != null) {
                    addRenderableWidget(Button.builder(Component.literal("Go there"), b -> {
                        BlockPos p = PoliceRadioClient.lastLocation();
                        Navigator.navigateTo(p.getX() + 0.5, p.getZ() + 0.5);
                    }).bounds(cx + 246, cy + 72, 70, 20).build());
                }
                if (!car.getLaptop().isEmpty()) {
                    addRenderableWidget(Button.builder(Component.literal("Open laptop"), b -> minecraft.gui.setScreen(new MdtScreen()))
                            .bounds(cx, top + H - 28, 100, 20).build());
                    addRenderableWidget(Button.builder(Component.literal("Take laptop"), b -> {
                        setting(6, 0);
                        onClose();
                    }).bounds(cx + 106, top + H - 28, 90, 20).build());
                }
            }
        } else if (tab == 3) {
            CarEntity plateCar = car();
            if (plateCar != null) {
                plateField = new EditBox(font, left + W - 206, top + H - 56, 120, 18, Component.literal("Plate"));
                plateField.setMaxLength(CarEntity.PLATE_MAX);
                plateField.setValue(plateCar.getPlate());
                addRenderableWidget(plateField);
                addRenderableWidget(Button.builder(Component.literal("Set plate"), b -> {
                    net.minecraft.network.FriendlyByteBuf buf = Net.buf();
                    buf.writeVarInt(plateCar.getId());
                    buf.writeUtf(CarEntity.cleanPlate(plateField.getValue()));
                    buf.writeVarInt(plateCar.getPlateStyle());
                    NetClient.toServer(Motorworks.PLATE_PACKET, buf);
                }).bounds(left + W - 82, top + H - 56, 70, 18).build());
                addRenderableWidget(Button.builder(Component.literal("Style: " + CarEntity.PLATE_STYLES[plateCar.getPlateStyle()]), b -> {
                    int next = (plateCar.getPlateStyle() + 1) % CarEntity.PLATE_STYLES.length;
                    net.minecraft.network.FriendlyByteBuf buf = Net.buf();
                    buf.writeVarInt(plateCar.getId());
                    buf.writeUtf(plateCar.getPlate());
                    buf.writeVarInt(next);
                    NetClient.toServer(Motorworks.PLATE_PACKET, buf);
                    b.setMessage(Component.literal("Style: " + CarEntity.PLATE_STYLES[next]));
                }).bounds(left + W - 206, top + H - 80, 120, 18).build());
            }
            addRenderableWidget(Button.builder(Component.literal("Units: " + ClientPrefs.unit()), b -> {
                ClientPrefs.toggleMph();
                b.setMessage(Component.literal("Units: " + ClientPrefs.unit()));
            }).bounds(left + W - 112, top + H - 30, 100, 20).build());
            CarEntity car = car();
            if (car != null && CarSpec.neon(car.getSpec()) >= 0) {
                boolean off = CarSpec.neonOff(car.getSpec());
                addRenderableWidget(Button.builder(Component.literal(off ? "Neon: OFF" : "Neon: ON"), b -> {
                    setting(0, off ? 1 : 0);
                    b.setMessage(Component.literal(off ? "Neon: ON" : "Neon: OFF"));
                }).bounds(cx, top + H - 30, 100, 20).build());
            }
        }
    }

    /** Sends a car setting to the server: 0 neon, 1 radio (-1 off / station / RADIO_CD), 2 eject CD. */
    private static void setting(int id, int value) {
        FriendlyByteBuf buf = Net.buf();
        buf.writeVarInt(id);
        buf.writeVarInt(value);
        NetClient.toServer(Motorworks.CAR_SETTING_PACKET, buf);
    }

    private void sendRadio() {
        if (radioField != null && !radioField.getValue().isBlank()) {
            PoliceRadioClient.send(radioField.getValue());
            radioField.setValue("");
        }
    }

    @Override
    public boolean keyPressed(KeyEvent press) {
        int keyCode = press.key();
        if (tab == 4 && radioField != null && radioField.isFocused() && (keyCode == 257 || keyCode == 335)) {   // Enter sends
            sendRadio();
            return true;
        }
        return super.keyPressed(press);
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
            onClose();
            return;
        }
        if (tab == 4) {             // refresh the buttons when the lights, channel, laptop or last location change
            boolean lap = !car.getLaptop().isEmpty();
            int logSize = PoliceRadioClient.LOG.size() + (PoliceRadioClient.lastLocation() != null ? 1000 : 0);
            if (shownMode >= 0 && (car.getPoliceMode() != shownMode || car.getRadioChannel() != shownChannel
                    || lap != shownLaptop || logSize != shownLog)) {
                String typed = radioField != null ? radioField.getValue() : "";
                rebuildWidgets();
                if (radioField != null) {
                    radioField.setValue(typed);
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
        return c != null && CarSpec.hasScreen(c.getSpec());
    }

    private static CarEntity car() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && p.getVehicle() instanceof CarEntity c ? c : null;
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        int mouseX = ctx.mouseX(), mouseY = ctx.mouseY();
        // the tablet: bezel, glass, status bar
        ctx.fill(left - 4, top - 4, left + W + 4, top + H + 4, 0xFF0A0A0C);
        ctx.fill(left, top, left + W, top + H, 0xFF141A24);
        ctx.fill(left, top + 30, left + W, top + 31, 0xFF2A3446);
        if (tab == 0) {
            drawMap(ctx);
        } else if (tab == 1) {
            ctx.text(font, "X", left + 22, top + 57, 0xFFB0C4E0, false);
            ctx.text(font, "Z", left + 142, top + 57, 0xFFB0C4E0, false);
            ctx.text(font, "Destination", left + 12, top + 40, 0xFFFFFFFF, false);
            Vec3 home = Navigator.home();
            ctx.text(font, home == null ? "No home saved" : "Home: " + (int) home.x + ", " + (int) home.z,
                    left + 12, top + 145, 0xFF8090A8, false);
            ctx.text(font, ClientRoads.NODES.isEmpty() ? "No roads mapped here yet - use a Road Surveyor"
                    : ClientRoads.NODES.size() + " road points mapped in this dimension", left + 12, top + 160, 0xFF8090A8, false);
        } else if (tab == 2) {
            CarEntity car = car();
            if (car != null) {
                ctx.text(font, "Now: " + CarAudio.label(car), left + 12, top + 130, 0xFFFFD27F, false);
                String cd = car.getCd();
                if (cd.isEmpty()) {
                    ctx.text(font, "CD slot empty - right-click the car with a CD or music disc", left + 12, top + 146, 0xFF8090A8, false);
                } else {
                    ctx.text(font, "CD: " + com.motorworks.CdItem.slotTitle(cd), left + 12, top + 146, 0xFFFFFFFF, false);
                    if (Boolean.FALSE.equals(CarAudio.fileAvailable(cd))) {
                        ctx.text(font, "(that song isn't in your motorworks_music folder)", left + 12, top + 158, 0xFFFF8080, false);
                    }
                }
            }
        } else if (tab == 4) {
            drawPolice(ctx);
        } else {
            drawCarInfo(ctx);
        }
        super.extractRenderState(ctx);
    }

    private void drawPolice(GuiGraphicsExtractor ctx) {
        CarEntity car = car();
        if (car == null) {
            return;
        }
        ctx.centeredText(font, "Ch " + car.getRadioChannel(), left + 12 + 161, top + 42, 0xFF7FD0FF);
        int y = top + 36 + 98;
        ctx.text(font, "Radio (everyone in a police car on channel " + car.getRadioChannel() + "):", left + 12, y - 12, 0xFF8090A8, false);
        List<String> log = PoliceRadioClient.LOG;
        int shown = Math.min(log.size(), 3);
        for (int i = 0; i < shown; i++) {
            String line = log.get(log.size() - shown + i);
            ctx.text(font, font.plainSubstrByWidth(line, W - 24), left + 12, y + i * 10, 0xFFFFFFFF, false);
        }
        if (log.isEmpty()) {
            ctx.text(font, "No calls yet", left + 12, y, 0xFF606A7A, false);
        }
        if (car.getLaptop().isEmpty()) {
            ctx.text(font, "Laptop stand: right-click the car holding a Police Laptop", left + 12, top + H - 22, 0xFF606A7A, false);
        }
    }

    private void drawCarInfo(GuiGraphicsExtractor ctx) {
        CarEntity car = car();
        if (car == null) {
            return;
        }
        int spec = car.getSpec();
        int y = top + 40;
        String name = car.getCarType().year(CarSpec.era(spec)) + " " + car.getCarType().brand.display + " "
                + Component.translatable("item.motorworks." + car.getCarType().id).getString().replaceFirst("^" + car.getCarType().brand.display + " ", "");
        ctx.text(font, name, left + 12, y, 0xFFFFFFFF, false);
        ctx.text(font, ClientPrefs.speed(car.getMeasuredSpeed()) + " " + ClientPrefs.unit() + "   gear " + (car.getGear() < 0 ? "R" : car.getGear() == 0 ? "N" : String.valueOf(car.getGear())),
                left + 12, y + 14, 0xFF7FD0FF, false);
        ctx.text(font, "Paint: " + Palette.NAMES[car.getColor()], left + 12, y + 30, 0xFFB0C4E0, false);
        List<Component> lines = CarSpec.describe(spec);
        for (int i = 0; i < lines.size(); i++) {
            ctx.text(font, lines.get(i), left + 12, y + 44 + i * 11, 0xFFFFFFFF, false);
        }
        if (lines.isEmpty()) {
            ctx.text(font, "No upgrades fitted", left + 12, y + 44, 0xFF8090A8, false);
        }
    }

    private int mapX0() { return left + 8; }
    private int mapY0() { return top + 36; }
    private int mapX1() { return left + W - 36; }
    private int mapY1() { return top + H - 8; }

    private void drawMap(GuiGraphicsExtractor ctx) {
        LocalPlayer p = Minecraft.getInstance().player;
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
            ctx.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, SatMap.TEXTURE, tx, ty, 0f, 0f, ts, ts, SatMap.SIZE, SatMap.SIZE, SatMap.SIZE, SatMap.SIZE);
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
        Vec3 dest = Navigator.destination();
        if (dest != null) {
            double dx = mx + (dest.x - cxw) * s, dy = my + (dest.z - czw) * s;
            line(ctx, px, py, dx, dy, 0xFF3C96FF, 1);
            ctx.fill((int) dx - 3, (int) dy - 3, (int) dx + 3, (int) dy + 3, 0xFFFF4040);
        }
        // you: a white marker with a nose pointing the way the car faces (north is up)
        double yaw = Math.toRadians(p.getVehicle() != null ? p.getVehicle().getYRot() : p.getYRot());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        ctx.fill(mx - 3, my - 3, mx + 3, my + 3, 0xFFFFFFFF);
        line(ctx, mx, my, mx + fx * 9, my + fz * 9, 0xFFFFFFFF, 2);
        ctx.disableScissor();
        ctx.text(font, "N", (x0 + x1) / 2 - 2, y0 + 3, 0xFFFFFFFF, false);
        ctx.text(font, ClientRoads.NODES.isEmpty() ? "No roads mapped - you can still click to set a destination"
                : "Click the map to set a destination", x0 + 4, y1 - 11, 0xFFB0C4E0, false);
    }

    private static void line(GuiGraphicsExtractor ctx, double ax, double ay, double bx, double by, int color, int thick) {
        double len = Math.hypot(bx - ax, by - ay);
        int steps = Math.max(1, (int) Math.ceil(len));
        int h = thick / 2;
        for (int i = 0; i <= steps; i++) {
            int x = (int) Math.round(ax + (bx - ax) * i / steps), y = (int) Math.round(ay + (by - ay) * i / steps);
            ctx.fill(x - h, y - h, x - h + thick, y - h + thick, color);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean twice) {
        double mouseX = click.x(), mouseY = click.y();
        int button = click.button();
        if (super.mouseClicked(click, twice)) {
            return true;
        }
        LocalPlayer p = Minecraft.getInstance().player;
        if (tab == 0 && p != null && mouseX >= mapX0() && mouseX < mapX1() && mouseY >= mapY0() && mouseY < mapY1()) {
            int mx = (mapX0() + mapX1()) / 2, my = (mapY0() + mapY1()) / 2;
            double wx = p.getX() + (mouseX - mx) / scale(), wz = p.getZ() + (mouseY - my) / scale();
            Navigator.navigateTo(wx, wz);
            return true;
        }
        return false;
    }
}
