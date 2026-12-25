package com.motorworks.client;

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
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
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
                client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(net.minecraft.sound.SoundEvents.BLOCK_LEVER_CLICK, 1.4f, 0.4f));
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
            client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(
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

    private static void sendSetting(int id, int value) {
        net.minecraft.network.PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(id);
        buf.writeVarInt(value);
        ClientPlayNetworking.send(Motorworks.CAR_SETTING_PACKET, buf);
    }

    @Override
    public void onInitializeClient() {
        BlockMeshes.register();
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("minedevice")) {
            try {
                com.sammy.minedevice.client.phone.MotorworksPhoneApp.install();
            } catch (Throwable t) {
                com.motorworks.Motorworks.LOGGER.warn("Motorworks: couldn't add the MineDevice phone app ({})", t.toString());
            }
        }
        for (CarType type : CarType.values()) {
            EntityRendererRegistry.register(type.entityType, context -> new CarRenderer(context, type));
        }
        for (com.motorworks.TrailerType tt : com.motorworks.TrailerType.values()) {
            EntityRendererRegistry.register(tt.entityType, TrailerRenderer::new);
        }

        // Inventory icons: layer 0 is the paint mask, tinted with the car's colour.
        for (CarType type : CarType.values()) {
            if (type.isPaintable()) {
                ColorProviderRegistry.ITEM.register(
                        (stack, tintIndex) -> tintIndex == 0 ? Palette.rgb(CarItem.colorOf(stack)) : 0xFFFFFF,
                        type.item);
            }
        }

        for (com.motorworks.TrailerType tt : com.motorworks.TrailerType.values()) {
            ColorProviderRegistry.ITEM.register((stack, tintIndex) -> tintIndex != 0 ? 0xFFFFFF
                    : Palette.rgb(stack.getNbt() != null && stack.getNbt().contains("Color") ? Palette.clamp(stack.getNbt().getInt("Color")) : tt.defaultColor), tt.item);
        }

        CarEntity.shakeHook = ClientPrefs.Pref.SHAKE::on;
        CarEntity.engineSoundHook = car -> MinecraftClient.getInstance().getSoundManager().play(new CarEngineSound(car));
        CarEntity.handbrakeHook = () -> MinecraftClient.getInstance().options.jumpKey.isPressed();

        hornKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.horn", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.motorworks"));

        cruiseKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.cruise", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.motorworks"));

        screenKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.screen", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.categories.motorworks"));
        leftKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.signal_left", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.motorworks"));
        rightKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.signal_right", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.motorworks"));
        hazardKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.hazards", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.motorworks"));
        lightsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.headlights", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.motorworks"));
        policeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.police_lights", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.motorworks"));
        radioKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.police_radio", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.motorworks"));
        manualKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.manual", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Y, "key.categories.motorworks"));
        gearUpKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.gear_up", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_PERIOD, "key.categories.motorworks"));
        gearDownKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.gear_down", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_COMMA, "key.categories.motorworks"));
        PoliceRadioClient.register();
        MdtScreen.register();

        ClientPlayNetworking.registerGlobalReceiver(com.motorworks.MotorRules.RULES_PACKET, (client, handler, buf, responseSender) -> {
            boolean smash = buf.readBoolean();
            client.execute(() -> CarEntity.smashAllowed = smash);
        });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.INIT.register((handler, client) -> CarEntity.smashAllowed = false);
        CarEntity.impactHook = (car, vx, vz, hit, landing) -> {
            net.minecraft.network.PacketByteBuf buf = PacketByteBufs.create();
            buf.writeBoolean(landing);
            buf.writeFloat((float) vx);
            buf.writeFloat((float) vz);
            buf.writeFloat((float) hit);
            ClientPlayNetworking.send(Motorworks.IMPACT_PACKET, buf);
        };
        CarEntity.smashHook = (car, blocks) -> {
            net.minecraft.client.world.ClientWorld w = MinecraftClient.getInstance().world;
            net.minecraft.network.PacketByteBuf buf = PacketByteBufs.create();
            buf.writeVarInt(blocks.size());
            for (net.minecraft.util.math.BlockPos p : blocks) {
                buf.writeBlockPos(p);
                if (w != null) {                                    // gone straight away here; the server confirms (or puts it back)
                    w.addBlockBreakParticles(p, w.getBlockState(p));
                    w.setBlockState(p, w.getFluidState(p).getBlockState(), 19);
                }
            }
            ClientPlayNetworking.send(Motorworks.SMASH_PACKET, buf);
        };
        WorldRenderEvents.AFTER_ENTITIES.register(TyreMarks::render);

        // road map for navigation and the Road Surveyor overlay
        ClientPlayNetworking.registerGlobalReceiver(com.motorworks.RoadNetwork.SYNC_PACKET, (client, handler, buf, responseSender) -> {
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
        WorldRenderEvents.AFTER_TRANSLUCENT.register(Headlights::render);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(RoadRenderer::render);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(FuelLineRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(FirstPersonFuel::render);
        CarEntity.localFuelAnim = FirstPersonFuel::start;
        CarEntity.localDoorAnim = FirstPersonFuel::startDoor;
        com.motorworks.ToolItem.openCatalogue = () -> MinecraftClient.getInstance().setScreen(new CatalogueScreen());
        com.motorworks.ToolItem.openPalette = hand -> MinecraftClient.getInstance().setScreen(new PaletteScreen(hand));
        com.motorworks.ToolItem.openScanner = car -> MinecraftClient.getInstance().setScreen(new ScannerScreen(car));
        com.motorworks.ToolItem.radarTrigger = RadarGun::trigger;
        for (com.motorworks.ToolItem tool : Motorworks.TOOLS) {
            if (tool.kind == com.motorworks.ToolItem.Kind.SPRAY_GUN) {
                ColorProviderRegistry.ITEM.register((stack, layer) -> layer == 0 ? Palette.rgb(com.motorworks.ToolItem.color(stack)) : 0xFFFFFF, tool);
            }
        }
        com.motorworks.LicensePlateItem.openEditor = hand -> MinecraftClient.getInstance().setScreen(new PlateScreen(hand));
        CarEntity.localDriverExit = (car, passenger) -> {
            if (passenger == MinecraftClient.getInstance().player) {
                net.minecraft.network.PacketByteBuf buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
                buf.writeVarInt(car.getId());
                buf.writeDouble(car.getX());
                buf.writeDouble(car.getY());
                buf.writeDouble(car.getZ());
                buf.writeFloat(car.getYaw());
                net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(Motorworks.PARK_PACKET, buf);
            }
        };
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(Motorworks.FUEL_TANK_ENTITY, FuelRenderers.Tank::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(com.motorworks.block.ModBlocks.LIFT_ENTITY, GarageRenderers.Lift::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(com.motorworks.block.ModBlocks.TURNTABLE_ENTITY, GarageRenderers.Turntable::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(com.motorworks.block.ModBlocks.GATE_ENTITY, GarageRenderers.Gate::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(com.motorworks.block.ModBlocks.CHARGER_ENTITY, GarageRenderers.Charger::new);
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(
                net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier(Motorworks.MOD_ID, "road_sign")), net.minecraft.client.render.RenderLayer.getCutout());
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(Motorworks.GAS_PUMP_ENTITY, FuelRenderers.Pump::new);
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(Motorworks.GAS_PUMP_BLOCK,
                net.minecraft.client.render.RenderLayer.getTranslucent());   // the fuel window is real glass
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlocks(net.minecraft.client.render.RenderLayer.getCutout(),
                Motorworks.FOSSIL_FUEL_ORE, Motorworks.DEEPSLATE_FOSSIL_FUEL_ORE, Motorworks.FUEL_HATCH_BLOCK);
        net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry.INSTANCE.register(Motorworks.GASOLINE, Motorworks.FLOWING_GASOLINE,
                new net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler(
                        new net.minecraft.util.Identifier(Motorworks.MOD_ID, "block/gasoline_still"),
                        new net.minecraft.util.Identifier(Motorworks.MOD_ID, "block/gasoline_flow")));
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putFluids(net.minecraft.client.render.RenderLayer.getTranslucent(),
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
                    ClientPlayNetworking.send(Motorworks.HORN_PACKET, PacketByteBufs.create());
                }
            }
        });

        HudRenderCallback.EVENT.register(MotorworksClient::renderSpeedometer);

        // Car glass is drawn after every entity, so riders sitting behind the windows stay visible in third person.
        Gfx.deferGlassToWorldEnd = true;
        com.motorworks.BlankCdItem.openBurner = hand -> MinecraftClient.getInstance().setScreen(new BurnScreen(hand));
        com.motorworks.CdPlayerBlockEntity.clientTick = CarAudio::tickPlayer;
        WorldRenderEvents.START.register(context -> Gfx.clearQueuedGlass());
        WorldRenderEvents.AFTER_ENTITIES.register(context -> Gfx.flushQueuedGlass(context.consumers()));
    }

    private static void renderSpeedometer(DrawContext context, float tickDelta) {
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
                    cx, y - 33, c < 25f ? (blinkOn ? 0xFF5555 : 0x992222) : 0xFFD040);
        }
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(shownSpeed + " " + ClientPrefs.unit()), cx, y, 0xFFFFFF);
        // indicator arrows either side of the speed, flashing with the lamps
        int sig = car.getSignal();
        boolean on = client.world != null && ((client.world.getTime() / 8) & 1) == 0;
        if (on && (sig == CarEntity.SIGNAL_LEFT || sig == CarEntity.SIGNAL_HAZARD)) {
            context.drawCenteredTextWithShadow(client.textRenderer, Text.literal("<<"), cx - 40, y, 0x55FF55);
        }
        if (on && (sig == CarEntity.SIGNAL_RIGHT || sig == CarEntity.SIGNAL_HAZARD)) {
            context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(">>"), cx + 40, y, 0x55FF55);
        }
        if (car.getCarType() == CarType.POLICE && car.getPoliceMode() > 0) {
            boolean red = ((client.world.getTime() / 5) & 1) == 0;
            context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(car.getPoliceMode() == 2 ? "SIREN" : "LIGHTS"),
                    cx + 62, y + 9, red ? 0xFF5555 : 0x5599FF);
        }
        context.drawTextWithShadow(client.textRenderer, Text.literal(gearText), x0 + barW + 5, y + 9, 0xFFD040);
        if (!car.getCarType().sail) {
            // fuel gauge: a short bar left of the tacho, with E/F marks; flashes when low
            double fuelFrac = car.getFuel() / car.fuelCapacity();
            int fx0 = x0 - 34, fw = 26;
            boolean low = fuelFrac < 0.15;
            boolean flash = low && client.world != null && ((client.world.getTime() / 10) & 1) == 0;
            context.fill(fx0 - 1, y + 11, fx0 + fw + 1, y + 16, 0xA0000000);
            context.fill(fx0, y + 12, fx0 + (int) Math.round(fw * fuelFrac), y + 15, low ? (flash ? 0xFFFF5555 : 0xFF992222) : 0xFFE8A33C);
            context.drawTextWithShadow(client.textRenderer, Text.literal("E"), fx0 - 8, y + 9, low ? 0xFF5555 : 0xAAAAAA);
            if (fuelFrac <= 0.0) {
                context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(car.isElectric() ? "BATTERY FLAT" : "OUT OF GAS"), cx, y - 22, flash ? 0xFF5555 : 0xFFAA00);
            } else if (low) {
                context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(car.isElectric() ? "LOW BATTERY" : "LOW FUEL"), cx, y - 22, flash ? 0xFF5555 : 0xFFAA00);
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
            context.drawCenteredTextWithShadow(client.textRenderer, Text.literal("CRUISE " + ClientPrefs.speed(car.getCruiseSpeed()) + " " + ClientPrefs.unit()), cx, y - 11, 0x55FF55);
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
            context.drawCenteredTextWithShadow(client.textRenderer, help, cx, y + 19, 0xAAAAAA);
        }
    }
}
