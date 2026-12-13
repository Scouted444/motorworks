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
    public static Item BLANK_CD, CD;
    public static net.minecraft.block.Block CD_PLAYER;
    public static Item PORTABLE_CD_PLAYER;
    public static net.minecraft.block.entity.BlockEntityType<CdPlayerBlockEntity> CD_PLAYER_ENTITY;
    /** Burn a song onto the blank CD in a hand: (hand ordinal, file name). */
    public static final Identifier BURN_PACKET = new Identifier(MOD_ID, "burn_cd");
    public static final Identifier LAPTOP_SAVE_PACKET = new Identifier(MOD_ID, "laptop_save");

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
        BLANK_CD = Registry.register(Registries.ITEM, new Identifier(MOD_ID, "blank_cd"), new BlankCdItem(new Item.Settings().maxCount(16)));
        CD = Registry.register(Registries.ITEM, new Identifier(MOD_ID, "cd"), new CdItem(new Item.Settings().maxCount(1)));
        CD_PLAYER = Registry.register(Registries.BLOCK, new Identifier(MOD_ID, "cd_player"),
                new CdPlayerBlock(net.minecraft.block.AbstractBlock.Settings.copy(net.minecraft.block.Blocks.JUKEBOX)));
        Registry.register(Registries.ITEM, new Identifier(MOD_ID, "cd_player"), new net.minecraft.item.BlockItem(CD_PLAYER, new Item.Settings()));
        CD_PLAYER_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, new Identifier(MOD_ID, "cd_player"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(CdPlayerBlockEntity::new, CD_PLAYER).build());
        PORTABLE_CD_PLAYER = Registry.register(Registries.ITEM, new Identifier(MOD_ID, "portable_cd_player"),
                new PortableCdPlayerItem(new Item.Settings().maxCount(1)));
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
                        // each model in its model years (oldest first), then the modern version in every colour
                        for (int era : Dealer.eras(type)) {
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
                    entries.add(BLANK_CD);
                    entries.add(CD_PLAYER);
                    entries.add(PORTABLE_CD_PLAYER);
                })
                .build();
        Registry.register(Registries.ITEM_GROUP, new Identifier(MOD_ID, "cars"), group);

        ServerPlayNetworking.registerGlobalReceiver(CAR_SETTING_PACKET, (server, player, handler, buf, responseSender) -> {
            int setting = buf.readVarInt();
            int value = buf.readVarInt();
            server.execute(() -> {
                if (!(player.getVehicle() instanceof CarEntity car)) {
                    return;
                }
                if (setting == 0 && car.getControllingPassenger() == player && CarSpec.neon(car.getSpec()) >= 0) {
                    car.setSpec(CarSpec.withNeonOff(car.getSpec(), value == 0));
                } else if (setting == 1) {                      // radio: -1 off, station, or CD
                    car.setRadio(value == CarEntity.RADIO_CD ? (car.getCd().isEmpty() ? -1 : value) : Math.max(-1, Math.min(31, value)));
                } else if (setting == 2) {                      // eject CD
                    car.ejectCd();
                } else if (setting == 3 && car.getControllingPassenger() == player) {   // indicators / hazards
                    car.setSignal(value);
                } else if (setting == 4 && car.getControllingPassenger() == player) {   // police lights / siren
                    car.setPoliceMode(value);
                } else if (setting == 5) {                      // police radio channel
                    car.setRadioChannel(value);
                } else if (setting == 6) {                      // take the laptop off the mount
                    if (!car.getLaptop().isEmpty()) {
                        ItemStack lap = car.getLaptop();
                        car.setLaptop(ItemStack.EMPTY);
                        if (!player.getInventory().insertStack(lap)) {
                            player.dropItem(lap, false);
                        }
                    }
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(BURN_PACKET, (server, player, handler, buf, responseSender) -> {
            int handIndex = buf.readVarInt();
            String file = buf.readString(200);
            server.execute(() -> {
                if (file.isBlank() || file.contains("/") || file.contains("\\") || file.contains("..")) {
                    return;
                }
                ItemStack burned = CdItem.burned(file);
                if (handIndex == 2) {               // from a computer app: use any blank CD in the inventory
                    int slot = -1;
                    for (int i = 0; i < player.getInventory().size(); i++) {
                        if (player.getInventory().getStack(i).isOf(BLANK_CD)) {
                            slot = i;
                            break;
                        }
                    }
                    if (slot < 0) {
                        player.sendMessage(Text.literal("You need a Blank CD in your inventory to burn a CD"), true);
                        return;
                    }
                    player.getInventory().getStack(slot).decrement(1);
                    if (!player.getInventory().insertStack(burned)) {
                        player.dropItem(burned, false);
                    }
                    player.sendMessage(Text.literal("Burned: " + CdItem.title(file)), true);
                    return;
                }
                net.minecraft.util.Hand hand = handIndex == 1 ? net.minecraft.util.Hand.OFF_HAND : net.minecraft.util.Hand.MAIN_HAND;
                ItemStack held = player.getStackInHand(hand);
                if (!held.isOf(BLANK_CD)) {
                    return;
                }
                if (held.getCount() == 1) {
                    player.setStackInHand(hand, burned);
                } else {
                    held.decrement(1);
                    if (!player.getInventory().insertStack(burned)) {
                        player.dropItem(burned, false);
                    }
                }
                player.sendMessage(Text.literal("Burned: " + CdItem.title(file)), true);
            });
        });

        Dealer.register();
        PoliceRadio.register();
        ServerPlayNetworking.registerGlobalReceiver(LAPTOP_SAVE_PACKET, (server, player, handler, buf, responseSender) -> {
            int carId = buf.readVarInt();
            net.minecraft.nbt.NbtCompound data = buf.readNbt();
            server.execute(() -> {
                if (data == null || !(player.getVehicle() instanceof CarEntity car) || car.getId() != carId || car.getLaptop().isEmpty()) {
                    return;
                }
                ItemStack lap = car.getLaptop().copy();
                data.remove("open");
                lap.getOrCreateNbt().put("BlockEntityTag", data);
                car.setLaptop(lap);
            });
        });
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("minedevice")) {
            try {
                com.motorworks.compat.MineDeviceCompat.registerCatalog();
            } catch (Throwable t) {
                LOGGER.warn("Motorworks: couldn't add the MineDevice phone app ({})", t.toString());
            }
        }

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
