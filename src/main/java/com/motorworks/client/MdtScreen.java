package com.motorworks.client;

import com.motorworks.mc.Net;
import com.motorworks.CarEntity;
import com.motorworks.Motorworks;
import com.motorworks.Palette;
import com.motorworks.PoliceRadio;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;

/**
 * The police laptop: a mobile data terminal. Dispatch (the police radio), Radar (every vehicle nearby with its plate,
 * speed, driver and registered owner), Units (every police car out there, tap one to drive to it) and Map.
 */
@Environment(EnvType.CLIENT)
public class MdtScreen extends Screen {
    private static final int W = 380, H = 240;
    private static final int BG = 0xFF0C1424, PANEL = 0xFF132036, HEAD = 0xFF1B3F8B, TEXT = 0xFFE6EEFF, DIM = 0xFF7D8FB0, ALERT = 0xFFFF5A5A;
    private static int tab;

    record Vehicle(String type, int year, int color, String plate, String owner, String driver, int kmh, int dist, boolean locked) {
    }

    record Unit(String name, int channel, int mode, int x, int z, int dist) {
    }

    static final List<Vehicle> VEHICLES = new ArrayList<>();
    static final List<Unit> UNITS = new ArrayList<>();
    private static long lastData;

    private int left, top, ticks, selected = -1;
    private EditBox field;

    public MdtScreen() {
        super(Component.literal("Police Laptop"));
    }

    /** Listens for the radar/units data (registered once at startup). */
    public static void register() {
        NetClient.onClient(PoliceRadio.MDT_DATA, (client, buf) -> {
            List<Vehicle> v = new ArrayList<>();
            int n = buf.readVarInt();
            for (int i = 0; i < n; i++) {
                v.add(new Vehicle(buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(), buf.readUtf(),
                        buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));
            }
            List<Unit> u = new ArrayList<>();
            int m = buf.readVarInt();
            for (int i = 0; i < m; i++) {
                u.add(new Unit(buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readInt(), buf.readInt(), buf.readVarInt()));
            }
            client.execute(() -> {
                VEHICLES.clear();
                VEHICLES.addAll(v);
                UNITS.clear();
                UNITS.addAll(u);
                lastData = System.currentTimeMillis();
            });
        });
    }

