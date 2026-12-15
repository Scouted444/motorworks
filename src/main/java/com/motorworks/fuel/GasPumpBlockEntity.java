package com.motorworks.fuel;

import com.motorworks.CarEntity;
import com.motorworks.Motorworks;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * A gas pump: which Fuel Tanks it's linked to (with the Fuel Line Tool), and the car it's filling right now. Fuel flows
 * at 10 litres a second until the car is full, the tanks run dry or the car drives off.
 */
public class GasPumpBlockEntity extends BlockEntity {
    public static final int MAX_LINKS = 6;
    public static final double MAX_DISTANCE = 32;
    public static final double RATE = 0.5;          // litres per tick
    /** Pumps loaded on this client (to draw fuel lines and hoses). */
    public static final Set<GasPumpBlockEntity> CLIENT = Collections.newSetFromMap(new WeakHashMap<>());

    private final List<BlockPos> tanks = new ArrayList<>();
    private int carId = -1;
    private double pumped;

    public GasPumpBlockEntity(BlockPos pos, BlockState state) {
        super(Motorworks.GAS_PUMP_ENTITY, pos, state);
    }

    public List<BlockPos> getTanks() {
        return tanks;
    }

    public int getCarId() {
        return carId;
    }

    public double getPumped() {
        return pumped;
    }

    public boolean isPumping() {
        return carId >= 0;
    }

    /** Links or unlinks a tank (its part-0 position). Returns a message for the player. */
    public String toggleLink(BlockPos tank) {
        if (tanks.remove(tank)) {
            sync();
            return "Fuel line removed";
        }
        if (tanks.size() >= MAX_LINKS) {
            return "A pump can take fuel lines from up to " + MAX_LINKS + " tanks";
        }
        if (!tank.isWithinDistance(pos, MAX_DISTANCE)) {
            return "That tank is too far away (fuel lines reach " + (int) MAX_DISTANCE + " blocks)";
        }
        tanks.add(tank);
        sync();
        return "Fuel line connected (" + tanks.size() + " tank" + (tanks.size() == 1 ? "" : "s") + ")";
    }

    public void clearLinks() {
        tanks.clear();
        sync();
    }

    /** All the fuel in the linked tanks. */
    public double available() {
        double sum = 0;
        for (FuelTankBlockEntity t : linked()) {
            sum += t.getFuel();
        }
        return sum;
    }

    private List<FuelTankBlockEntity> linked() {
        List<FuelTankBlockEntity> out = new ArrayList<>();
        if (world == null) {
            return out;
        }
        tanks.removeIf(p -> world.isChunkLoaded(p) && !(world.getBlockEntity(p) instanceof FuelTankBlockEntity));
        for (BlockPos p : tanks) {
            if (world.isChunkLoaded(p) && world.getBlockEntity(p) instanceof FuelTankBlockEntity t) {
                out.add(t);
            }
        }
        return out;
    }

    /** Takes up to {@code litres} from the linked tanks. */
    public double draw(double litres) {
        double got = 0;
        for (FuelTankBlockEntity t : linked()) {
            if (got >= litres) {
                break;
            }
            got += t.drain(litres - got);
        }
        return got;
    }

    private void nozzle(boolean out) {
        BlockState state = world.getBlockState(pos);
        if (state.isOf(Motorworks.GAS_PUMP_BLOCK) && state.get(GasPumpBlock.FUELING) != out) {
            world.setBlockState(pos, state.with(GasPumpBlock.FUELING, out), 3);
        }
    }

    public void start(CarEntity car) {
        carId = car.getId();
        nozzle(true);
        pumped = 0;
        world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.BLOCKS, 0.7f, 1.4f);
        sync();
    }

    public void stop() {
        if (carId >= 0 && world != null) {
            world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 0.7f, 1.4f);
        }
        carId = -1;
        if (world != null && !world.isClient) {
            nozzle(false);
        }
        sync();
    }

    public static void tick(World world, BlockPos pos, BlockState state, GasPumpBlockEntity be) {
        if (world.isClient) {
            return;
        }
        if (be.carId >= 0) {
            Entity e = world.getEntityById(be.carId);
            if (!(e instanceof CarEntity car) || !car.isAlive() || car.squaredDistanceTo(pos.toCenterPos()) > 7 * 7) {
                be.stop();                                       // the car drove off
            } else {
                double want = Math.min(RATE, car.fuelCapacity() - car.getFuel());
                double got = want > 0.001 ? be.draw(want) : 0;
                car.setFuel(car.getFuel() + got);
                be.pumped += got;
                if (got < 0.001) {
                    be.stop();                                   // full, or the tanks ran dry
                } else if (world.getTime() % 10 == 0) {
                    world.playSound(null, pos, SoundEvents.BLOCK_WATER_AMBIENT, SoundCategory.BLOCKS, 0.25f, 1.6f);
                }
            }
        }
        if (be.carId >= 0 && world.getTime() % 5 == 0) {          // keep the pump's display counting up for everyone
            be.markDirty();
            world.updateListeners(pos, state, state, 3);
        }
    }

    private void sync() {
        markDirty();
        if (world != null && !world.isClient) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 3);
        }
    }

    @Override
    public void setWorld(World world) {
        super.setWorld(world);
        if (world.isClient) {
            CLIENT.add(this);
        }
    }

    @Override
    public void markRemoved() {
        super.markRemoved();
        CLIENT.remove(this);
    }

    @Override
    protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        NbtList list = new NbtList();
        for (BlockPos p : tanks) {
            list.add(NbtHelper.fromBlockPos(p));
        }
        nbt.put("Tanks", list);
        nbt.putInt("Car", carId);
        nbt.putDouble("Pumped", pumped);
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        tanks.clear();
        NbtList list = nbt.getList("Tanks", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            tanks.add(NbtHelper.toBlockPos(list.getCompound(i)));
        }
        carId = nbt.contains("Car") ? nbt.getInt("Car") : -1;
        pumped = nbt.getDouble("Pumped");
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() {
        return createNbt();
    }
}
