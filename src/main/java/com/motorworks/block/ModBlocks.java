package com.motorworks.block;

import com.motorworks.mc.Reg;
import net.minecraft.item.tooltip.TooltipType;
import com.motorworks.mc.Data;
import com.motorworks.mc.Ids;
import com.motorworks.Motorworks;
import com.motorworks.fuel.FuelFluid;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

import java.util.ArrayList;
import java.util.List;

/** Roads, roadside furniture and garage equipment. (Their models, recipes and names come from tools/blocks.py.) */
public final class ModBlocks {
    /** In the order they're shown in the creative tab. */
    public static final List<Item> ITEMS = new ArrayList<>();
    public static Block PAVING_SLAB, ASPHALT;
    public static EvChargerBlock CHARGER;
    public static BlockEntityType<OilDrumBlock.Entity> DRUM_ENTITY;
    public static BlockEntityType<ToolChestBlock.Entity> TOOL_CHEST_ENTITY;
    public static BlockEntityType<BoomGateBlock.Entity> GATE_ENTITY;
    public static BlockEntityType<CarLiftBlock.Entity> LIFT_ENTITY;
    public static BlockEntityType<TurntableBlock.Entity> TURNTABLE_ENTITY;
    public static BlockEntityType<EvChargerBlock.Entity> CHARGER_ENTITY;
    public static Item PAINT_ROLLER, REPAIR_KIT;

    private ModBlocks() {
    }

    private static AbstractBlock.Settings of(MapColor color, float hard, float blast, BlockSoundGroup sound) {
        return Reg.block(Ids.of(now), AbstractBlock.Settings.create()).mapColor(color).strength(hard, blast).sounds(sound);
    }

    private static AbstractBlock.Settings stone(MapColor color) {
        return of(color, 1.6f, 6f, BlockSoundGroup.STONE).requiresTool();
    }

    private static AbstractBlock.Settings metal(MapColor color) {
        return of(color, 2.0f, 6f, BlockSoundGroup.METAL);
    }

    private static AbstractBlock.Settings light(MapColor color) {       // plastic and rubber: comes up in one go
        return of(color, 0.3f, 0.5f, BlockSoundGroup.WOOL).nonOpaque();
    }

    private static String now;

    /** Settings made from here on are for this block. */
    private static String name(String id) {
        now = id;
        return id;
    }

    private static <B extends Block> B add(String id, B block) {
        Identifier key = Ids.of(id);
        Registry.register(Registries.BLOCK, key, block);
        ITEMS.add(Registry.register(Registries.ITEM, key, new Info(block, Reg.blockItem(key))));
        return block;
    }

    private static <T extends BlockEntity> BlockEntityType<T> entity(String id, FabricBlockEntityTypeBuilder.Factory<T> make, Block... blocks) {
        return Registry.register(Registries.BLOCK_ENTITY_TYPE, Ids.of(id), FabricBlockEntityTypeBuilder.create(make, blocks).build());
    }

