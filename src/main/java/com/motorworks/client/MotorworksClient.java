package com.motorworks.client;

import com.motorworks.mc.Data;
import com.motorworks.mc.Net;
import com.motorworks.mc.Ids;
import com.motorworks.CarEntity;
import com.motorworks.CarSpec;
import com.motorworks.CarItem;
import com.motorworks.CarType;
import com.motorworks.Motorworks;
import com.motorworks.Palette;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

@Environment(EnvType.CLIENT)
public class MotorworksClient implements ClientModInitializer {
    private static KeyMapping hornKey;
    private static KeyMapping cruiseKey;
    private static KeyMapping screenKey;
    private static KeyMapping leftKey, rightKey, hazardKey, lightsKey, policeKey, radioKey, manualKey, gearUpKey, gearDownKey;
    private static boolean lastBlink;
    private static int helpTicks;

    /** Indicator and police keys, and the tick-tock of the indicators for whoever's in the car. */
    private static void tickSignalsAndPolice(Minecraft client) {
        CarEntity car = client.player != null && client.player.getVehicle() instanceof CarEntity c ? c : null;
        boolean driver = car != null && car.getControllingPassenger() == client.player;
        while (leftKey.consumeClick()) {
            if (driver) {
                sendSetting(3, CarEntity.SIGNAL_LEFT);
            }
        }
        while (rightKey.consumeClick()) {
            if (driver) {
                sendSetting(3, CarEntity.SIGNAL_RIGHT);
            }
        }
        while (lightsKey.consumeClick()) {
            if (driver && Headlights.lamps(car.getCarType()) != null) {
                int next = (car.getLights() + 1) % 4;
                sendSetting(7, next);
                client.gui.hud.setOverlayMessage(Component.literal("Headlights: " + Headlights.MODES[next]), false);
                client.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(net.minecraft.sounds.SoundEvents.LEVER_CLICK), 1.4f, 0.4f));
            }
        }
        while (hazardKey.consumeClick()) {
            if (driver) {
                sendSetting(3, CarEntity.SIGNAL_HAZARD);
            }
        }
        while (policeKey.consumeClick()) {
            if (driver && car.getCarType() == CarType.POLICE) {
                int next = (car.getPoliceMode() + 1) % 3;
                sendSetting(4, next);
                client.gui.hud.setOverlayMessage(Component.literal(new String[]{"Lights off", "Lights on", "Lights and siren"}[next]), false);
            }
        }
        while (radioKey.consumeClick()) {
            if (car != null && car.getCarType() == CarType.POLICE) {
                client.gui.setScreen(car.getLaptop().isEmpty() ? CarScreen.openPolice() : new MdtScreen());
            }
        }
        // the relay clicking in time with the indicators
        boolean blink = client.level != null && ((client.level.getGameTime() / 8) & 1) == 0;
        if (car != null && car.getSignal() != CarEntity.SIGNAL_OFF && blink != lastBlink) {
            client.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.core.Holder.direct(net.minecraft.sounds.SoundEvents.LEVER_CLICK), blink ? 1.9f : 1.6f, 0.25f));
        }
        lastBlink = blink;
    }

    private static void tickGearbox(Minecraft client) {
        CarEntity car = client.player != null && client.player.getVehicle() instanceof CarEntity c
                && c.getControllingPassenger() == client.player && !c.getCarType().isBoat() ? c : null;
        while (manualKey.consumeClick()) {
            if (car != null) {
                boolean on = car.toggleManual();
                client.gui.hud.setOverlayMessage(on ? Component.literal("Manual gearbox: ").append(gearUpKey.getTranslatedKeyMessage())
                        .append(Component.literal(" up, ")).append(gearDownKey.getTranslatedKeyMessage()).append(Component.literal(" down"))
                        : Component.literal("Automatic gearbox"), false);
            }
        }
        while (gearUpKey.consumeClick()) {
            if (car != null && car.manual) {
                car.shift(1);
            }
        }
        while (gearDownKey.consumeClick()) {
            if (car != null && car.manual) {
                car.shift(-1);
            }
        }
    }

    static final KeyMapping.Category KEYS = KeyMapping.Category.register(com.motorworks.mc.Ids.of("motorworks"));

    private static void sendSetting(int id, int value) {
        net.minecraft.network.FriendlyByteBuf buf = Net.buf();
        buf.writeVarInt(id);
        buf.writeVarInt(value);
        NetClient.toServer(Motorworks.CAR_SETTING_PACKET, buf);
    }

    @Override
    public void onInitializeClient() {
        BlockMeshes.register();
        for (CarType type : CarType.values()) {
            EntityDraw.register(type.entityType, context -> new CarRenderer(context, type));
        }
        for (com.motorworks.TrailerType tt : com.motorworks.TrailerType.values()) {
            EntityDraw.register(tt.entityType, TrailerRenderer::new);
        }

        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, com.motorworks.mc.Ids.of("paint"), PaintTint.CODEC);
        net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry.register(ctx -> new CarPreview.Renderer());

        CarEntity.shakeHook = ClientPrefs.Pref.SHAKE::on;
        CarEntity.engineSoundHook = car -> Minecraft.getInstance().getSoundManager().play(new CarEngineSound(car));
        CarEntity.handbrakeHook = () -> Minecraft.getInstance().options.keyJump.isDown();

        hornKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.motorworks.horn", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, KEYS));

        cruiseKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.motorworks.cruise", InputConstants.Type.KEYBOARD, InputConstants.KEY_C, KEYS));

        screenKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.motorworks.screen", InputConstants.Type.KEYBOARD, InputConstants.KEY_N, KEYS));
        leftKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.motorworks.signal_left", InputConstants.Type.KEYBOARD, InputConstants.KEY_Z, KEYS));
        rightKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.motorworks.signal_right", InputConstants.Type.KEYBOARD, InputConstants.KEY_X, KEYS));
        hazardKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.motorworks.hazards", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, KEYS));
        lightsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.motorworks.headlights", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, KEYS));
        policeKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.motorworks.police_lights", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, KEYS));
        radioKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.motorworks.police_radio", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, KEYS));
        manualKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.motorworks.manual", InputConstants.Type.KEYBOARD, InputConstants.KEY_Y, KEYS));
        gearUpKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.motorworks.gear_up", InputConstants.Type.KEYBOARD, InputConstants.KEY_PERIOD, KEYS));
        gearDownKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.motorworks.gear_down", InputConstants.Type.KEYBOARD, InputConstants.KEY_COMMA, KEYS));
        PoliceRadioClient.register();
        MdtScreen.register();

        NetClient.onClient(com.motorworks.MotorRules.RULES_PACKET, (client, buf) -> {
            boolean smash = buf.readBoolean();
            client.execute(() -> CarEntity.smashAllowed = smash);
        });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.INIT.register((handler, client) -> CarEntity.smashAllowed = false);
        CarEntity.impactHook = (car, vx, vz, hit, landing) -> {
            net.minecraft.network.FriendlyByteBuf buf = Net.buf();
            buf.writeBoolean(landing);
            buf.writeFloat((float) vx);
            buf.writeFloat((float) vz);
            buf.writeFloat((float) hit);
            NetClient.toServer(Motorworks.IMPACT_PACKET, buf);
        };
        CarEntity.smashHook = (car, blocks) -> {
            net.minecraft.client.multiplayer.ClientLevel w = Minecraft.getInstance().level;
            net.minecraft.network.FriendlyByteBuf buf = Net.buf();
            buf.writeVarInt(blocks.size());
            for (net.minecraft.core.BlockPos p : blocks) {
                buf.writeBlockPos(p);
                if (w != null) {                                    // gone straight away here; the server confirms (or puts it back)
                    w.addDestroyBlockEffect(p, w.getBlockState(p));
                    w.setBlock(p, w.getFluidState(p).createLegacyBlock(), 19);
                }
            }
            NetClient.toServer(Motorworks.SMASH_PACKET, buf);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register(TyreMarks::render);

        // road map for navigation and the Road Surveyor overlay
        NetClient.onClient(com.motorworks.RoadNetwork.SYNC_PACKET, (client, buf) -> {
            java.util.Map<Integer, net.minecraft.core.BlockPos> nodes = new java.util.HashMap<>();
            java.util.List<long[]> edges = new java.util.ArrayList<>();
            int n = buf.readVarInt();
            for (int i = 0; i < n; i++) {
                int id = buf.readVarInt();
                nodes.put(id, buf.readBlockPos());
            }
            int e = buf.readVarInt();
            for (int i = 0; i < e; i++) {
                long k = buf.readLong();
                edges.add(new long[]{com.motorworks.RoadNetwork.edgeA(k), com.motorworks.RoadNetwork.edgeB(k)});
            }
            client.execute(() -> ClientRoads.apply(nodes, edges));
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(Headlights::render);
        LevelRenderEvents.COLLECT_SUBMITS.register(RoadRenderer::render);
        LevelRenderEvents.COLLECT_SUBMITS.register(FuelLineRenderer::render);
        LevelRenderEvents.COLLECT_SUBMITS.register(FirstPersonFuel::render);
        CarEntity.localFuelAnim = FirstPersonFuel::start;
        CarEntity.localDoorAnim = FirstPersonFuel::startDoor;
        com.motorworks.ToolItem.openCatalogue = () -> Minecraft.getInstance().gui.setScreen(new CatalogueScreen());
        com.motorworks.ToolItem.openPalette = hand -> Minecraft.getInstance().gui.setScreen(new PaletteScreen(hand));
        com.motorworks.ToolItem.openScanner = car -> Minecraft.getInstance().gui.setScreen(new ScannerScreen(car));
        com.motorworks.ToolItem.radarTrigger = RadarGun::trigger;
        com.motorworks.LicensePlateItem.openEditor = hand -> Minecraft.getInstance().gui.setScreen(new PlateScreen(hand));
        CarEntity.localDriverExit = (car, passenger) -> {
            if (passenger == Minecraft.getInstance().player) {
                net.minecraft.network.FriendlyByteBuf buf = Net.buf();
                buf.writeVarInt(car.getId());
                buf.writeDouble(car.getX());
                buf.writeDouble(car.getY());
                buf.writeDouble(car.getZ());
                buf.writeFloat(car.getYRot());
                NetClient.toServer(Motorworks.PARK_PACKET, buf);
            }
        };
        BlockDraw.register(Motorworks.FUEL_TANK_ENTITY, FuelRenderers.Tank::new);
        BlockDraw.register(com.motorworks.block.ModBlocks.LIFT_ENTITY, GarageRenderers.Lift::new);
        BlockDraw.register(com.motorworks.block.ModBlocks.TURNTABLE_ENTITY, GarageRenderers.Turntable::new);
        BlockDraw.register(com.motorworks.block.ModBlocks.GATE_ENTITY, GarageRenderers.Gate::new);
        BlockDraw.register(com.motorworks.block.ModBlocks.CHARGER_ENTITY, GarageRenderers.Charger::new);
        BlockDraw.register(Motorworks.GAS_PUMP_ENTITY, FuelRenderers.Pump::new);
        net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry.register(Motorworks.GASOLINE, new net.minecraft.client.renderer.block.FluidModel.Unbaked(
                new net.minecraft.client.resources.model.sprite.Material(Ids.of("block/gasoline_still"), true),
                new net.minecraft.client.resources.model.sprite.Material(Ids.of("block/gasoline_flow"), true), null, null));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (screenKey.consumeClick()) {
                if (client.player != null && client.player.getVehicle() instanceof CarEntity) {
                    client.gui.setScreen(new CarScreen());
                }
            }
            Navigator.tick(client);
            RadarGun.tick(client);
            Headlights.tick(client);
            CarAudio.tick(client);
            SatMap.tick(client);
            SirenSound.tickAll(client);
            tickSignalsAndPolice(client);
            TyreMarks.tick(client);
            Undergrowth.tick(client);
            tickGearbox(client);
            while (cruiseKey.consumeClick()) {
                if (client.player != null && client.player.getVehicle() instanceof CarEntity car
                        && car.getControllingPassenger() == client.player) {
                    boolean wasOn = car.isCruising();
                    if (car.toggleCruise()) {
                        client.gui.hud.setOverlayMessage(Component.literal(wasOn ? "Cruise control off"
                                : "Cruise control set to " + ClientPrefs.speed(car.getCruiseSpeed()) + " " + ClientPrefs.unit()), false);
                    } else {
                        client.gui.hud.setOverlayMessage(Component.literal("Cruise control needs forward speed"), false);
                    }
                }
            }
            while (hornKey.consumeClick()) {
                if (client.player != null && client.player.getVehicle() instanceof CarEntity car
                        && car.getControllingPassenger() == client.player) {
                    NetClient.toServer(Motorworks.HORN_PACKET, Net.buf());
                }
            }
        });

        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(Ids.of("speedometer"), ctx -> renderSpeedometer(ctx, ctx.deltaTracker()));

        com.motorworks.BlankCdItem.openBurner = hand -> Minecraft.getInstance().gui.setScreen(new BurnScreen(hand));
        com.motorworks.CdPlayerBlockEntity.clientTick = CarAudio::tickPlayer;
    }

    private static void renderSpeedometer(GuiGraphicsExtractor context, net.minecraft.client.DeltaTracker clock) {
        float tickDelta = clock.getGameTimeDeltaPartialTick(true);
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) {
            return;
        }
        Navigator.renderHud(context);
        RearCamera.renderHud(context);
        RadarGun.renderHud(context);
        if (!(client.player.getVehicle() instanceof CarEntity car) || car.getControllingPassenger() != client.player) {
            return;
        }

        int shownSpeed = ClientPrefs.speed(car.getMeasuredSpeed());
        float rpm = car.getRpm();
        int gear = car.getGear();

        int cx = context.guiWidth() / 2;
        int y = context.guiHeight() - 62;
        int barW = 90;
        int x0 = cx - barW / 2;

        // tachometer: green, amber, red line
        context.fill(x0 - 1, y + 11, x0 + barW + 1, y + 16, 0xA0000000);
        int fill = Math.round(barW * rpm);
        int color = rpm < 0.7f ? 0xFF55FF55 : rpm < 0.9f ? 0xFFFFD040 : 0xFFFF5555;
        context.fill(x0, y + 12, x0 + fill, y + 15, color);

        String gearText = (gear < 0 ? "R" : gear == 0 ? "N" : Integer.toString(gear)) + (car.manual ? "M" : "");
        if (car.getCondition() < 60f) {                     // engine warning: amber, then red
            float c = car.getCondition();
            boolean blinkOn = c >= 25f || ((client.level.getGameTime() / 8) & 1) == 0;
            context.centeredText(client.font, Component.literal(c <= 0f ? "BROKEN DOWN" : "CHECK ENGINE " + Math.round(c) + "%"),
                    cx, y - 33, c < 25f ? (blinkOn ? 0xFFFF5555 : 0xFF992222) : 0xFFFFD040);
        }
        context.centeredText(client.font, Component.literal(shownSpeed + " " + ClientPrefs.unit()), cx, y, 0xFFFFFFFF);
        // indicator arrows either side of the speed, flashing with the lamps
        int sig = car.getSignal();
        boolean on = client.level != null && ((client.level.getGameTime() / 8) & 1) == 0;
        if (on && (sig == CarEntity.SIGNAL_LEFT || sig == CarEntity.SIGNAL_HAZARD)) {
            context.centeredText(client.font, Component.literal("<<"), cx - 40, y, 0xFF55FF55);
        }
        if (on && (sig == CarEntity.SIGNAL_RIGHT || sig == CarEntity.SIGNAL_HAZARD)) {
            context.centeredText(client.font, Component.literal(">>"), cx + 40, y, 0xFF55FF55);
        }
        if (car.getCarType() == CarType.POLICE && car.getPoliceMode() > 0) {
            boolean red = ((client.level.getGameTime() / 5) & 1) == 0;
            context.centeredText(client.font, Component.literal(car.getPoliceMode() == 2 ? "SIREN" : "LIGHTS"),
                    cx + 62, y + 9, red ? 0xFFFF5555 : 0xFF5599FF);
        }
        context.text(client.font, Component.literal(gearText), x0 + barW + 5, y + 9, 0xFFFFD040);
        if (!car.getCarType().sail) {
            // fuel gauge: a short bar left of the tacho, with E/F marks; flashes when low
            double fuelFrac = car.getFuel() / car.fuelCapacity();
            int fx0 = x0 - 34, fw = 26;
            boolean low = fuelFrac < 0.15;
            boolean flash = low && client.level != null && ((client.level.getGameTime() / 10) & 1) == 0;
            context.fill(fx0 - 1, y + 11, fx0 + fw + 1, y + 16, 0xA0000000);
            context.fill(fx0, y + 12, fx0 + (int) Math.round(fw * fuelFrac), y + 15, low ? (flash ? 0xFFFF5555 : 0xFF992222) : 0xFFE8A33C);
            context.text(client.font, Component.literal("E"), fx0 - 8, y + 9, low ? 0xFFFF5555 : 0xFFAAAAAA);
            if (fuelFrac <= 0.0) {
                context.centeredText(client.font, Component.literal(car.isElectric() ? "BATTERY FLAT" : "OUT OF GAS"), cx, y - 22, flash ? 0xFFFF5555 : 0xFFFFAA00);
            } else if (low) {
                context.centeredText(client.font, Component.literal(car.isElectric() ? "LOW BATTERY" : "LOW FUEL"), cx, y - 22, flash ? 0xFFFF5555 : 0xFFFFAA00);
            }
        }
        if (Headlights.on(car) && Headlights.lamps(car.getCarType()) != null) {     // a little lamp: green dipped, blue on high beam
            int lx = x0 + barW + 16, ly = y + 9, lc = car.getLights() == 2 ? 0xFF4C8DFF : 0xFF58D66A, tilt = car.getLights() == 2 ? 0 : 1;
            context.fill(lx + 6, ly, lx + 9, ly + 7, lc);
            context.fill(lx + 9, ly + 1, lx + 10, ly + 6, lc);
            for (int i = 0; i < 3; i++) {
                context.fill(lx, ly + i * 3 + tilt - 1 + tilt, lx + 3, ly + i * 3 + tilt + tilt, lc);
                context.fill(lx + 3, ly + i * 3 + tilt - 1, lx + 5, ly + i * 3 + tilt, lc);
            }
        }
        if (car.isCruising()) {
            context.centeredText(client.font, Component.literal("CRUISE " + ClientPrefs.speed(car.getCruiseSpeed()) + " " + ClientPrefs.unit()), cx, y - 11, 0xFF55FF55);
        }
        Component help = Component.literal("WASD drive  Space brake  ").append(cruiseKey.getTranslatedKeyMessage())
                .append(Component.literal(" cruise  ")).append(hornKey.getTranslatedKeyMessage()).append(Component.literal(" horn  "))
                .append(leftKey.getTranslatedKeyMessage()).append(Component.literal("/")).append(rightKey.getTranslatedKeyMessage())
                .append(Component.literal(" signal  ")).append(hazardKey.getTranslatedKeyMessage()).append(Component.literal(" hazards  "))
                .append(lightsKey.getTranslatedKeyMessage()).append(Component.literal(" lights"));
        if (car.getCarType() == CarType.POLICE) {
            help = help.copy().append(Component.literal("  ")).append(policeKey.getTranslatedKeyMessage()).append(Component.literal(" lights  "))
                    .append(radioKey.getTranslatedKeyMessage()).append(Component.literal(" radio"));
        }
        if (helpTicks < 20 * 30 && ClientPrefs.Pref.HELP.on()) {                  // the controls line goes away once you've been driving a little while
            helpTicks++;
            context.centeredText(client.font, help, cx, y + 19, 0xFFAAAAAA);
        }
    }
}
