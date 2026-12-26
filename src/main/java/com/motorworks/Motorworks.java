package com.motorworks;

import com.motorworks.mc.Reg;
import com.motorworks.mc.Data;
import com.motorworks.mc.Net;
import com.motorworks.mc.Ids;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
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
    public static net.minecraft.block.Block CD_PLAYER;
    public static Item PORTABLE_CD_PLAYER;
    public static Item POLICE_LAPTOP;
    public static com.motorworks.fuel.FuelTankBlock FUEL_TANK_BLOCK;
    public static com.motorworks.fuel.GasPumpBlock GAS_PUMP_BLOCK;
    public static com.motorworks.fuel.GasPumpBlock PLAIN_GAS_PUMP_BLOCK;
    public static Item PLAIN_GAS_PUMP;
    public static net.minecraft.block.Block FUEL_HATCH_BLOCK;
    public static Item FUEL_HATCH;
    public static net.minecraft.block.Block FOSSIL_FUEL_ORE;
    public static net.minecraft.block.Block DEEPSLATE_FOSSIL_FUEL_ORE;
    public static net.minecraft.block.Block FUEL_BLOCK;
    public static Item FUEL_BLOCK_ITEM;
    public static Item FOSSIL_FUEL;
    public static Item FUEL;
    public static net.minecraft.fluid.FlowableFluid GASOLINE;
    public static net.minecraft.fluid.FlowableFluid FLOWING_GASOLINE;
    public static net.minecraft.block.Block GASOLINE_BLOCK;
    public static Item GASOLINE_BUCKET;
    public static Item FUEL_TANK;
    public static Item GAS_PUMP;
    public static Item GAS_CAN;
    public static Item FUEL_LINE_TOOL;
    public static Item FUEL_NOZZLE;
    public static Item LICENSE_PLATE;
    public static net.minecraft.block.entity.BlockEntityType<com.motorworks.fuel.FuelTankBlockEntity> FUEL_TANK_ENTITY;
    public static net.minecraft.block.entity.BlockEntityType<com.motorworks.fuel.GasPumpBlockEntity> GAS_PUMP_ENTITY;
    public static net.minecraft.block.entity.BlockEntityType<CdPlayerBlockEntity> CD_PLAYER_ENTITY;
    /** Burn a song onto the blank CD in a hand: (hand ordinal, file name). */
    public static final Identifier BURN_PACKET = Ids.of("burn_cd");

    private static void registerFuel() {
        net.minecraft.block.AbstractBlock.Settings metal = net.minecraft.block.AbstractBlock.Settings.create()
                .mapColor(net.minecraft.block.MapColor.IRON_GRAY).strength(2.5f, 6.0f)
                .sounds(net.minecraft.sound.BlockSoundGroup.METAL).nonOpaque();
        FUEL_TANK_BLOCK = Registry.register(Registries.BLOCK, Ids.of("fuel_tank"), new com.motorworks.fuel.FuelTankBlock(Reg.block(Ids.of("fuel_tank"), metal)));
        GAS_PUMP_BLOCK = Registry.register(Registries.BLOCK, Ids.of("gas_pump"), new com.motorworks.fuel.GasPumpBlock(Reg.block(Ids.of("gas_pump"), metal), true));
        PLAIN_GAS_PUMP_BLOCK = Registry.register(Registries.BLOCK, Ids.of("plain_gas_pump"), new com.motorworks.fuel.GasPumpBlock(Reg.block(Ids.of("plain_gas_pump"), metal), false));
        PLAIN_GAS_PUMP = Registry.register(Registries.ITEM, Ids.of("plain_gas_pump"), new net.minecraft.item.BlockItem(PLAIN_GAS_PUMP_BLOCK, Reg.blockItem(Ids.of("plain_gas_pump"))));
        FUEL_HATCH_BLOCK = Registry.register(Registries.BLOCK, Ids.of("fuel_hatch"),
                new com.motorworks.fuel.FuelHatchBlock(Reg.block(Ids.of("fuel_hatch"), net.minecraft.block.AbstractBlock.Settings.copy(net.minecraft.block.Blocks.IRON_TRAPDOOR))));
        FUEL_HATCH = Registry.register(Registries.ITEM, Ids.of("fuel_hatch"), new net.minecraft.item.BlockItem(FUEL_HATCH_BLOCK, Reg.blockItem(Ids.of("fuel_hatch"))));
        FOSSIL_FUEL_ORE = Registry.register(Registries.BLOCK, Ids.of("fossil_fuel_ore"), new net.minecraft.block.ExperienceDroppingBlock(
                net.minecraft.util.math.intprovider.UniformIntProvider.create(0, 2), Reg.block(Ids.of("fossil_fuel_ore"), net.minecraft.block.AbstractBlock.Settings.copy(net.minecraft.block.Blocks.COAL_ORE))));
        DEEPSLATE_FOSSIL_FUEL_ORE = Registry.register(Registries.BLOCK, Ids.of("deepslate_fossil_fuel_ore"), new net.minecraft.block.ExperienceDroppingBlock(
                net.minecraft.util.math.intprovider.UniformIntProvider.create(0, 2), Reg.block(Ids.of("deepslate_fossil_fuel_ore"), net.minecraft.block.AbstractBlock.Settings.copy(net.minecraft.block.Blocks.DEEPSLATE_COAL_ORE))));
        FUEL_BLOCK = Registry.register(Registries.BLOCK, Ids.of("fuel_block"),
                new net.minecraft.block.Block(Reg.block(Ids.of("fuel_block"), net.minecraft.block.AbstractBlock.Settings.copy(net.minecraft.block.Blocks.COAL_BLOCK))));
        Registry.register(Registries.ITEM, Ids.of("fossil_fuel_ore"), new net.minecraft.item.BlockItem(FOSSIL_FUEL_ORE, Reg.blockItem(Ids.of("fossil_fuel_ore"))));
        Registry.register(Registries.ITEM, Ids.of("deepslate_fossil_fuel_ore"), new net.minecraft.item.BlockItem(DEEPSLATE_FOSSIL_FUEL_ORE, Reg.blockItem(Ids.of("deepslate_fossil_fuel_ore"))));
        FUEL_BLOCK_ITEM = Registry.register(Registries.ITEM, Ids.of("fuel_block"), new net.minecraft.item.BlockItem(FUEL_BLOCK, Reg.blockItem(Ids.of("fuel_block"))));
        FOSSIL_FUEL = Registry.register(Registries.ITEM, Ids.of("fossil_fuel"), new Item(Reg.item(Ids.of("fossil_fuel"))));
        FUEL = Registry.register(Registries.ITEM, Ids.of("fuel"), new Item(Reg.item(Ids.of("fuel"))));
        GASOLINE = Registry.register(Registries.FLUID, Ids.of("gasoline"), new com.motorworks.fuel.GasolineFluid.Still());
        FLOWING_GASOLINE = Registry.register(Registries.FLUID, Ids.of("flowing_gasoline"), new com.motorworks.fuel.GasolineFluid.Flowing());
        GASOLINE_BLOCK = Registry.register(Registries.BLOCK, Ids.of("gasoline"),
                new net.minecraft.block.FluidBlock(GASOLINE, Reg.block(Ids.of("gasoline"), net.minecraft.block.AbstractBlock.Settings.copy(net.minecraft.block.Blocks.WATER))
                        .mapColor(net.minecraft.block.MapColor.ORANGE)) { });
        GASOLINE_BUCKET = Registry.register(Registries.ITEM, Ids.of("gasoline_bucket"),
                new net.minecraft.item.BucketItem(GASOLINE, Reg.item(Ids.of("gasoline_bucket")).recipeRemainder(net.minecraft.item.Items.BUCKET).maxCount(1)));
        net.fabricmc.fabric.api.registry.FuelRegistryEvents.BUILD.register((burn, ctx) -> {
            burn.add(FOSSIL_FUEL, 1600);
            burn.add(FUEL, 2400);
            burn.add(FUEL_BLOCK_ITEM, 20000);
        });
        net.fabricmc.fabric.api.biome.v1.BiomeModifications.addFeature(net.fabricmc.fabric.api.biome.v1.BiomeSelectors.foundInOverworld(),
                net.minecraft.world.gen.GenerationStep.Feature.UNDERGROUND_ORES,
                net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.PLACED_FEATURE, Ids.of("fossil_fuel_ore")));
        FUEL_TANK = Registry.register(Registries.ITEM, Ids.of("fuel_tank"), new com.motorworks.fuel.FuelTankItem(FUEL_TANK_BLOCK, Reg.blockItem(Ids.of("fuel_tank")).maxCount(1)));
        GAS_PUMP = Registry.register(Registries.ITEM, Ids.of("gas_pump"), new net.minecraft.item.BlockItem(GAS_PUMP_BLOCK, Reg.blockItem(Ids.of("gas_pump"))));
        GAS_CAN = Registry.register(Registries.ITEM, Ids.of("gas_can"), new com.motorworks.fuel.GasCanItem(Reg.item(Ids.of("gas_can")).maxCount(1)));
        FUEL_LINE_TOOL = Registry.register(Registries.ITEM, Ids.of("fuel_line_tool"), new com.motorworks.fuel.FuelLineToolItem(Reg.item(Ids.of("fuel_line_tool")).maxCount(1)));
        LICENSE_PLATE = Registry.register(Registries.ITEM, Ids.of("license_plate"), new LicensePlateItem(Reg.item(Ids.of("license_plate")).maxCount(16)));
        FUEL_NOZZLE = Registry.register(Registries.ITEM, Ids.of("fuel_nozzle"), new com.motorworks.fuel.FuelNozzleItem(Reg.item(Ids.of("fuel_nozzle")).maxCount(1)));
        FUEL_TANK_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, Ids.of("fuel_tank"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(com.motorworks.fuel.FuelTankBlockEntity::new, FUEL_TANK_BLOCK).build());
        GAS_PUMP_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, Ids.of("gas_pump"),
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
        Registry.register(Registries.ITEM_GROUP, Ids.of(id), FabricItemGroup.builder()
                .icon(() -> CarItem.create(cover, cover.defaultColor, cover.defaultSpec()))
                .displayName(Text.translatable("itemGroup.motorworks." + id))
                .entries((context, entries) -> {
                    for (CarType t : cars) {
                        entries.add(CarItem.create(t, t.defaultColor, t.defaultSpec()));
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

            EntityType<CarEntity> entityType = Registry.register(Registries.ENTITY_TYPE, id,
                    FabricEntityTypeBuilder.<CarEntity>create(SpawnGroup.MISC, (t, w) -> new CarEntity(t, w, type))
                            .dimensions(EntityDimensions.fixed(type.width, type.height))
                            .trackRangeBlocks(128)
                            .trackedUpdateRate(1)
                            .fireImmune()
                            .build(net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.ENTITY_TYPE, id)));
            type.entityType = entityType;

            type.item = Registry.register(Registries.ITEM, id, new CarItem(Reg.item(id).maxCount(1), type));
        }

        for (TrailerType tt : TrailerType.values()) {
            Identifier id = Ids.of(tt.id);
            tt.entityType = Registry.register(Registries.ENTITY_TYPE, id,
                    FabricEntityTypeBuilder.<TrailerEntity>create(SpawnGroup.MISC, (t, w) -> new TrailerEntity(t, w, tt))
                            .dimensions(EntityDimensions.fixed(tt.halfWidth * 2f, Math.min(tt.height, 2.0f)))
                            .trackRangeBlocks(128)
                            .trackedUpdateRate(1)
                            .fireImmune()
                            .build(net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.ENTITY_TYPE, id)));
            tt.item = Registry.register(Registries.ITEM, id, new TrailerItem(Reg.item(id).maxCount(1), tt));
        }

        for (UpgradeKitItem.Kind kind : UpgradeKitItem.Kind.values()) {
            KITS.add(Registry.register(Registries.ITEM, Ids.of(kind.id), new UpgradeKitItem(Reg.item(Ids.of(kind.id)).maxCount(16), kind)));
        }
        for (ToolItem.Kind kind : ToolItem.Kind.values()) {
            TOOLS.add(Registry.register(Registries.ITEM, Ids.of(kind.id), new ToolItem(kind)));
        }
        BLANK_CD = Registry.register(Registries.ITEM, Ids.of("blank_cd"), new BlankCdItem(Reg.item(Ids.of("blank_cd")).maxCount(16)));
        CD = Registry.register(Registries.ITEM, Ids.of("cd"), new CdItem(Reg.item(Ids.of("cd")).maxCount(1)));
        CD_PLAYER = Registry.register(Registries.BLOCK, Ids.of("cd_player"),
                new CdPlayerBlock(Reg.block(Ids.of("cd_player"), net.minecraft.block.AbstractBlock.Settings.copy(net.minecraft.block.Blocks.JUKEBOX)).nonOpaque().sounds(net.minecraft.sound.BlockSoundGroup.METAL)));
        Registry.register(Registries.ITEM, Ids.of("cd_player"), new net.minecraft.item.BlockItem(CD_PLAYER, Reg.blockItem(Ids.of("cd_player"))));
        CD_PLAYER_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, Ids.of("cd_player"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(CdPlayerBlockEntity::new, CD_PLAYER).build());
        POLICE_LAPTOP = Registry.register(Registries.ITEM, Ids.of("police_laptop"),
                new PoliceLaptopItem(Reg.item(Ids.of("police_laptop")).maxCount(1)));
        PORTABLE_CD_PLAYER = Registry.register(Registries.ITEM, Ids.of("portable_cd_player"),
                new PortableCdPlayerItem(Reg.item(Ids.of("portable_cd_player")).maxCount(1)));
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
        ROAD_SURVEYOR = Registry.register(Registries.ITEM, Ids.of("road_surveyor"), new RoadSurveyorItem(Reg.item(Ids.of("road_surveyor")).maxCount(1)));

        ItemGroup group = FabricItemGroup.builder()
                .icon(() -> {
                    ItemStack icon = new ItemStack(CarType.SPORTS.item);
                    Data.putInt(icon, "Color", 14);
                    return icon;
                })
                .displayName(Text.translatable("itemGroup.motorworks.cars"))
                .entries((context, entries) -> {
                    for (ToolItem tool : TOOLS) {
                        entries.add(tool);
                    }
                    for (CarType type : CarType.values()) {
                        if (type.design != null) {
                            continue;                               // showroom cars have tabs of their own, by decade
                        }
                        if (!type.isPaintable()) {
                            ItemStack stack = new ItemStack(type.item);
                            Data.putInt(stack, "Color", type.defaultColor);
                            entries.add(stack);
                            continue;
                        }
                        // each model in its model years (oldest first), then the modern version in every colour
                        for (int era : Dealer.eras(type)) {
                            entries.add(CarItem.create(type, type.defaultColor, CarSpec.withEra(CarSpec.DEFAULT, era)));
                        }
                        for (int color = 0; color < Palette.DYES; color++) {
                            if (color != type.defaultColor) {
                                entries.add(CarItem.create(type, color, CarSpec.DEFAULT));
                            }
                        }
                    }
                    for (UpgradeKitItem kit : KITS) {
                        entries.add(kit);
                    }
                    for (TrailerType tt : TrailerType.values()) {
                        entries.add(tt.item);
                    }
                    entries.add(ROAD_SURVEYOR);
                    entries.add(BLANK_CD);
                    entries.add(CD_PLAYER);
                    entries.add(PORTABLE_CD_PLAYER);
                    entries.add(POLICE_LAPTOP);
                    entries.add(FUEL_TANK);
                    entries.add(GAS_PUMP);
                    entries.add(PLAIN_GAS_PUMP);
                    entries.add(FUEL_HATCH);
                    entries.add(FOSSIL_FUEL_ORE);
                    entries.add(DEEPSLATE_FOSSIL_FUEL_ORE);
                    entries.add(FOSSIL_FUEL);
                    entries.add(FUEL);
                    entries.add(GASOLINE_BUCKET);
                    entries.add(FUEL_BLOCK_ITEM);
                    entries.add(FUEL_LINE_TOOL);
                    entries.add(LICENSE_PLATE);
                    entries.add(GAS_CAN);
                    ItemStack fullCan = new ItemStack(GAS_CAN);
                    com.motorworks.fuel.GasCanItem.setFuel(fullCan, com.motorworks.fuel.GasCanItem.CAPACITY);
                    entries.add(fullCan);
                })
                .build();
        Registry.register(Registries.ITEM_GROUP, Ids.of("cars"), group);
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
            java.util.List<net.minecraft.util.math.BlockPos> list = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) {
                list.add(buf.readBlockPos());
            }
            server.execute(() -> Smash.blocks(player, list));
        });
        Net.onServer(SPRAY_PACKET, (server, player, buf) -> {
            boolean off = buf.readBoolean();
            int color = buf.readVarInt();
            server.execute(() -> {
                ItemStack s = player.getStackInHand(off ? net.minecraft.util.Hand.OFF_HAND : net.minecraft.util.Hand.MAIN_HAND);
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
                        if (!player.getInventory().insertStack(lap)) {
                            player.dropItem(lap, false);
                        }
                    }
                }
            });
        });

        Net.onServer(BURN_PACKET, (server, player, buf) -> {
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

        // Road maps follow players around: on joining, changing dimension and respawning.
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                server.execute(() -> {
                    RoadNetwork.syncTo(handler.getPlayer());
                    MotorRules.tell(handler.getPlayer());
                }));
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) ->
                RoadNetwork.syncTo(player));
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                RoadNetwork.syncTo(newPlayer));

        Net.onServer(PLATE_ITEM_PACKET, (server, player, buf) -> {
            boolean off = buf.readBoolean();
            String text = buf.readString(32);
            int style = buf.readVarInt();
            server.execute(() -> {
                net.minecraft.item.ItemStack s = player.getStackInHand(off ? net.minecraft.util.Hand.OFF_HAND : net.minecraft.util.Hand.MAIN_HAND);
                if (s.getItem() instanceof LicensePlateItem) {
                    LicensePlateItem.set(s, text, style);
                }
            });
        });
        Net.onServer(PLATE_PACKET, (server, player, buf) -> {
            int id = buf.readVarInt();
            String text = buf.readString(32);
            int style = buf.readVarInt();
            server.execute(() -> {
                if (player.getEntityWorld().getEntityById(id) instanceof CarEntity car && car.squaredDistanceTo(player) < 10 * 10 && car.allows(player)) {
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
                if (player.getEntityWorld().getEntityById(id) instanceof CarEntity car) {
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
