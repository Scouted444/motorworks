package com.motorworks.block;

import com.motorworks.mc.Reg;
import com.motorworks.mc.Data;
import com.motorworks.mc.Ids;
import com.motorworks.Motorworks;
import com.motorworks.fuel.FuelFluid;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.VoxelShape;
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

    private static BlockBehaviour.Properties of(MapColor color, float hard, float blast, net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> sound) {
        return Reg.block(Ids.of(now), BlockBehaviour.Properties.of()).mapColor(color).strength(hard, blast).sound(sound);
    }

    private static BlockBehaviour.Properties stone(MapColor color) {
        return of(color, 1.6f, 6f, BlockSoundSets.STONE).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties metal(MapColor color) {
        return of(color, 2.0f, 6f, BlockSoundSets.METAL);
    }

    private static BlockBehaviour.Properties light(MapColor color) {       // plastic and rubber: comes up in one go
        return of(color, 0.3f, 0.5f, BlockSoundSets.WOOL).noOcclusion();
    }

    private static String now;

    /** Settings made from here on are for this block. */
    private static String name(String id) {
        now = id;
        return id;
    }

    private static <B extends Block> B add(String id, B block) {
        Identifier key = Ids.of(id);
        Registry.register(BuiltInRegistries.BLOCK, key, block);
        ITEMS.add(Registry.register(BuiltInRegistries.ITEM, key, new Info(block, Reg.blockItem(key))));
        return block;
    }

    private static <T extends BlockEntity> BlockEntityType<T> entity(String id, FabricBlockEntityTypeBuilder.Factory<T> make, Block... blocks) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Ids.of(id), FabricBlockEntityTypeBuilder.create(make, blocks).build());
    }

    public static void register() {
        // ---- roads
        ASPHALT = add(name("asphalt"), new AsphaltBlock(stone(MapColor.COLOR_GRAY)));
        add(name("asphalt_slab"), new SlabBlock(stone(MapColor.COLOR_GRAY)));
        add(name("asphalt_stairs"), new StairBlock(ASPHALT.defaultBlockState(), stone(MapColor.COLOR_GRAY)) {
        });
        add(name("asphalt_ramp"), RampBlock.of(stone(MapColor.COLOR_GRAY).noOcclusion(), RampBlock.HALVES));
        add(name("gentle_asphalt_ramp"), RampBlock.of(stone(MapColor.COLOR_GRAY).noOcclusion(), RampBlock.QUARTERS));
        add(name("paving"), new Block(stone(MapColor.COLOR_LIGHT_GRAY)));
        PAVING_SLAB = add(name("paving_slab"), new SlabBlock(stone(MapColor.COLOR_LIGHT_GRAY)));
        add(name("kerb"), new KerbBlock(stone(MapColor.COLOR_LIGHT_GRAY)));
        add(name("manhole"), new Block(stone(MapColor.COLOR_GRAY)));
        add(name("storm_drain"), new Block(stone(MapColor.COLOR_GRAY)));
        add(name("speed_bump"), new AxisBlock(light(MapColor.COLOR_YELLOW), Boxes.box(0, 0, 3, 16, 2.6, 13), Direction.DOWN));
        add(name("wheel_stop"), new AxisBlock(stone(MapColor.COLOR_LIGHT_GRAY).noOcclusion(), Boxes.box(1, 0, 5, 15, 3.2, 11), Direction.DOWN));
        add(name("road_reflector"), new AxisBlock(light(MapColor.COLOR_ORANGE).lightLevel(s -> 4), Boxes.box(6, 0, 6, 10, 1.3, 10), Direction.DOWN) {
            @Override
            @SuppressWarnings("deprecation")
            public VoxelShape getCollisionShape(BlockState state, BlockGetter world, net.minecraft.core.BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
                return net.minecraft.world.phys.shapes.Shapes.empty();
            }
        });
        // ---- roadside
        add(name("traffic_cone"), new Shaped(light(MapColor.COLOR_ORANGE), Boxes.box(3, 0, 3, 13, 13.8, 13)));
        add(name("traffic_barrel"), new Shaped(light(MapColor.COLOR_ORANGE), Boxes.box(2, 0, 2, 14, 15.8, 14)));
        add(name("road_barricade"), new FacingBlock(of(MapColor.COLOR_ORANGE, 0.5f, 1f, BlockSoundSets.WOOD).noOcclusion().lightLevel(s -> 5), Boxes.box(0.3, 0, 4, 15.7, 15.6, 12)));
        add(name("jersey_barrier"), new LinkedBlock(stone(MapColor.COLOR_LIGHT_GRAY).strength(3f, 12f).noOcclusion(), 4.5, 16));
        add(name("guardrail"), new LinkedBlock(metal(MapColor.METAL).noOcclusion(), 2.2, 12));
        add(name("bollard"), new BollardBlock(metal(MapColor.METAL).noOcclusion()));
        add(name("street_lamp"), new StreetLampBlock(metal(MapColor.METAL).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
                .lightLevel(s -> s.getValue(StreetLampBlock.LIT) && s.getValue(StreetLampBlock.PART) == 3 ? 15 : 0)));
        add(name("traffic_light"), new TrafficLightBlock(metal(MapColor.COLOR_BLACK).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
                .lightLevel(s -> s.getValue(TrafficLightBlock.PART) == 2 && s.getValue(TrafficLightBlock.SIGNAL) != 4 ? 7 : 0)
                .emissiveRendering(s -> s.getValue(TrafficLightBlock.PART) == 2 && s.getValue(TrafficLightBlock.SIGNAL) != 4)));
        add(name("road_sign"), new RoadSignBlock(metal(MapColor.METAL).strength(1f).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)));
        BoomGateBlock gate = add(name("boom_gate"), new BoomGateBlock(metal(MapColor.COLOR_YELLOW).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)));
        // ---- garage
        add(name("garage_floor"), new Block(stone(MapColor.SNOW)));
        add(name("diamond_plate"), new Block(metal(MapColor.METAL)));
        add(name("diamond_plate_slab"), new SlabBlock(metal(MapColor.METAL)));
        add(name("corrugated_metal"), new Block(metal(MapColor.METAL)));
        add(name("corrugated_metal_slab"), new SlabBlock(metal(MapColor.METAL)));
        add(name("garage_door"), new GarageDoorBlock(metal(MapColor.SNOW).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)));
        add(name("shop_light"), new AxisBlock.Light(metal(MapColor.SNOW).strength(0.6f).noOcclusion().lightLevel(s -> s.getValue(AxisBlock.Light.LIT) ? 15 : 0), Boxes.box(0.5, 13.2, 5.5, 15.5, 16, 10.5)));
        CarLiftBlock lift = add(name("car_lift"), new CarLiftBlock(metal(MapColor.METAL).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)));
        TurntableBlock turntable = add(name("turntable"), new TurntableBlock(metal(MapColor.METAL).noOcclusion().lightLevel(s -> 6).pushReaction(PushReaction.IMMOVEABLE)));
        ToolChestBlock chest = add(name("tool_chest"), new ToolChestBlock(metal(MapColor.COLOR_RED).noOcclusion()));
        OilDrumBlock drum = add(name("oil_drum"), new OilDrumBlock(metal(MapColor.COLOR_BLUE).noOcclusion()));
        EvChargerBlock charger = CHARGER = add(name("ev_charger"), new EvChargerBlock(metal(MapColor.SNOW).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
                .lightLevel(s -> s.getValue(EvChargerBlock.CHARGING) ? 6 : 3)));
        add(name("tyre_stack"), new TyreStackBlock(light(MapColor.COLOR_BLACK)));

        PAINT_ROLLER = Registry.register(BuiltInRegistries.ITEM, Ids.of("road_paint_roller"), new RoadPaintRollerItem(Reg.item(Ids.of("road_paint_roller")).stacksTo(1)));
        REPAIR_KIT = Registry.register(BuiltInRegistries.ITEM, Ids.of("repair_kit"), new Item(Reg.item(Ids.of("repair_kit")).stacksTo(16)) {
            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
                tooltip.accept(Component.literal("Right-click a car to repair half its damage").withStyle(ChatFormatting.GRAY));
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
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Ids.of("blocks"), FabricCreativeModeTab.builder()
                .icon(() -> new ItemStack(BuiltInRegistries.ITEM.getValue(Ids.of("traffic_cone"))))
                .title(Component.translatable("itemGroup.motorworks.blocks"))
                .displayItems((context, entries) -> {
                    ITEMS.forEach(entries::accept);
                    entries.accept(Motorworks.GAS_PUMP);
                    entries.accept(Motorworks.PLAIN_GAS_PUMP);
                    entries.accept(Motorworks.FUEL_TANK);
                    entries.accept(Motorworks.FUEL_HATCH);
                    entries.accept(Motorworks.FUEL_LINE_TOOL);
                    entries.accept(Motorworks.CD_PLAYER);
                })
                .build());
    }

    /** Whatever its shape is, and that's all there is to it. */
    private static class Shaped extends Block {
        private final VoxelShape shape;

        Shaped(Properties settings, VoxelShape shape) {
            super(settings);
            this.shape = shape;
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState state, BlockGetter world, net.minecraft.core.BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
            return shape;
        }
    }

    /** A block item that says what it's for, if its translation has something to say. */
    private static class Info extends BlockItem {
        Info(Block block, Properties settings) {
            super(block, settings);
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
            super.appendHoverText(stack, context, shown, tooltip, tip);
            if (Data.of(stack) != null && Data.of(stack).getDoubleOr("Fuel", 0.0) > 0) {
                tooltip.accept(Component.literal(com.motorworks.fuel.Fuel.format(Data.of(stack).getDoubleOr("Fuel", 0.0)) + " L of fuel").withStyle(ChatFormatting.GOLD));
            }
            String key = getDescriptionId() + ".tooltip";
            if (Language.getInstance().has(key)) {
                StringBuilder line = new StringBuilder();
                for (String word : Language.getInstance().getOrDefault(key).split(" ")) {
                    if (line.length() + word.length() > 42) {
                        tooltip.accept(Component.literal(line.toString()).withStyle(ChatFormatting.GRAY));
                        line.setLength(0);
                    }
                    line.append(line.length() == 0 ? "" : " ").append(word);
                }
                tooltip.accept(Component.literal(line.toString()).withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
