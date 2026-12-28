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
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class MotorworksClient implements ClientModInitializer {
    private static KeyBinding hornKey;
    private static KeyBinding cruiseKey;
    private static KeyBinding screenKey;
    private static KeyBinding leftKey, rightKey, hazardKey, lightsKey, policeKey, radioKey, manualKey, gearUpKey, gearDownKey;
    private static boolean lastBlink;
    private static int helpTicks;

    /** Indicator and police keys, and the tick-tock of the indicators for whoever's in the car. */
    private static void tickSignalsAndPolice(MinecraftClient client) {
        CarEntity car = client.player != null && client.player.getVehicle() instanceof CarEntity c ? c : null;
        boolean driver = car != null && car.getControllingPassenger() == client.player;
        while (leftKey.wasPressed()) {
            if (driver) {
                sendSetting(3, CarEntity.SIGNAL_LEFT);
            }
        }
        while (rightKey.wasPressed()) {
            if (driver) {
                sendSetting(3, CarEntity.SIGNAL_RIGHT);
            }
        }
        while (lightsKey.wasPressed()) {
            if (driver && Headlights.lamps(car.getCarType()) != null) {
                int next = (car.getLights() + 1) % 4;
                sendSetting(7, next);
                client.inGameHud.setOverlayMessage(Text.literal("Headlights: " + Headlights.MODES[next]), false);
                client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.ui(net.minecraft.sound.SoundEvents.BLOCK_LEVER_CLICK, 1.4f, 0.4f));
            }
        }
        while (hazardKey.wasPressed()) {
            if (driver) {
                sendSetting(3, CarEntity.SIGNAL_HAZARD);
            }
        }
        while (policeKey.wasPressed()) {
            if (driver && car.getCarType() == CarType.POLICE) {
                int next = (car.getPoliceMode() + 1) % 3;
                sendSetting(4, next);
                client.inGameHud.setOverlayMessage(Text.literal(new String[]{"Lights off", "Lights on", "Lights and siren"}[next]), false);
            }
        }
        while (radioKey.wasPressed()) {
            if (car != null && car.getCarType() == CarType.POLICE) {
                client.setScreen(car.getLaptop().isEmpty() ? CarScreen.openPolice() : new MdtScreen());
            }
        }
        // the relay clicking in time with the indicators
        boolean blink = client.world != null && ((client.world.getTime() / 8) & 1) == 0;
        if (car != null && car.getSignal() != CarEntity.SIGNAL_OFF && blink != lastBlink) {
            client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.ui(
                    net.minecraft.sound.SoundEvents.BLOCK_LEVER_CLICK, blink ? 1.9f : 1.6f, 0.25f));
        }
        lastBlink = blink;
    }

    private static void tickGearbox(MinecraftClient client) {
        CarEntity car = client.player != null && client.player.getVehicle() instanceof CarEntity c
                && c.getControllingPassenger() == client.player && !c.getCarType().isBoat() ? c : null;
        while (manualKey.wasPressed()) {
            if (car != null) {
                boolean on = car.toggleManual();
                client.inGameHud.setOverlayMessage(on ? Text.literal("Manual gearbox: ").append(gearUpKey.getBoundKeyLocalizedText())
                        .append(Text.literal(" up, ")).append(gearDownKey.getBoundKeyLocalizedText()).append(Text.literal(" down"))
                        : Text.literal("Automatic gearbox"), false);
            }
        }
        while (gearUpKey.wasPressed()) {
            if (car != null && car.manual) {
                car.shift(1);
            }
        }
        while (gearDownKey.wasPressed()) {
            if (car != null && car.manual) {
                car.shift(-1);
            }
        }
    }

    static final KeyBinding.Category KEYS = KeyBinding.Category.create(com.motorworks.mc.Ids.of("motorworks"));

    private static void sendSetting(int id, int value) {
        net.minecraft.network.PacketByteBuf buf = Net.buf();
        buf.writeVarInt(id);
        buf.writeVarInt(value);
        NetClient.toServer(Motorworks.CAR_SETTING_PACKET, buf);
    }

    @Override
    public void onInitializeClient() {
        BlockMeshes.register();
        for (CarType type : CarType.values()) {
            EntityRendererRegistry.register(type.entityType, context -> new CarRenderer(context, type));
        }
        for (com.motorworks.TrailerType tt : com.motorworks.TrailerType.values()) {
            EntityRendererRegistry.register(tt.entityType, TrailerRenderer::new);
        }

        net.minecraft.client.render.item.tint.TintSourceTypes.ID_MAPPER.put(com.motorworks.mc.Ids.of("paint"), PaintTint.CODEC);
        net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry.register(ctx -> new CarPreview.Renderer(ctx.vertexConsumers()));

        CarEntity.shakeHook = ClientPrefs.Pref.SHAKE::on;
        CarEntity.engineSoundHook = car -> MinecraftClient.getInstance().getSoundManager().play(new CarEngineSound(car));
        CarEntity.handbrakeHook = () -> MinecraftClient.getInstance().options.jumpKey.isPressed();

        hornKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.horn", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, KEYS));

        cruiseKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.cruise", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, KEYS));

        screenKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.screen", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, KEYS));
        leftKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.signal_left", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Z, KEYS));
        rightKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.signal_right", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, KEYS));
        hazardKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.hazards", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, KEYS));
        lightsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.headlights", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, KEYS));
        policeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.police_lights", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, KEYS));
        radioKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.police_radio", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, KEYS));
        manualKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.manual", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Y, KEYS));
        gearUpKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.gear_up", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_PERIOD, KEYS));
        gearDownKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.gear_down", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_COMMA, KEYS));
        PoliceRadioClient.register();
        MdtScreen.register();

        NetClient.onClient(com.motorworks.MotorRules.RULES_PACKET, (client, buf) -> {
            boolean smash = buf.readBoolean();
            client.execute(() -> CarEntity.smashAllowed = smash);
        });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.INIT.register((handler, client) -> CarEntity.smashAllowed = false);
        CarEntity.impactHook = (car, vx, vz, hit, landing) -> {
            net.minecraft.network.PacketByteBuf buf = Net.buf();
            buf.writeBoolean(landing);
            buf.writeFloat((float) vx);
            buf.writeFloat((float) vz);
            buf.writeFloat((float) hit);
            NetClient.toServer(Motorworks.IMPACT_PACKET, buf);
        };
        CarEntity.smashHook = (car, blocks) -> {
            net.minecraft.client.world.ClientWorld w = MinecraftClient.getInstance().world;
            net.minecraft.network.PacketByteBuf buf = Net.buf();
            buf.writeVarInt(blocks.size());
            for (net.minecraft.util.math.BlockPos p : blocks) {
                buf.writeBlockPos(p);
                if (w != null) {                                    // gone straight away here; the server confirms (or puts it back)
                    w.addBlockBreakParticles(p, w.getBlockState(p));
                    w.setBlockState(p, w.getFluidState(p).getBlockState(), 19);
                }
            }
            NetClient.toServer(Motorworks.SMASH_PACKET, buf);
        };
        WorldRenderEvents.AFTER_ENTITIES.register(TyreMarks::render);

        // road map for navigation and the Road Surveyor overlay
        NetClient.onClient(com.motorworks.RoadNetwork.SYNC_PACKET, (client, buf) -> {
            java.util.Map<Integer, net.minecraft.util.math.BlockPos> nodes = new java.util.HashMap<>();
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
        WorldRenderEvents.END_MAIN.register(Headlights::render);
        WorldRenderEvents.END_MAIN.register(RoadRenderer::render);
        WorldRenderEvents.END_MAIN.register(FuelLineRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(FirstPersonFuel::render);
        CarEntity.localFuelAnim = FirstPersonFuel::start;
        CarEntity.localDoorAnim = FirstPersonFuel::startDoor;
        com.motorworks.ToolItem.openCatalogue = () -> MinecraftClient.getInstance().setScreen(new CatalogueScreen());
        com.motorworks.ToolItem.openPalette = hand -> MinecraftClient.getInstance().setScreen(new PaletteScreen(hand));
        com.motorworks.ToolItem.openScanner = car -> MinecraftClient.getInstance().setScreen(new ScannerScreen(car));
        com.motorworks.ToolItem.radarTrigger = RadarGun::trigger;
        com.motorworks.LicensePlateItem.openEditor = hand -> MinecraftClient.getInstance().setScreen(new PlateScreen(hand));
        CarEntity.localDriverExit = (car, passenger) -> {
            if (passenger == MinecraftClient.getInstance().player) {
                net.minecraft.network.PacketByteBuf buf = Net.buf();
                buf.writeVarInt(car.getId());
                buf.writeDouble(car.getX());
                buf.writeDouble(car.getY());
                buf.writeDouble(car.getZ());
                buf.writeFloat(car.getYaw());
                NetClient.toServer(Motorworks.PARK_PACKET, buf);
            }
        };
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(Motorworks.FUEL_TANK_ENTITY, FuelRenderers.Tank::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(com.motorworks.block.ModBlocks.LIFT_ENTITY, GarageRenderers.Lift::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(com.motorworks.block.ModBlocks.TURNTABLE_ENTITY, GarageRenderers.Turntable::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(com.motorworks.block.ModBlocks.GATE_ENTITY, GarageRenderers.Gate::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(com.motorworks.block.ModBlocks.CHARGER_ENTITY, GarageRenderers.Charger::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlock(
                net.minecraft.registry.Registries.BLOCK.get(Ids.of("road_sign")), net.minecraft.client.render.BlockRenderLayer.CUTOUT);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(Motorworks.GAS_PUMP_ENTITY, FuelRenderers.Pump::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlock(Motorworks.GAS_PUMP_BLOCK,
                net.minecraft.client.render.BlockRenderLayer.TRANSLUCENT);   // the fuel window is real glass
        net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlocks(net.minecraft.client.render.BlockRenderLayer.CUTOUT,
                Motorworks.FOSSIL_FUEL_ORE, Motorworks.DEEPSLATE_FOSSIL_FUEL_ORE, Motorworks.FUEL_HATCH_BLOCK);
        net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry.INSTANCE.register(Motorworks.GASOLINE, Motorworks.FLOWING_GASOLINE,
                new net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler(
                        Ids.of("block/gasoline_still"),
                        Ids.of("block/gasoline_flow")));
        net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putFluids(net.minecraft.client.render.BlockRenderLayer.TRANSLUCENT,
                Motorworks.GASOLINE, Motorworks.FLOWING_GASOLINE);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (screenKey.wasPressed()) {
                if (client.player != null && client.player.getVehicle() instanceof CarEntity) {
                    client.setScreen(new CarScreen());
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
            while (cruiseKey.wasPressed()) {
                if (client.player != null && client.player.getVehicle() instanceof CarEntity car
                        && car.getControllingPassenger() == client.player) {
                    boolean wasOn = car.isCruising();
                    if (car.toggleCruise()) {
                        client.inGameHud.setOverlayMessage(Text.literal(wasOn ? "Cruise control off"
                                : "Cruise control set to " + ClientPrefs.speed(car.getCruiseSpeed()) + " " + ClientPrefs.unit()), false);
                    } else {
                        client.inGameHud.setOverlayMessage(Text.literal("Cruise control needs forward speed"), false);
                    }
                }
            }
            while (hornKey.wasPressed()) {
                if (client.player != null && client.player.getVehicle() instanceof CarEntity car
                        && car.getControllingPassenger() == client.player) {
                    NetClient.toServer(Motorworks.HORN_PACKET, Net.buf());
                }
            }
        });

        HudRenderCallback.EVENT.register(MotorworksClient::renderSpeedometer);

        com.motorworks.BlankCdItem.openBurner = hand -> MinecraftClient.getInstance().setScreen(new BurnScreen(hand));
        com.motorworks.CdPlayerBlockEntity.clientTick = CarAudio::tickPlayer;
        WorldRenderEvents.END_MAIN.register(context -> {
            if (context.consumers() instanceof net.minecraft.client.render.VertexConsumerProvider.Immediate drawn) {
                drawn.draw();
            }
        });
    }

    private static void renderSpeedometer(DrawContext context, net.minecraft.client.render.RenderTickCounter clock) {
        float tickDelta = clock.getTickProgress(true);
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) {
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

        int cx = context.getScaledWindowWidth() / 2;
        int y = context.getScaledWindowHeight() - 62;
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
            boolean blinkOn = c >= 25f || ((client.world.getTime() / 8) & 1) == 0;
            context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(c <= 0f ? "BROKEN DOWN" : "CHECK ENGINE " + Math.round(c) + "%"),
                    cx, y - 33, c < 25f ? (blinkOn ? 0xFFFF5555 : 0xFF992222) : 0xFFFFD040);
        }
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(shownSpeed + " " + ClientPrefs.unit()), cx, y, 0xFFFFFFFF);
        // indicator arrows either side of the speed, flashing with the lamps
        int sig = car.getSignal();
        boolean on = client.world != null && ((client.world.getTime() / 8) & 1) == 0;
        if (on && (sig == CarEntity.SIGNAL_LEFT || sig == CarEntity.SIGNAL_HAZARD)) {
            context.drawCenteredTextWithShadow(client.textRenderer, Text.literal("<<"), cx - 40, y, 0xFF55FF55);
        }
        if (on && (sig == CarEntity.SIGNAL_RIGHT || sig == CarEntity.SIGNAL_HAZARD)) {
            context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(">>"), cx + 40, y, 0xFF55FF55);
        }
        if (car.getCarType() == CarType.POLICE && car.getPoliceMode() > 0) {
            boolean red = ((client.world.getTime() / 5) & 1) == 0;
            context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(car.getPoliceMode() == 2 ? "SIREN" : "LIGHTS"),
                    cx + 62, y + 9, red ? 0xFFFF5555 : 0xFF5599FF);
        }
        context.drawTextWithShadow(client.textRenderer, Text.literal(gearText), x0 + barW + 5, y + 9, 0xFFFFD040);
        if (!car.getCarType().sail) {
            // fuel gauge: a short bar left of the tacho, with E/F marks; flashes when low
            double fuelFrac = car.getFuel() / car.fuelCapacity();
            int fx0 = x0 - 34, fw = 26;
            boolean low = fuelFrac < 0.15;
            boolean flash = low && client.world != null && ((client.world.getTime() / 10) & 1) == 0;
            context.fill(fx0 - 1, y + 11, fx0 + fw + 1, y + 16, 0xA0000000);
            context.fill(fx0, y + 12, fx0 + (int) Math.round(fw * fuelFrac), y + 15, low ? (flash ? 0xFFFF5555 : 0xFF992222) : 0xFFE8A33C);
            context.drawTextWithShadow(client.textRenderer, Text.literal("E"), fx0 - 8, y + 9, low ? 0xFFFF5555 : 0xFFAAAAAA);
            if (fuelFrac <= 0.0) {
                context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(car.isElectric() ? "BATTERY FLAT" : "OUT OF GAS"), cx, y - 22, flash ? 0xFFFF5555 : 0xFFFFAA00);
            } else if (low) {
                context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(car.isElectric() ? "LOW BATTERY" : "LOW FUEL"), cx, y - 22, flash ? 0xFFFF5555 : 0xFFFFAA00);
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
            context.drawCenteredTextWithShadow(client.textRenderer, Text.literal("CRUISE " + ClientPrefs.speed(car.getCruiseSpeed()) + " " + ClientPrefs.unit()), cx, y - 11, 0xFF55FF55);
        }
        Text help = Text.literal("WASD drive  Space brake  ").append(cruiseKey.getBoundKeyLocalizedText())
                .append(Text.literal(" cruise  ")).append(hornKey.getBoundKeyLocalizedText()).append(Text.literal(" horn  "))
                .append(leftKey.getBoundKeyLocalizedText()).append(Text.literal("/")).append(rightKey.getBoundKeyLocalizedText())
                .append(Text.literal(" signal  ")).append(hazardKey.getBoundKeyLocalizedText()).append(Text.literal(" hazards  "))
                .append(lightsKey.getBoundKeyLocalizedText()).append(Text.literal(" lights"));
        if (car.getCarType() == CarType.POLICE) {
            help = help.copy().append(Text.literal("  ")).append(policeKey.getBoundKeyLocalizedText()).append(Text.literal(" lights  "))
                    .append(radioKey.getBoundKeyLocalizedText()).append(Text.literal(" radio"));
        }
        if (helpTicks < 20 * 30 && ClientPrefs.Pref.HELP.on()) {                  // the controls line goes away once you've been driving a little while
            helpTicks++;
            context.drawCenteredTextWithShadow(client.textRenderer, help, cx, y + 19, 0xFFAAAAAA);
        }
    }
}