    private static CarEntity car() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof CarEntity c ? c : null;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        String[] tabs = {"Dispatch", "Radar", "Units", "Map"};
        for (int i = 0; i < tabs.length; i++) {
            int t = i;
            Button b = Button.builder(Component.literal(tabs[i]), btn -> {
                tab = t;
                selected = -1;
                rebuildWidgets();
            }).bounds(left + 6 + i * 72, top + 22, 68, 16).build();
            b.active = tab != i;
            addRenderableWidget(b);
        }
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose()).bounds(left + W - 54, top + 22, 48, 16).build());
        int cx = left + 8, cy = top + 46;
        CarEntity car = car();
        if (tab == 0 && car != null) {
            addRenderableWidget(Button.builder(Component.literal("<"), b -> setting(5, car.getRadioChannel() - 1)).bounds(cx + 70, cy, 16, 16).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> setting(5, car.getRadioChannel() + 1)).bounds(cx + 112, cy, 16, 16).build());
            String[] modes = {"Lights OFF", "Lights ON", "Lights+SIREN"};
            addRenderableWidget(Button.builder(Component.literal(modes[car.getPoliceMode()]), b -> setting(4, car.getPoliceMode() + 1))
                    .bounds(cx + 140, cy, 90, 16).build());
            field = new EditBox(font, cx, top + H - 50, W - 82, 16, Component.literal("Message"));
            field.setMaxLength(PoliceRadio.MAX_LENGTH);
            field.setHint(Component.literal("Radio call...").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            addRenderableWidget(field);
            addRenderableWidget(Button.builder(Component.literal("Send"), b -> send()).bounds(left + W - 70, top + H - 50, 62, 16).build());
            for (int i = 0; i < PoliceRadioClient.CODES.length; i++) {
                String code = PoliceRadioClient.CODES[i];
                addRenderableWidget(Button.builder(Component.literal(code), b -> PoliceRadioClient.send(code))
                        .bounds(cx + i * 61, top + H - 28, 58, 16).build());
            }
            addRenderableWidget(Button.builder(Component.literal("Share location"), b -> PoliceRadioClient.shareLocation())
                    .bounds(left + W - 106, cy, 98, 16).build());
            if (PoliceRadioClient.lastLocation() != null) {
                addRenderableWidget(Button.builder(Component.literal("Go to last location"), b -> {
                    BlockPos p = PoliceRadioClient.lastLocation();
                    Navigator.navigateTo(p.getX() + 0.5, p.getZ() + 0.5);
                }).bounds(left + W - 106, cy + 20, 98, 16).build());
            }
        }
        query();
    }

    private void send() {
        if (field != null && !field.getValue().isBlank()) {
            PoliceRadioClient.send(field.getValue());
            field.setValue("");
        }
    }

    private static void setting(int id, int value) {
        FriendlyByteBuf buf = Net.buf();
        buf.writeVarInt(id);
        buf.writeVarInt(value);
        NetClient.toServer(Motorworks.CAR_SETTING_PACKET, buf);
    }

    private static void query() {
        NetClient.toServer(PoliceRadio.MDT_QUERY, Net.buf());
    }

    private int shownLog = -1, shownMode = -1, shownChannel = -1;

    @Override
    public void tick() {
        CarEntity car = car();
        if (car == null || car.getLaptop().isEmpty()) {
            onClose();
            return;
        }
        if (++ticks % 20 == 0) {
            query();
        }
        if (tab == 0) {
            int log = PoliceRadioClient.LOG.size() + (PoliceRadioClient.lastLocation() != null ? 1000 : 0);
            if (shownLog >= 0 && (log != shownLog || car.getPoliceMode() != shownMode || car.getRadioChannel() != shownChannel)) {
                String typed = field != null ? field.getValue() : "";
                rebuildWidgets();
                if (field != null) {
                    field.setValue(typed);
                }
            }
            shownLog = log;
            shownMode = car.getPoliceMode();
            shownChannel = car.getRadioChannel();
        }
        if (tab == 3) {
            SatMap.want();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent press) {
        int keyCode = press.key();
        if (tab == 0 && field != null && field.isFocused() && (keyCode == 257 || keyCode == 335)) {
            send();
            return true;
        }
        return super.keyPressed(press);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean twice) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        int rowTop = top + 60;
        if (tab == 1 && mx >= left + 6 && mx <= left + W - 6 && my >= rowTop) {
            int i = (int) ((my - rowTop) / 11);
            if (i >= 0 && i < Math.min(VEHICLES.size(), 9)) {
                selected = i;
                return true;
            }
        }
        if (tab == 2 && mx >= left + 6 && mx <= left + W - 6 && my >= rowTop) {
            int i = (int) ((my - rowTop) / 12);
            if (i >= 0 && i < UNITS.size()) {
                Unit u = UNITS.get(i);
                Navigator.navigateTo(u.x() + 0.5, u.z() + 0.5);
                if (minecraft != null && minecraft.player != null) {
                    minecraft.player.sendOverlayMessage(Component.literal("GPS set to " + u.name()));
                }
                return true;
            }
        }
        return super.mouseClicked(click, twice);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        int mouseX = ctx.mouseX(), mouseY = ctx.mouseY();
        ctx.fill(left - 4, top - 4, left + W + 4, top + H + 4, 0xFF2A2E36);               // rugged case
        ctx.fill(left, top, left + W, top + H, BG);
        ctx.fill(left, top, left + W, top + 18, HEAD);
        ctx.text(font, "MOBILE DATA TERMINAL", left + 6, top + 5, 0xFFFFFFFF, false);
        CarEntity car = car();
        String status = car != null ? "UNIT " + (minecraft.player != null ? minecraft.player.getName().getString().toUpperCase() : "") + "  CH " + car.getRadioChannel() : "";
        ctx.text(font, status, left + W - 6 - font.width(status), top + 5, 0xFFBFD4FF, false);
        if (tab == 0) {
            dispatch(ctx, car);
        } else if (tab == 1) {
            radar(ctx);
        } else if (tab == 2) {
            units(ctx);
        } else {
            map(ctx, car);
        }
        super.extractRenderState(ctx);
    }

    private void dispatch(GuiGraphicsExtractor ctx, CarEntity car) {
        if (car == null) {
            return;
        }
        int x = left + 8, y = top + 46;
        ctx.text(font, "Channel", x, y + 4, DIM, false);
        ctx.centeredText(font, String.valueOf(car.getRadioChannel()), x + 99, y + 4, TEXT);
        ctx.fill(x - 2, y + 42, left + W - 6, top + H - 56, PANEL);
        ctx.text(font, "Radio traffic", x, y + 30, DIM, false);
        List<String> log = PoliceRadioClient.LOG;
        int rows = Math.min(log.size(), 9);
        for (int i = 0; i < rows; i++) {
            String line = log.get(log.size() - rows + i);
            ctx.text(font, font.plainSubstrByWidth(line, W - 20), x + 2, y + 46 + i * 11, TEXT, false);
        }
        if (log.isEmpty()) {
            ctx.text(font, "No calls yet. Everyone in a police car on this channel hears you.", x + 2, y + 46, DIM, false);
        }
    }

    private void radar(GuiGraphicsExtractor ctx) {
        int x = left + 8, y = top + 46;
        boolean mph = ClientPrefs.mph();
        ctx.text(font, "PLATE      VEHICLE                    SPEED     DIST   DRIVER", x, y, DIM, false);
        if (VEHICLES.isEmpty()) {
            ctx.text(font, lastData == 0 ? "Scanning..." : "No vehicles within " + (int) PoliceRadio.RADAR_RANGE + " blocks", x, y + 14, DIM, false);
        }
        for (int i = 0; i < Math.min(VEHICLES.size(), 9); i++) {
            Vehicle v = VEHICLES.get(i);
            int ry = y + 14 + i * 11;
            if (i == selected) {
                ctx.fill(left + 6, ry - 2, left + W - 6, ry + 9, 0xFF24427A);
            }
            int speed = mph ? (int) Math.round(v.kmh() / 1.609) : v.kmh();
            boolean speeding = v.kmh() > 90;
            ctx.text(font, v.plate(), x, ry, 0xFFFFE680, false);
            String name = v.year() + " " + Component.translatable("item.motorworks." + v.type()).getString();
            ctx.text(font, font.plainSubstrByWidth(name, 128), x + 58, ry, TEXT, false);
            ctx.text(font, speed + " " + ClientPrefs.unit(), x + 196, ry, speeding ? ALERT : TEXT, false);
            ctx.text(font, v.dist() + "m", x + 250, ry, TEXT, false);
            ctx.text(font, font.plainSubstrByWidth(v.driver().isEmpty() ? "parked" : v.driver(), 80), x + 284, ry,
                    v.driver().isEmpty() ? DIM : TEXT, false);
        }
        if (selected >= 0 && selected < VEHICLES.size()) {
            Vehicle v = VEHICLES.get(selected);
            int py = top + H - 52;
            ctx.fill(left + 6, py - 4, left + W - 6, top + H - 6, PANEL);
            ctx.fill(left + 12, py, left + 26, py + 14, 0xFF000000 | Palette.rgb(v.color()));
            ctx.text(font, "PLATE CHECK  " + v.plate(), left + 32, py, 0xFFFFE680, false);
            ctx.text(font, v.year() + " " + Component.translatable("item.motorworks." + v.type()).getString() + ", "
                    + Palette.NAMES[v.color()].toLowerCase(), left + 32, py + 11, TEXT, false);
            ctx.text(font, "Registered owner: " + v.owner() + (v.locked() ? "   (locked)" : ""), left + 32, py + 22, TEXT, false);
            boolean stolen = !v.driver().isEmpty() && !v.owner().equals(v.driver()) && !v.owner().equals("Unregistered");
            ctx.text(font, stolen ? "DRIVER IS NOT THE OWNER" : v.kmh() > 90 ? "SPEEDING" : "No alerts", left + 32, py + 33,
                    stolen || v.kmh() > 90 ? ALERT : 0xFF7CFC9A, false);
        } else if (!VEHICLES.isEmpty()) {
            ctx.text(font, "Click a vehicle to run its plate. Red speeds are over 90 km/h.", x, top + H - 16, DIM, false);
        }
    }

    private void units(GuiGraphicsExtractor ctx) {
        int x = left + 8, y = top + 46;
        ctx.text(font, "UNIT                  CHANNEL   STATUS          DISTANCE", x, y, DIM, false);
        for (int i = 0; i < UNITS.size() && i < 14; i++) {
            Unit u = UNITS.get(i);
            int ry = y + 14 + i * 12;
            ctx.text(font, font.plainSubstrByWidth(u.name(), 110), x, ry, TEXT, false);
            ctx.text(font, String.valueOf(u.channel()), x + 130, ry, TEXT, false);
            String[] st = {"Patrol", "Lights", "Code 3 (siren)"};
            ctx.text(font, st[u.mode()], x + 180, ry, u.mode() == 2 ? ALERT : u.mode() == 1 ? 0xFF7FB2FF : TEXT, false);
            ctx.text(font, u.dist() + " blocks", x + 270, ry, TEXT, false);
        }
        ctx.text(font, "Click a unit to set your GPS to it.", x, top + H - 16, DIM, false);
    }

    private void map(GuiGraphicsExtractor ctx, CarEntity car) {
        int x0 = left + 6, y0 = top + 44, x1 = left + W - 6, y1 = top + H - 6;
        ctx.fill(x0, y0, x1, y1, 0xFF1C2A22);
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        double px = minecraft.player.getX(), pz = minecraft.player.getZ();
        int mx = (x0 + x1) / 2, my = (y0 + y1) / 2;
        ctx.enableScissor(x0, y0, x1, y1);
        if (SatMap.ready()) {
            int tx = (int) Math.round(mx + (SatMap.originX() - px)), ty = (int) Math.round(my + (SatMap.originZ() - pz));
            ctx.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, SatMap.TEXTURE, tx, ty, 0f, 0f, SatMap.SIZE, SatMap.SIZE, SatMap.SIZE, SatMap.SIZE, SatMap.SIZE, SatMap.SIZE);
        }
        for (Unit u : UNITS) {
            int ux = (int) Math.round(mx + (u.x() + 0.5 - px)), uz = (int) Math.round(my + (u.z() + 0.5 - pz));
            ctx.fill(ux - 2, uz - 2, ux + 3, uz + 3, u.mode() > 0 ? 0xFFFF4040 : 0xFF3F7FFF);
            ctx.text(font, u.name(), ux + 4, uz - 4, 0xFFFFFFFF, true);
        }
        BlockPos last = PoliceRadioClient.lastLocation();
        if (last != null) {
            int lx = (int) Math.round(mx + (last.getX() + 0.5 - px)), lz = (int) Math.round(my + (last.getZ() + 0.5 - pz));
            ctx.fill(lx - 3, lz - 3, lx + 4, lz + 4, 0xFFFFD040);
        }
        ctx.fill(mx - 2, my - 2, mx + 3, my + 3, 0xFFFFFFFF);
        ctx.disableScissor();
        ctx.text(font, "1 pixel = 1 block   blue/red: units   yellow: last shared location", x0 + 4, y1 - 11, 0xFFFFFFFF, true);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
