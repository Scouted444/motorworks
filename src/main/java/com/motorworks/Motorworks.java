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
                        for (int color = 0; color < Palette.NAMES.length; color++) {
                            ItemStack stack = new ItemStack(type.item);
                            stack.getOrCreateNbt().putInt("Color", color);
                            entries.add(stack);
                        }
                    }
                })
                .build();
        Registry.register(Registries.ITEM_GROUP, new Identifier(MOD_ID, "cars"), group);

        ServerPlayNetworking.registerGlobalReceiver(HORN_PACKET, (server, player, handler, buf, responseSender) ->
                server.execute(() -> {
                    if (player.getVehicle() instanceof CarEntity car && car.getControllingPassenger() == player) {
                        car.honk();
                    }
                }));
    }
}
