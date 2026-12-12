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

    @Override
    public void onInitializeClient() {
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

        // Inventory icons: layer 0 is the paint mask, tinted with the car's colour.
        for (CarType type : CarType.values()) {
            if (type.isPaintable()) {
                ColorProviderRegistry.ITEM.register(
                        (stack, tintIndex) -> tintIndex == 0 ? Palette.rgb(CarItem.colorOf(stack)) : 0xFFFFFF,
                        type.item);
            }
        }

        CarEntity.engineSoundHook = car -> MinecraftClient.getInstance().getSoundManager().play(new CarEngineSound(car));
        CarEntity.handbrakeHook = () -> MinecraftClient.getInstance().options.jumpKey.isPressed();

        hornKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.horn", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.motorworks"));

        cruiseKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.cruise", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.motorworks"));

        screenKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.motorworks.screen", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.categories.motorworks"));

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
        WorldRenderEvents.AFTER_TRANSLUCENT.register(RoadRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (screenKey.wasPressed()) {
                if (client.player != null && client.player.getVehicle() instanceof CarEntity) {
                    client.setScreen(new CarScreen());
                }
            }
            Navigator.tick(client);
            CarAudio.tick(client);
            SatMap.tick(client);
            while (cruiseKey.wasPressed()) {
                if (client.player != null && client.player.getVehicle() instanceof CarEntity car
                        && car.getControllingPassenger() == client.player) {
                    boolean wasOn = car.isCruising();
                    if (car.toggleCruise()) {
                        client.inGameHud.setOverlayMessage(Text.literal(wasOn ? "Cruise control off"
                                : "Cruise control set to " + Math.round(car.getCruiseSpeed() * 20.0 * 3.6) + " km/h"), false);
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
        if (!(client.player.getVehicle() instanceof CarEntity car) || car.getControllingPassenger() != client.player) {
            return;
        }

        double speed = Math.abs(car.getMeasuredSpeed());
        int kmh = (int) Math.round(speed * 20.0 * 3.6);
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

        String gearText = gear < 0 ? "R" : gear == 0 ? "N" : Integer.toString(gear);
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(kmh + " km/h"), cx, y, 0xFFFFFF);
        context.drawTextWithShadow(client.textRenderer, Text.literal(gearText), x0 + barW + 5, y + 9, 0xFFD040);
        if (car.isCruising()) {
            int setKmh = (int) Math.round(car.getCruiseSpeed() * 20.0 * 3.6);
            context.drawCenteredTextWithShadow(client.textRenderer, Text.literal("CRUISE " + setKmh + " km/h"), cx, y - 11, 0x55FF55);
        }
        context.drawCenteredTextWithShadow(client.textRenderer,
                Text.literal("W/S drive  A/D steer  Space handbrake  ").append(cruiseKey.getBoundKeyLocalizedText())
                        .append(Text.literal(" cruise  ")).append(hornKey.getBoundKeyLocalizedText()).append(Text.literal(" horn")),
                cx, y + 19, 0xAAAAAA);
    }
}
