package com.motorworks.compat;

import com.motorworks.mc.Ids;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.motorworks.CarEntity;
import com.motorworks.CarSpec;
import com.motorworks.TrailerEntity;
import com.motorworks.block.EvChargerBlock;
import com.motorworks.block.OilDrumBlock;
import com.motorworks.fuel.Fuel;
import com.motorworks.fuel.FuelStore;
import com.motorworks.fuel.FuelTankBlock;
import com.motorworks.fuel.FuelTankBlockEntity;
import com.motorworks.fuel.GasPumpBlock;
import com.motorworks.fuel.GasPumpBlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** What Jade says when you look at a car (fuel, condition, plate) or at a tank, drum, pump or charger. */
public class JadeCompat implements IWailaPlugin {
    private static Identifier id(String s) {
        return Ids.of("motorworks", s);
    }

    @Override
    public void register(IWailaCommonRegistration reg) {
        Store store = new Store();
        reg.registerBlockDataProvider(store, FuelTankBlockEntity.class);
        reg.registerBlockDataProvider(store, OilDrumBlock.Entity.class);
        reg.registerBlockDataProvider(store, EvChargerBlock.Entity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration reg) {
        reg.registerEntityComponent(new Car(), CarEntity.class);
        reg.registerEntityComponent(new Trailer(), TrailerEntity.class);
        Store store = new Store();
        reg.registerBlockComponent(store, FuelTankBlock.class);
        reg.registerBlockComponent(store, OilDrumBlock.class);
        reg.registerBlockComponent(store, GasPumpBlock.class);
        reg.registerBlockComponent(store, EvChargerBlock.class);
    }

    private static Component line(String what, String value, ChatFormatting color) {
        return Component.literal(what + ": ").withStyle(ChatFormatting.GRAY).append(Component.literal(value).withStyle(color));
    }

    private static final class Car implements IEntityComponentProvider {
        @Override
        public Identifier getUid() {
            return id("car");
        }

        @Override
        public void appendTooltip(ITooltip tip, EntityAccessor accessor, IPluginConfig config) {
            Entity e = accessor.getEntity();
            if (!(e instanceof CarEntity car)) {
                return;
            }
            tip.add(Component.literal(CarSpec.ERA_NAMES[car.getEra()] + " model, plate " + car.getPlate()).withStyle(ChatFormatting.GRAY));
            if (!car.getCarType().sail) {
                double f = car.getFuel() / Math.max(1, car.fuelCapacity());
                tip.add(line(car.isElectric() ? "Charge" : "Fuel", Fuel.format(car.getFuel()) + " / " + (int) car.fuelCapacity() + (car.isElectric() ? "" : " L"),
                        f < 0.15 ? ChatFormatting.RED : ChatFormatting.WHITE));
            }
            float c = car.getCondition();
            if (c < 100f) {
                tip.add(line("Condition", Math.round(c) + "%", c < 25f ? ChatFormatting.RED : c < 50f ? ChatFormatting.YELLOW : ChatFormatting.WHITE));
            }
        }
    }

    private static final class Trailer implements IEntityComponentProvider {
        @Override
        public Identifier getUid() {
            return id("trailer");
        }

        @Override
        public void appendTooltip(ITooltip tip, EntityAccessor accessor, IPluginConfig config) {
            if (accessor.getEntity() instanceof TrailerEntity t) {
                CarEntity car = t.towingCar();
                tip.add(Component.literal(car == null ? "Not hitched" : "Hitched to a " + car.modelText().getString()).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    private static final class Store implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        @Override
        public Identifier getUid() {
            return id("fuel");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            BlockEntity be = accessor.getBlockEntity();
            if (be instanceof FuelStore s) {
                data.putDouble("MotorworksFuel", s.getFuel());
            } else if (be instanceof EvChargerBlock.Entity c) {
                data.putLong("MotorworksEnergy", c.energy);
            }
        }

        @Override
        public void appendTooltip(ITooltip tip, BlockAccessor accessor, IPluginConfig config) {
            BlockState state = accessor.getBlockState();
            BlockEntity be = accessor.getBlockEntity();
            Level world = accessor.getLevel();
            BlockPos pos = accessor.getPosition();
            if (world == null) {
                return;
            }
            if (state.getBlock() instanceof FuelTankBlock) {
                be = world.getBlockEntity(FuelTankBlock.master(pos, state));
            } else if (state.getBlock() instanceof GasPumpBlock) {
                be = world.getBlockEntity(GasPumpBlock.lower(pos, state));
            }
            CompoundTag data = accessor.getServerData();
            if (be instanceof FuelStore s) {
                double f = data.contains("MotorworksFuel") ? data.getDoubleOr("MotorworksFuel", 0.0) : s.getFuel();
                tip.add(line("Fuel", Fuel.format(f) + " / " + (int) s.fuelCapacity() + " L", ChatFormatting.WHITE));
            } else if (be instanceof GasPumpBlockEntity p) {
                tip.add(p.getTanks().isEmpty() ? Component.literal("No fuel line").withStyle(ChatFormatting.RED)
                        : line("Tanks linked", String.valueOf(p.getTanks().size()), ChatFormatting.WHITE));
                if (p.getCarId() >= 0) {
                    tip.add(line(p.isPumping() ? "Pumping" : "Pumped", Fuel.format(p.getPumped()) + " L", ChatFormatting.GOLD));
                }
            } else if (state.getBlock() instanceof EvChargerBlock) {
                tip.add(Component.literal(state.getValue(EvChargerBlock.CHARGING) ? "Charging" : "Ready").withStyle(state.getValue(EvChargerBlock.CHARGING) ? ChatFormatting.GREEN : ChatFormatting.GRAY));
                if (data.getLongOr("MotorworksEnergy", 0L) > 0) {
                    tip.add(line("Energy", data.getLongOr("MotorworksEnergy", 0L) + " / " + EvChargerBlock.Entity.ENERGY_CAPACITY + " E", ChatFormatting.WHITE));
                }
            }
        }
    }
}