    public static void register() {
        // ---- roads
        ASPHALT = add(name("asphalt"), new AsphaltBlock(stone(MapColor.GRAY)));
        add(name("asphalt_slab"), new SlabBlock(stone(MapColor.GRAY)));
        add(name("asphalt_stairs"), new StairsBlock(ASPHALT.getDefaultState(), stone(MapColor.GRAY)) {
        });
        add(name("asphalt_ramp"), RampBlock.of(stone(MapColor.GRAY).nonOpaque(), RampBlock.HALVES));
        add(name("gentle_asphalt_ramp"), RampBlock.of(stone(MapColor.GRAY).nonOpaque(), RampBlock.QUARTERS));
        add(name("paving"), new Block(stone(MapColor.LIGHT_GRAY)));
        PAVING_SLAB = add(name("paving_slab"), new SlabBlock(stone(MapColor.LIGHT_GRAY)));
        add(name("kerb"), new KerbBlock(stone(MapColor.LIGHT_GRAY)));
        add(name("manhole"), new Block(stone(MapColor.GRAY)));
        add(name("storm_drain"), new Block(stone(MapColor.GRAY)));
        add(name("speed_bump"), new AxisBlock(light(MapColor.YELLOW), Shapes.box(0, 0, 3, 16, 2.6, 13), Direction.DOWN));
        add(name("wheel_stop"), new AxisBlock(stone(MapColor.LIGHT_GRAY).nonOpaque(), Shapes.box(1, 0, 5, 15, 3.2, 11), Direction.DOWN));
        add(name("road_reflector"), new AxisBlock(light(MapColor.ORANGE).luminance(s -> 4), Shapes.box(6, 0, 6, 10, 1.3, 10), Direction.DOWN) {
            @Override
            @SuppressWarnings("deprecation")
            public VoxelShape getCollisionShape(BlockState state, BlockView world, net.minecraft.util.math.BlockPos pos, net.minecraft.block.ShapeContext context) {
                return net.minecraft.util.shape.VoxelShapes.empty();
            }
        });
        // ---- roadside
        add(name("traffic_cone"), new Shaped(light(MapColor.ORANGE), Shapes.box(3, 0, 3, 13, 13.8, 13)));
        add(name("traffic_barrel"), new Shaped(light(MapColor.ORANGE), Shapes.box(2, 0, 2, 14, 15.8, 14)));
        add(name("road_barricade"), new FacingBlock(of(MapColor.ORANGE, 0.5f, 1f, BlockSoundGroup.WOOD).nonOpaque().luminance(s -> 5), Shapes.box(0.3, 0, 4, 15.7, 15.6, 12)));
        add(name("jersey_barrier"), new LinkedBlock(stone(MapColor.LIGHT_GRAY).strength(3f, 12f).nonOpaque(), 4.5, 16));
        add(name("guardrail"), new LinkedBlock(metal(MapColor.IRON_GRAY).nonOpaque(), 2.2, 12));
        add(name("bollard"), new BollardBlock(metal(MapColor.IRON_GRAY).nonOpaque()));
        add(name("street_lamp"), new StreetLampBlock(metal(MapColor.IRON_GRAY).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)
                .luminance(s -> s.get(StreetLampBlock.LIT) && s.get(StreetLampBlock.PART) == 3 ? 15 : 0)));
        add(name("traffic_light"), new TrafficLightBlock(metal(MapColor.BLACK).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)
                .luminance(s -> s.get(TrafficLightBlock.PART) == 2 && s.get(TrafficLightBlock.SIGNAL) != 4 ? 7 : 0)
                .emissiveLighting((s, w, p) -> s.get(TrafficLightBlock.PART) == 2 && s.get(TrafficLightBlock.SIGNAL) != 4)));
        add(name("road_sign"), new RoadSignBlock(metal(MapColor.IRON_GRAY).strength(1f).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
        BoomGateBlock gate = add(name("boom_gate"), new BoomGateBlock(metal(MapColor.YELLOW).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
        // ---- garage
        add(name("garage_floor"), new Block(stone(MapColor.WHITE)));
        add(name("diamond_plate"), new Block(metal(MapColor.IRON_GRAY)));
        add(name("diamond_plate_slab"), new SlabBlock(metal(MapColor.IRON_GRAY)));
        add(name("corrugated_metal"), new Block(metal(MapColor.IRON_GRAY)));
        add(name("corrugated_metal_slab"), new SlabBlock(metal(MapColor.IRON_GRAY)));
        add(name("garage_door"), new GarageDoorBlock(metal(MapColor.WHITE).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
        add(name("shop_light"), new AxisBlock.Light(metal(MapColor.WHITE).strength(0.6f).nonOpaque().luminance(s -> s.get(AxisBlock.Light.LIT) ? 15 : 0), Shapes.box(0.5, 13.2, 5.5, 15.5, 16, 10.5)));
        CarLiftBlock lift = add(name("car_lift"), new CarLiftBlock(metal(MapColor.IRON_GRAY).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
        TurntableBlock turntable = add(name("turntable"), new TurntableBlock(metal(MapColor.IRON_GRAY).nonOpaque().luminance(s -> 6).pistonBehavior(PistonBehavior.BLOCK)));
        ToolChestBlock chest = add(name("tool_chest"), new ToolChestBlock(metal(MapColor.RED).nonOpaque()));
        OilDrumBlock drum = add(name("oil_drum"), new OilDrumBlock(metal(MapColor.BLUE).nonOpaque()));
        EvChargerBlock charger = CHARGER = add(name("ev_charger"), new EvChargerBlock(metal(MapColor.WHITE).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)
                .luminance(s -> s.get(EvChargerBlock.CHARGING) ? 6 : 3)));
        add(name("tyre_stack"), new TyreStackBlock(light(MapColor.BLACK)));

        PAINT_ROLLER = Registry.register(Registries.ITEM, Ids.of("road_paint_roller"), new RoadPaintRollerItem(Reg.item(Ids.of("road_paint_roller")).maxCount(1)));
        REPAIR_KIT = Registry.register(Registries.ITEM, Ids.of("repair_kit"), new Item(Reg.item(Ids.of("repair_kit")).maxCount(16)) {
            @Override
            public void appendTooltip(ItemStack stack, Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent shown, java.util.function.Consumer<Text> tooltip, TooltipType tip) {
                tooltip.accept(Text.literal("Right-click a car to repair half its damage").formatted(Formatting.GRAY));
            }
        });
        ITEMS.add(1, PAINT_ROLLER);
        ITEMS.add(REPAIR_KIT);

        GATE_ENTITY = entity("boom_gate", BoomGateBlock.Entity::new, gate);
        LIFT_ENTITY = entity("car_lift", CarLiftBlock.Entity::new, lift);
        TURNTABLE_ENTITY = entity("turntable", TurntableBlock.Entity::new, turntable);
        TOOL_CHEST_ENTITY = entity("tool_chest", ToolChestBlock.Entity::new, chest);
        DRUM_ENTITY = entity("oil_drum", OilDrumBlock.Entity::new, drum);
        CHARGER_ENTITY = entity("ev_charger", EvChargerBlock.Entity::new, charger);

        // fuel, as other mods' pipes see it: any block of the big tank will do
        FluidStorage.SIDED.registerForBlockEntity((be, side) -> new FuelFluid(be), DRUM_ENTITY);
        FluidStorage.SIDED.registerForBlocks((world, pos, state, be, side) ->
                world.getBlockEntity(com.motorworks.fuel.FuelTankBlock.master(pos, state)) instanceof com.motorworks.fuel.FuelTankBlockEntity t ? new FuelFluid(t) : null, Motorworks.FUEL_TANK_BLOCK);

    }

    /** The creative tab (after the cars' own). */
    public static void registerTab() {
        Registry.register(Registries.ITEM_GROUP, Ids.of("blocks"), FabricItemGroup.builder()
                .icon(() -> new ItemStack(Registries.ITEM.get(Ids.of("traffic_cone"))))
                .displayName(Text.translatable("itemGroup.motorworks.blocks"))
                .entries((context, entries) -> {
                    ITEMS.forEach(entries::add);
                    entries.add(Motorworks.GAS_PUMP);
                    entries.add(Motorworks.PLAIN_GAS_PUMP);
                    entries.add(Motorworks.FUEL_TANK);
                    entries.add(Motorworks.FUEL_HATCH);
                    entries.add(Motorworks.FUEL_LINE_TOOL);
                    entries.add(Motorworks.CD_PLAYER);
                })
                .build());
    }

    /** Whatever its shape is, and that's all there is to it. */
    private static class Shaped extends Block {
        private final VoxelShape shape;

        Shaped(Settings settings, VoxelShape shape) {
            super(settings);
            this.shape = shape;
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getOutlineShape(BlockState state, BlockView world, net.minecraft.util.math.BlockPos pos, net.minecraft.block.ShapeContext context) {
            return shape;
        }
    }

    /** A block item that says what it's for, if its translation has something to say. */
    private static class Info extends BlockItem {
        Info(Block block, Settings settings) {
            super(block, settings);
        }

        @Override
        public void appendTooltip(ItemStack stack, Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent shown, java.util.function.Consumer<Text> tooltip, TooltipType tip) {
            super.appendTooltip(stack, context, shown, tooltip, tip);
            if (Data.of(stack) != null && Data.of(stack).getDouble("Fuel", 0.0) > 0) {
                tooltip.accept(Text.literal(com.motorworks.fuel.Fuel.format(Data.of(stack).getDouble("Fuel", 0.0)) + " L of fuel").formatted(Formatting.GOLD));
            }
            String key = getTranslationKey() + ".tooltip";
            if (Language.getInstance().hasTranslation(key)) {
                StringBuilder line = new StringBuilder();
                for (String word : Language.getInstance().get(key).split(" ")) {
                    if (line.length() + word.length() > 42) {
                        tooltip.accept(Text.literal(line.toString()).formatted(Formatting.GRAY));
                        line.setLength(0);
                    }
                    line.append(line.length() == 0 ? "" : " ").append(word);
                }
                tooltip.accept(Text.literal(line.toString()).formatted(Formatting.GRAY));
            }
        }
    }
}
