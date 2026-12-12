package com.motorworks;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Motorworks implements ModInitializer {
    public static final String MOD_ID = "motorworks";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final Identifier HORN_PACKET = new Identifier(MOD_ID, "horn");
    /** Touchscreen setting from the driver: (setting id, value). 0 = neon on/off. */
    public static final Identifier CAR_SETTING_PACKET = new Identifier(MOD_ID, "car_setting");
    public static final java.util.List<UpgradeKitItem> KITS = new java.util.ArrayList<>();
    public static Item ROAD_SURVEYOR;

    @Override
    public void onInitialize() {
        ModSounds.register();
        ImportedCars.load();

        for (CarType type : CarType.values()) {
            Identifier id = new Identifier(MOD_ID, type.id);

            EntityType<CarEntity> entityType = Registry.register(Registries.ENTITY_TYPE, id,
                    FabricEntityTypeBuilder.<CarEntity>create(SpawnGroup.MISC, (t, w) -> new CarEntity(t, w, type))
                            .dimensions(EntityDimensions.fixed(type.width, type.height))
                            .trackRangeBlocks(128)
                            .trackedUpdateRate(1)
                            .fireImmune()
                            .build());
            type.entityType = entityType;

            type.item = Registry.register(Registries.ITEM, id, new CarItem(new Item.Settings().maxCount(1), type));
        }

        for (UpgradeKitItem.Kind kind : UpgradeKitItem.Kind.values()) {
            KITS.add(Registry.register(Registries.ITEM, new Identifier(MOD_ID, kind.id), new UpgradeKitItem(new Item.Settings().maxCount(16), kind)));
        }
        ROAD_SURVEYOR = Registry.register(Registries.ITEM, new Identifier(MOD_ID, "road_surveyor"), new RoadSurveyorItem(new Item.Settings().maxCount(1)));

        ItemGroup group = FabricItemGroup.builder()
                .icon(() -> {
                    ItemStack icon = new ItemStack(CarType.SPORTS.item);
                    icon.getOrCreateNbt().putInt("Color", 14);
                    return icon;
                })
                .displayName(Text.translatable("itemGroup.motorworks.cars"))
                .entries((context, entries) -> {
                    for (CarType type : CarType.values()) {
                        if (!type.isPaintable()) {
                            ItemStack stack = new ItemStack(type.item);
                            stack.getOrCreateNbt().putInt("Color", type.defaultColor);
                            entries.add(stack);
                            continue;
                        }
                        // each model in its three model years, then the 2000s version in every colour
                        for (int era = 0; era < 3; era++) {
                            entries.add(CarItem.create(type, type.defaultColor, CarSpec.withEra(CarSpec.DEFAULT, era)));
                        }
                        for (int color = 0; color < Palette.NAMES.length; color++) {
                            if (color != type.defaultColor) {
                                entries.add(CarItem.create(type, color, CarSpec.DEFAULT));
                            }
                        }
                    }
                    for (UpgradeKitItem kit : KITS) {
                        entries.add(kit);
                    }
                    entries.add(ROAD_SURVEYOR);
                })
                .build();
        Registry.register(Registries.ITEM_GROUP, new Identifier(MOD_ID, "cars"), group);

        ServerPlayNetworking.registerGlobalReceiver(CAR_SETTING_PACKET, (server, player, handler, buf, responseSender) -> {
            int setting = buf.readVarInt();
            int value = buf.readVarInt();
            server.execute(() -> {
                if (player.getVehicle() instanceof CarEntity car && car.getControllingPassenger() == player && setting == 0
                        && CarSpec.neon(car.getSpec()) >= 0) {
                    car.setSpec(CarSpec.withNeonOff(car.getSpec(), value == 0));
                }
            });
        });

        // Road maps follow players around: on joining, changing dimension and respawning.
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                server.execute(() -> RoadNetwork.syncTo(handler.getPlayer())));
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) ->
                RoadNetwork.syncTo(player));
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                RoadNetwork.syncTo(newPlayer));

        ServerPlayNetworking.registerGlobalReceiver(HORN_PACKET, (server, player, handler, buf, responseSender) ->
                server.execute(() -> {
                    if (player.getVehicle() instanceof CarEntity car && car.getControllingPassenger() == player) {
                        car.honk();
                    }
                }));
    }
}
