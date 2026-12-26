package com.motorworks;

import com.motorworks.mc.Reg;
import com.motorworks.mc.Data;
import com.motorworks.mc.Net;
import com.motorworks.mc.Ids;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Motorworks implements ModInitializer {
    public static final String MOD_ID = "motorworks";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final Identifier HORN_PACKET = Ids.of("horn");
    /** Client to server: "I just got out of this car, and it was here". */
    public static final Identifier PARK_PACKET = Ids.of("park");
    /** Client to server, from the driver: the car hit something (landing?, velocity x and z, speed lost). */
    public static final Identifier IMPACT_PACKET = Ids.of("impact");
    /** Client to server, from the driver: the car went through these breakable blocks. */
    public static final Identifier SMASH_PACKET = Ids.of("smash");
    /** Client to server: set this car's number plate. */
    public static final Identifier PLATE_PACKET = Ids.of("plate");
    /** Client to server: stamp the License Plate item in this hand. */
    public static final Identifier PLATE_ITEM_PACKET = Ids.of("plate_item");
    /** Touchscreen setting from the driver: (setting id, value). 0 = neon on/off. */
    public static final Identifier CAR_SETTING_PACKET = Ids.of("car_setting");
    public static final java.util.List<UpgradeKitItem> KITS = new java.util.ArrayList<>();
    /** Client to server: load the spray gun in this hand with this colour. */
    public static final Identifier SPRAY_PACKET = Ids.of("spray_color");
    public static final java.util.List<ToolItem> TOOLS = new java.util.ArrayList<>();
    public static Item ROAD_SURVEYOR;
    public static Item BLANK_CD, CD;
    public static net.minecraft.world.level.block.Block CD_PLAYER;
    public static Item PORTABLE_CD_PLAYER;
    public static Item POLICE_LAPTOP;
    public static com.motorworks.fuel.FuelTankBlock FUEL_TANK_BLOCK;
    public static com.motorworks.fuel.GasPumpBlock GAS_PUMP_BLOCK;
    public static com.motorworks.fuel.GasPumpBlock PLAIN_GAS_PUMP_BLOCK;
    public static Item PLAIN_GAS_PUMP;
    public static net.minecraft.world.level.block.Block FUEL_HATCH_BLOCK;
    public static Item FUEL_HATCH;
    public static net.minecraft.world.level.block.Block FOSSIL_FUEL_ORE;
    public static net.minecraft.world.level.block.Block DEEPSLATE_FOSSIL_FUEL_ORE;
    public static net.minecraft.world.level.block.Block FUEL_BLOCK;
    public static Item FUEL_BLOCK_ITEM;
    public static Item FOSSIL_FUEL;
    public static Item FUEL;
    public static net.minecraft.world.level.material.FlowingFluid GASOLINE;
    public static net.minecraft.world.level.block.Block GASOLINE_BLOCK;
    public static Item GASOLINE_BUCKET;
    public static Item FUEL_TANK;
    public static Item GAS_PUMP;
    public static Item GAS_CAN;
    public static Item FUEL_LINE_TOOL;
    public static Item FUEL_NOZZLE;
    public static Item LICENSE_PLATE;
    public static net.minecraft.world.level.block.entity.BlockEntityType<com.motorworks.fuel.FuelTankBlockEntity> FUEL_TANK_ENTITY;
    public static net.minecraft.world.level.block.entity.BlockEntityType<com.motorworks.fuel.GasPumpBlockEntity> GAS_PUMP_ENTITY;
    public static net.minecraft.world.level.block.entity.BlockEntityType<CdPlayerBlockEntity> CD_PLAYER_ENTITY;
    /** Burn a song onto the blank CD in a hand: (hand ordinal, file name). */
    public static final Identifier BURN_PACKET = Ids.of("burn_cd");

    /** How long it keeps a furnace going (data/motorworks/context_int_provider). */
    private static net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider> burns(String id) {
        return net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.CONTEXT_INT_PROVIDER, Ids.of("cooking/time_" + id));
    }

    private static void registerFuel() {
        net.minecraft.world.level.block.state.BlockBehaviour.Properties metal = net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.METAL).strength(2.5f, 6.0f)
                .sound(net.minecraft.world.level.block.sounds.BlockSoundSets.METAL).noOcclusion();
        FUEL_TANK_BLOCK = Registry.register(BuiltInRegistries.BLOCK, Ids.of("fuel_tank"), new com.motorworks.fuel.FuelTankBlock(Reg.block(Ids.of("fuel_tank"), metal)));
        GAS_PUMP_BLOCK = Registry.register(BuiltInRegistries.BLOCK, Ids.of("gas_pump"), new com.motorworks.fuel.GasPumpBlock(Reg.block(Ids.of("gas_pump"), metal), true));
        PLAIN_GAS_PUMP_BLOCK = Registry.register(BuiltInRegistries.BLOCK, Ids.of("plain_gas_pump"), new com.motorworks.fuel.GasPumpBlock(Reg.block(Ids.of("plain_gas_pump"), metal), false));
        PLAIN_GAS_PUMP = Registry.register(BuiltInRegistries.ITEM, Ids.of("plain_gas_pump"), new net.minecraft.world.item.BlockItem(PLAIN_GAS_PUMP_BLOCK, Reg.blockItem(Ids.of("plain_gas_pump"))));
        FUEL_HATCH_BLOCK = Registry.register(BuiltInRegistries.BLOCK, Ids.of("fuel_hatch"),
                new com.motorworks.fuel.FuelHatchBlock(Reg.block(Ids.of("fuel_hatch"), net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.IRON_TRAPDOOR))));
        FUEL_HATCH = Registry.register(BuiltInRegistries.ITEM, Ids.of("fuel_hatch"), new net.minecraft.world.item.BlockItem(FUEL_HATCH_BLOCK, Reg.blockItem(Ids.of("fuel_hatch"))));
        FOSSIL_FUEL_ORE = Registry.register(BuiltInRegistries.BLOCK, Ids.of("fossil_fuel_ore"), new net.minecraft.world.level.block.DropExperienceBlock(
                net.minecraft.util.valueproviders.UniformInt.of(0, 2), Reg.block(Ids.of("fossil_fuel_ore"), net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.COAL_ORE))));
        DEEPSLATE_FOSSIL_FUEL_ORE = Registry.register(BuiltInRegistries.BLOCK, Ids.of("deepslate_fossil_fuel_ore"), new net.minecraft.world.level.block.DropExperienceBlock(
                net.minecraft.util.valueproviders.UniformInt.of(0, 2), Reg.block(Ids.of("deepslate_fossil_fuel_ore"), net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.DEEPSLATE_COAL_ORE))));
        FUEL_BLOCK = Registry.register(BuiltInRegistries.BLOCK, Ids.of("fuel_block"),
                new net.minecraft.world.level.block.Block(Reg.block(Ids.of("fuel_block"), net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.COAL_BLOCK))));
        Registry.register(BuiltInRegistries.ITEM, Ids.of("fossil_fuel_ore"), new net.minecraft.world.item.BlockItem(FOSSIL_FUEL_ORE, Reg.blockItem(Ids.of("fossil_fuel_ore"))));
        Registry.register(BuiltInRegistries.ITEM, Ids.of("deepslate_fossil_fuel_ore"), new net.minecraft.world.item.BlockItem(DEEPSLATE_FOSSIL_FUEL_ORE, Reg.blockItem(Ids.of("deepslate_fossil_fuel_ore"))));
        FUEL_BLOCK_ITEM = Registry.register(BuiltInRegistries.ITEM, Ids.of("fuel_block"), new net.minecraft.world.item.BlockItem(FUEL_BLOCK, Reg.blockItem(Ids.of("fuel_block")).cookingFuel(burns("fuel_block"))));
        FOSSIL_FUEL = Registry.register(BuiltInRegistries.ITEM, Ids.of("fossil_fuel"), new Item(Reg.item(Ids.of("fossil_fuel")).cookingFuel(burns("fossil_fuel"))));
        FUEL = Registry.register(BuiltInRegistries.ITEM, Ids.of("fuel"), new Item(Reg.item(Ids.of("fuel")).cookingFuel(burns("fuel"))));
        GASOLINE = Registry.register(BuiltInRegistries.FLUID, Ids.of("gasoline"), new com.motorworks.fuel.GasolineFluid());
        GASOLINE_BLOCK = Registry.register(BuiltInRegistries.BLOCK, Ids.of("gasoline"),
                new net.minecraft.world.level.block.LiquidBlock(GASOLINE, Reg.block(Ids.of("gasoline"), net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.WATER))
                        .mapColor(net.minecraft.world.level.material.MapColor.COLOR_ORANGE)) { });
        GASOLINE_BUCKET = Registry.register(BuiltInRegistries.ITEM, Ids.of("gasoline_bucket"),
                new net.minecraft.world.item.BucketItem(GASOLINE, Reg.item(Ids.of("gasoline_bucket")).craftRemainder(net.minecraft.world.item.Items.BUCKET).stacksTo(1)));
        net.fabricmc.fabric.api.biome.v1.BiomeModifications.addFeature(net.fabricmc.fabric.api.biome.v1.BiomeSelectors.foundInOverworld(),
                net.minecraft.world.level.levelgen.GenerationStep.Decoration.UNDERGROUND_ORES,
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.PLACED_FEATURE, Ids.of("fossil_fuel_ore")));
        FUEL_TANK = Registry.register(BuiltInRegistries.ITEM, Ids.of("fuel_tank"), new com.motorworks.fuel.FuelTankItem(FUEL_TANK_BLOCK, Reg.blockItem(Ids.of("fuel_tank")).stacksTo(1)));
        GAS_PUMP = Registry.register(BuiltInRegistries.ITEM, Ids.of("gas_pump"), new net.minecraft.world.item.BlockItem(GAS_PUMP_BLOCK, Reg.blockItem(Ids.of("gas_pump"))));
        GAS_CAN = Registry.register(BuiltInRegistries.ITEM, Ids.of("gas_can"), new com.motorworks.fuel.GasCanItem(Reg.item(Ids.of("gas_can")).stacksTo(1)));
        FUEL_LINE_TOOL = Registry.register(BuiltInRegistries.ITEM, Ids.of("fuel_line_tool"), new com.motorworks.fuel.FuelLineToolItem(Reg.item(Ids.of("fuel_line_tool")).stacksTo(1)));
        LICENSE_PLATE = Registry.register(BuiltInRegistries.ITEM, Ids.of("license_plate"), new LicensePlateItem(Reg.item(Ids.of("license_plate")).stacksTo(16)));
        FUEL_NOZZLE = Registry.register(BuiltInRegistries.ITEM, Ids.of("fuel_nozzle"), new com.motorworks.fuel.FuelNozzleItem(Reg.item(Ids.of("fuel_nozzle")).stacksTo(1)));
        FUEL_TANK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Ids.of("fuel_tank"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(com.motorworks.fuel.FuelTankBlockEntity::new, FUEL_TANK_BLOCK).build());
        GAS_PUMP_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Ids.of("gas_pump"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(com.motorworks.fuel.GasPumpBlockEntity::new, GAS_PUMP_BLOCK, PLAIN_GAS_PUMP_BLOCK).build());
    }

    /** A creative tab holding every showroom car from these eras, brand by brand. */
    private static void showroomTab(String id, String icon, int... eras) {
        java.util.List<CarType> cars = new java.util.ArrayList<>();
        CarType face = null;
        for (int era : eras) {
            for (CarType t : CarLibrary.cars()) {
                if (t.onlyEra == era) {
                    cars.add(t);
                    face = face == null || t.id.equals(icon) ? t : face;
                }
            }
        }
        CarType cover = face;
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Ids.of(id), FabricCreativeModeTab.builder()
                .icon(() -> CarItem.create(cover, cover.defaultColor, cover.defaultSpec()))
                .title(Component.translatable("itemGroup.motorworks." + id))
                .displayItems((context, entries) -> {
                    for (CarType t : cars) {
                        entries.accept(CarItem.create(t, t.defaultColor, t.defaultSpec()));
                    }
                })
                .build());
    }

    @Override
    public void onInitialize() {
        ModSounds.register();
        MotorRules.init();
        ImportedCars.load();
        CarLibrary.load();

        for (CarType type : CarType.values()) {
            Identifier id = Ids.of(type.id);

            EntityType<CarEntity> entityType = Registry.register(BuiltInRegistries.ENTITY_TYPE, id,
                    EntityType.Builder.<CarEntity>of((t, w) -> new CarEntity(t, w, type), MobCategory.MISC)
                            .sized(type.width, type.height)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .fireImmune()
                            .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, id)));
            type.entityType = entityType;

            type.item = Registry.register(BuiltInRegistries.ITEM, id, new CarItem(Reg.item(id).stacksTo(1), type));
        }

        for (TrailerType tt : TrailerType.values()) {
            Identifier id = Ids.of(tt.id);
            tt.entityType = Registry.register(BuiltInRegistries.ENTITY_TYPE, id,
                    EntityType.Builder.<TrailerEntity>of((t, w) -> new TrailerEntity(t, w, tt), MobCategory.MISC)
                            .sized(tt.halfWidth * 2f, Math.min(tt.height, 2.0f))
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .fireImmune()
                            .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, id)));
            tt.item = Registry.register(BuiltInRegistries.ITEM, id, new TrailerItem(Reg.item(id).stacksTo(1), tt));
        }

        for (UpgradeKitItem.Kind kind : UpgradeKitItem.Kind.values()) {
            KITS.add(Registry.register(BuiltInRegistries.ITEM, Ids.of(kind.id), new UpgradeKitItem(Reg.item(Ids.of(kind.id)).stacksTo(16), kind)));
        }
        for (ToolItem.Kind kind : ToolItem.Kind.values()) {
            TOOLS.add(Registry.register(BuiltInRegistries.ITEM, Ids.of(kind.id), new ToolItem(kind)));
        }
        BLANK_CD = Registry.register(BuiltInRegistries.ITEM, Ids.of("blank_cd"), new BlankCdItem(Reg.item(Ids.of("blank_cd")).stacksTo(16)));
        CD = Registry.register(BuiltInRegistries.ITEM, Ids.of("cd"), new CdItem(Reg.item(Ids.of("cd")).stacksTo(1)));
        CD_PLAYER = Registry.register(BuiltInRegistries.BLOCK, Ids.of("cd_player"),
                new CdPlayerBlock(Reg.block(Ids.of("cd_player"), net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.JUKEBOX)).noOcclusion().sound(net.minecraft.world.level.block.sounds.BlockSoundSets.METAL)));
        Registry.register(BuiltInRegistries.ITEM, Ids.of("cd_player"), new net.minecraft.world.item.BlockItem(CD_PLAYER, Reg.blockItem(Ids.of("cd_player"))));
        CD_PLAYER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Ids.of("cd_player"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(CdPlayerBlockEntity::new, CD_PLAYER).build());
        POLICE_LAPTOP = Registry.register(BuiltInRegistries.ITEM, Ids.of("police_laptop"),
                new PoliceLaptopItem(Reg.item(Ids.of("police_laptop")).stacksTo(1)));
        PORTABLE_CD_PLAYER = Registry.register(BuiltInRegistries.ITEM, Ids.of("portable_cd_player"),
                new PortableCdPlayerItem(Reg.item(Ids.of("portable_cd_player")).stacksTo(1)));
        registerFuel();
        com.motorworks.block.ModBlocks.register();
        com.motorworks.compat.Wrenches.register();
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("team_reborn_energy")) {
            try {
                com.motorworks.compat.EnergyCompat.register();
            } catch (Throwable t) {
                LOGGER.warn("Motorworks: couldn't connect the EV Charger to the energy API ({})", t.toString());
            }
        }
        ROAD_SURVEYOR = Registry.register(BuiltInRegistries.ITEM, Ids.of("road_surveyor"), new RoadSurveyorItem(Reg.item(Ids.of("road_surveyor")).stacksTo(1)));

        CreativeModeTab group = FabricCreativeModeTab.builder()
                .icon(() -> {
                    ItemStack icon = new ItemStack(CarType.SPORTS.item);
                    Data.putInt(icon, "Color", 14);
                    return icon;
                })
                .title(Component.translatable("itemGroup.motorworks.cars"))
                .displayItems((context, entries) -> {
                    for (ToolItem tool : TOOLS) {
                        entries.accept(tool);
                    }
                    for (CarType type : CarType.values()) {
                        if (type.design != null) {
                            continue;                               // showroom cars have tabs of their own, by decade
                        }
                        if (!type.isPaintable()) {
                            ItemStack stack = new ItemStack(type.item);
                            Data.putInt(stack, "Color", type.defaultColor);
                            entries.accept(stack);
                            continue;
                        }
                        // each model in its model years (oldest first), then the modern version in every colour
                        for (int era : Dealer.eras(type)) {
                            entries.accept(CarItem.create(type, type.defaultColor, CarSpec.withEra(CarSpec.DEFAULT, era)));
                        }
                        for (int color = 0; color < Palette.DYES; color++) {
                            if (color != type.defaultColor) {
                                entries.accept(CarItem.create(type, color, CarSpec.DEFAULT));
                            }
                        }
                    }
                    for (UpgradeKitItem kit : KITS) {
                        entries.accept(kit);
                    }
                    for (TrailerType tt : TrailerType.values()) {
                        entries.accept(tt.item);
                    }
                    entries.accept(ROAD_SURVEYOR);
                    entries.accept(BLANK_CD);
                    entries.accept(CD_PLAYER);
                    entries.accept(PORTABLE_CD_PLAYER);
                    entries.accept(POLICE_LAPTOP);
                    entries.accept(FUEL_TANK);
                    entries.accept(GAS_PUMP);
                    entries.accept(PLAIN_GAS_PUMP);
                    entries.accept(FUEL_HATCH);
                    entries.accept(FOSSIL_FUEL_ORE);
                    entries.accept(DEEPSLATE_FOSSIL_FUEL_ORE);
                    entries.accept(FOSSIL_FUEL);
                    entries.accept(FUEL);
                    entries.accept(GASOLINE_BUCKET);
                    entries.accept(FUEL_BLOCK_ITEM);
                    entries.accept(FUEL_LINE_TOOL);
                    entries.accept(LICENSE_PLATE);
                    entries.accept(GAS_CAN);
                    ItemStack fullCan = new ItemStack(GAS_CAN);
                    com.motorworks.fuel.GasCanItem.setFuel(fullCan, com.motorworks.fuel.GasCanItem.CAPACITY);
                    entries.accept(fullCan);
                })
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Ids.of("cars"), group);
        com.motorworks.block.ModBlocks.registerTab();

        showroomTab("cars_1930s", "ironside_foreman_1937", CarSpec.THIRTIES, CarSpec.FORTIES);
        showroomTab("cars_1950s", "marlowe_belvoir_1959", CarSpec.FIFTIES);
        showroomTab("cars_1960s", "thornbury_merlin_1961", CarSpec.SIXTIES);
        showroomTab("cars_1970s", "brannock_stampede_1970", CarSpec.SEVENTIES);
        showroomTab("cars_1980s", "vantera_libeccio_1982", CarSpec.CLASSIC);
        showroomTab("cars_1990s", "kuroda_raijin_1993", CarSpec.NINETIES);
        showroomTab("cars_2000s", "bergmann_sturm_2007", CarSpec.MID);
        showroomTab("cars_2010s", "tamarack_trapper_2018", CarSpec.TENS);
        showroomTab("cars_2020s", "orsino_tempesta_2023", CarSpec.MODERN);
        showroomTab("cars_concept", "lodestar_parallax_2034", CarSpec.CONCEPT);

        Net.onServer(IMPACT_PACKET, (server, player, buf) -> {
            boolean landing = buf.readBoolean();
            float vx = buf.readFloat(), vz = buf.readFloat(), hit = buf.readFloat();
            server.execute(() -> {
                if (player.getVehicle() instanceof CarEntity car && car.getControllingPassenger() == player) {
                    car.impact(vx, vz, hit, landing);
                }
            });
        });
        Net.onServer(SMASH_PACKET, (server, player, buf) -> {
            int n = Math.min(64, buf.readVarInt());
            java.util.List<net.minecraft.core.BlockPos> list = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) {
                list.add(buf.readBlockPos());
            }
            server.execute(() -> Smash.blocks(player, list));
        });
        Net.onServer(SPRAY_PACKET, (server, player, buf) -> {
            boolean off = buf.readBoolean();
            int color = buf.readVarInt();
            server.execute(() -> {
                ItemStack s = player.getItemInHand(off ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND);
                if (s.getItem() instanceof ToolItem t && t.kind == ToolItem.Kind.SPRAY_GUN) {
                    ToolItem.setColor(s, color);
                }
            });
        });
        Net.onServer(CAR_SETTING_PACKET, (server, player, buf) -> {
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
                } else if (setting == 7 && car.getControllingPassenger() == player) {   // headlights
                    car.setLights(value);
                } else if (setting == 5) {                      // police radio channel
                    car.setRadioChannel(value);
                } else if (setting == 6) {                      // take the laptop off the mount
                    if (!car.getLaptop().isEmpty()) {
                        ItemStack lap = car.getLaptop();
                        car.setLaptop(ItemStack.EMPTY);
                        if (!player.getInventory().add(lap)) {
                            player.drop(lap, false, net.minecraft.util.Prediction.SERVER_ONLY);
                        }
                    }
                }
            });
        });

        Net.onServer(BURN_PACKET, (server, player, buf) -> {
            int handIndex = buf.readVarInt();
            String file = buf.readUtf(200);
            server.execute(() -> {
                if (file.isBlank() || file.contains("/") || file.contains("\\") || file.contains("..")) {
                    return;
                }
                ItemStack burned = CdItem.burned(file);
                if (handIndex == 2) {               // from a computer app: use any blank CD in the inventory
                    int slot = -1;
                    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                        if (player.getInventory().getItem(i).is(BLANK_CD)) {
                            slot = i;
                            break;
                        }
                    }
                    if (slot < 0) {
                        player.sendOverlayMessage(Component.literal("You need a Blank CD in your inventory to burn a CD"));
                        return;
                    }
                    player.getInventory().getItem(slot).shrink(1);
                    if (!player.getInventory().add(burned)) {
                        player.drop(burned, false, net.minecraft.util.Prediction.SERVER_ONLY);
                    }
                    player.sendOverlayMessage(Component.literal("Burned: " + CdItem.title(file)));
                    return;
                }
                net.minecraft.world.InteractionHand hand = handIndex == 1 ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND;
                ItemStack held = player.getItemInHand(hand);
                if (!held.is(BLANK_CD)) {
                    return;
                }
                if (held.getCount() == 1) {
                    player.setItemInHand(hand, burned);
                } else {
                    held.shrink(1);
                    if (!player.getInventory().add(burned)) {
                        player.drop(burned, false, net.minecraft.util.Prediction.SERVER_ONLY);
                    }
                }
                player.sendOverlayMessage(Component.literal("Burned: " + CdItem.title(file)));
            });
        });

        Dealer.register();
        PoliceRadio.register();

        // Road maps follow players around: on joining, changing dimension and respawning.
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                server.execute(() -> {
                    RoadNetwork.syncTo(handler.getPlayer());
                    MotorRules.tell(handler.getPlayer());
                }));
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) ->
                RoadNetwork.syncTo(player));
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                RoadNetwork.syncTo(newPlayer));

        Net.onServer(PLATE_ITEM_PACKET, (server, player, buf) -> {
            boolean off = buf.readBoolean();
            String text = buf.readUtf(32);
            int style = buf.readVarInt();
            server.execute(() -> {
                net.minecraft.world.item.ItemStack s = player.getItemInHand(off ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND);
                if (s.getItem() instanceof LicensePlateItem) {
                    LicensePlateItem.set(s, text, style);
                }
            });
        });
        Net.onServer(PLATE_PACKET, (server, player, buf) -> {
            int id = buf.readVarInt();
            String text = buf.readUtf(32);
            int style = buf.readVarInt();
            server.execute(() -> {
                if (player.level().getEntity(id) instanceof CarEntity car && car.distanceToSqr(player) < 10 * 10 && car.allows(player)) {
                    car.setPlate(text);
                    car.setPlateStyle(style);
                }
            });
        });
        Net.onServer(PARK_PACKET, (server, player, buf) -> {
            int id = buf.readVarInt();
            double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
            float yaw = buf.readFloat();
            server.execute(() -> {
                if (player.level().getEntity(id) instanceof CarEntity car) {
                    car.parkAt(player, x, y, z, yaw);
                }
            });
        });
        Net.onServer(HORN_PACKET, (server, player, buf) ->
                server.execute(() -> {
                    if (player.getVehicle() instanceof CarEntity car && car.getControllingPassenger() == player) {
                        car.honk();
                    }
                }));
    }
}
