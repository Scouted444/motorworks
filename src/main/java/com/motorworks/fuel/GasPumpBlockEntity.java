package com.motorworks.fuel;

import net.minecraft.storage.WriteView;
import net.minecraft.storage.ReadView;
import com.motorworks.mc.Saves;
import net.minecraft.registry.RegistryWrapper;
import com.motorworks.CarEntity;
import com.motorworks.Motorworks;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * A gas pump: the Fuel Tanks it's linked to (with the Fuel Line Tool) and where its nozzle is. The nozzle hangs on the
 * side until someone takes it; they carry it (on its hose) to a car and right-click the car to put it in the filler,
 * and fuel flows at 10 litres a second until the car is full or the tanks run dry. Right-clicking the pump puts the
 * nozzle back. Walk or drive too far and the hose pulls the nozzle back to the pump.
 */
public class GasPumpBlockEntity extends BlockEntity {
    public static final int MAX_LINKS = 6;
    public static final double MAX_DISTANCE = 32;
    public static final double RATE = 0.5;          // litres per tick
    /** How far the hose reaches from the pump. */
    public static final double HOSE_REACH = 7.0;
    /** Pumps loaded on this client (to draw fuel lines). */
    public static final Set<GasPumpBlockEntity> CLIENT = Collections.newSetFromMap(new WeakHashMap<>());
    /** Pumps loaded on the server (to find the one whose nozzle is in a car). */
    private static final Set<GasPumpBlockEntity> SERVER = Collections.newSetFromMap(new WeakHashMap<>());

    /** Server: the pump whose nozzle is in this car, if any. */
    public static GasPumpBlockEntity dockedIn(CarEntity target) {
        for (GasPumpBlockEntity p : new ArrayList<>(SERVER)) {
            if (!p.isRemoved() && p.world == target.getEntityWorld() && target.getUuid().equals(p.car)) {
                return p;
            }
        }
        return null;
    }

    /** Pulls the nozzle back out of the car into the player's hand. */
    public String takeFromCar(PlayerEntity player, net.minecraft.util.Hand hand) {
        if (!player.getStackInHand(hand).isEmpty()) {
            return "Empty your hand to take the nozzle";
        }
        markCar(false);
        player.setStackInHand(hand, FuelNozzleItem.create(pos));
        holder = player.getUuid();
        car = null;
        pumping = false;
        sync();
        return "Nozzle out: " + Fuel.format(pumped) + " L pumped";
    }

    private void markCar(boolean in) {
        if (car != null && world instanceof ServerWorld sw && sw.getEntity(car) instanceof CarEntity c) {
            c.setNozzleIn(in);
        }
    }

    private final List<BlockPos> tanks = new ArrayList<>();
    /** Whoever is holding the nozzle, or null. */
    private UUID holder;
    /** The car the nozzle is in, or null; carNetId is its entity id for clients. */
    private UUID car;
    private int carNetId = -1;
    private boolean pumping;
    private double pumped;

    public GasPumpBlockEntity(BlockPos pos, BlockState state) {
        super(Motorworks.GAS_PUMP_ENTITY, pos, state);
    }

    public List<BlockPos> getTanks() {
        return tanks;
    }

    public UUID getHolder() {
        return holder;
    }

    /** Entity id of the car the nozzle is in (-1 if it isn't in a car). */
    public int getCarId() {
        return car != null ? carNetId : -1;
    }

    public double getPumped() {
        return pumped;
    }

    public boolean isPumping() {
        return pumping && car != null;
    }

    /** The nozzle is off its hook (in someone's hand or in a car). */
    public boolean isNozzleOut() {
        return holder != null || car != null;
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

    /** How full the linked tanks are, 0..1. */
    public double level() {
        return tanks.isEmpty() ? 0.0 : Math.min(1.0, available() / (tanks.size() * FuelTankBlockEntity.CAPACITY));
    }

    private List<FuelTankBlockEntity> linked() {
        List<FuelTankBlockEntity> out = new ArrayList<>();
        if (world == null) {
            return out;
        }
        if (!world.isClient()) {
            tanks.removeIf(p -> world.isChunkLoaded(p) && !(world.getBlockEntity(p) instanceof FuelTankBlockEntity));
        }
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

    // ---------------------------------------------------------------- the nozzle

    private Vec3d center() {
        return Vec3d.ofBottomCenter(pos).add(0, 1, 0);
    }

    /** Hands the nozzle to a player. Returns a message. */
    public String take(PlayerEntity player, net.minecraft.util.Hand hand) {
        if (!player.getStackInHand(hand).isEmpty()) {
            return "Empty your hand to take the nozzle";
        }
        player.setStackInHand(hand, FuelNozzleItem.create(pos));
        holder = player.getUuid();
        car = null;
        pumping = false;
        nozzleState(true);
        world.playSound(null, pos, SoundEvents.ITEM_ARMOR_EQUIP_CHAIN.value(), SoundCategory.BLOCKS, 0.8f, 1.2f);
        sync();
        return "Picked up the nozzle: right-click a car to fill it up";
    }

    /** Puts the nozzle in a car's filler (from the holder's hand). Returns a message. */
    public String insert(PlayerEntity player, CarEntity target) {
        if (target.getFuel() >= target.fuelCapacity() - 0.05) {
            return "That car's tank is already full";
        }
        removeNozzleItems(player);
        holder = null;
        car = target.getUuid();
        carNetId = target.getId();
        target.setNozzleIn(true);
        pumped = 0;
        pumping = available() > 0.05;
        world.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.BLOCKS, 0.7f, 1.5f);
        sync();
        return pumping ? "Filling up... right-click the pump to hang the nozzle back up" : "The fuel tanks are empty: fill them with Fuel or Blocks of Fuel";
    }

    /** Hangs the nozzle back on the pump. */
    public void putBack() {
        if (world instanceof ServerWorld sw && holder != null) {
            PlayerEntity p = sw.getPlayerByUuid(holder);
            if (p != null) {
                removeNozzleItems(p);
            }
        }
        if (world != null && !world.isClient()) {
            for (net.minecraft.entity.ItemEntity e : world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                    new net.minecraft.util.math.Box(pos).expand(HOSE_REACH + 4), e -> FuelNozzleItem.belongsTo(e.getStack(), pos))) {
                e.discard();
            }
        }
        boolean wasOut = isNozzleOut();
        markCar(false);
        holder = null;
        car = null;
        pumping = false;
        nozzleState(false);
        if (wasOut) {
            world.playSound(null, pos, SoundEvents.ITEM_ARMOR_EQUIP_CHAIN.value(), SoundCategory.BLOCKS, 0.8f, 0.9f);
        }
        sync();
    }

    private void removeNozzleItems(PlayerEntity player) {
        if (world != null) {
            for (net.minecraft.entity.ItemEntity e : world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                    new net.minecraft.util.math.Box(pos).expand(HOSE_REACH + 4), e -> FuelNozzleItem.belongsTo(e.getStack(), pos))) {
                e.discard();
            }
        }
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            if (FuelNozzleItem.belongsTo(inv.getStack(i), pos)) {
                inv.setStack(i, ItemStack.EMPTY);
            }
        }
    }

    /** The nozzle has to stay in your hand: switch away from it, drop it or stash it and it goes back. */
    private static boolean hasNozzle(PlayerEntity player, BlockPos pump) {
        return FuelNozzleItem.belongsTo(player.getMainHandStack(), pump) || FuelNozzleItem.belongsTo(player.getOffHandStack(), pump);
    }

    /** Shows or hides the nozzle hanging on the pump's side (the upper half's model). */
    private void nozzleState(boolean out) {
        for (BlockPos p : new BlockPos[]{pos, pos.up()}) {
            BlockState s = world.getBlockState(p);
            if (s.getBlock() instanceof GasPumpBlock && s.get(GasPumpBlock.FUELING) != out) {
                world.setBlockState(p, s.with(GasPumpBlock.FUELING, out), 3);
            }
        }
    }

    public static void tick(World world, BlockPos pos, BlockState state, GasPumpBlockEntity be) {
        if (world.isClient() || !(world instanceof ServerWorld sw)) {
            return;
        }
        if (be.holder != null) {
            PlayerEntity p = sw.getPlayerByUuid(be.holder);
            if (p == null || !p.isAlive() || !hasNozzle(p, pos)) {
                be.putBack();
            } else if (p.getEntityPos().distanceTo(be.center()) > HOSE_REACH + 1.0) {
                p.sendMessage(Text.literal("The hose won't reach that far: the nozzle went back on the pump"), true);
                be.putBack();
            }
        } else if (be.car != null) {
            Entity e = sw.getEntity(be.car);
            if (!(e instanceof CarEntity c) || !c.isAlive() || c.getEntityPos().distanceTo(be.center()) > HOSE_REACH + 1.5) {
                be.putBack();                                    // the car drove off with it: it springs back
            } else {
                if (be.carNetId != c.getId()) {
                    be.carNetId = c.getId();
                    be.sync();
                }
                if (be.pumping) {
                    double want = Math.min(RATE, c.fuelCapacity() - c.getFuel());
                    double got = want > 0.001 ? be.draw(want) : 0;
                    c.setFuel(c.getFuel() + got);
                    be.pumped += got;
                    if (got < 0.001) {
                        be.pumping = false;                      // full, or the tanks ran dry: the pump clicks off
                        world.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.8f, 1.3f);
                        be.sync();
                    } else if (world.getTime() % 10 == 0) {
                        world.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.BLOCK_WATER_AMBIENT, SoundCategory.BLOCKS, 0.25f, 1.6f);
                    }
                    if (world.getTime() % 5 == 0) {
                        be.sync();                               // keep the counter on the screen moving
                    }
                }
            }
        }
    }

    private void sync() {
        markDirty();
        if (world != null && !world.isClient()) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 3);
            world.updateComparators(pos, getCachedState().getBlock());
        }
    }

    @Override
    public void setWorld(World world) {
        super.setWorld(world);
        if (world.isClient()) {
            CLIENT.add(this);
        } else {
            SERVER.add(this);
        }
    }

    @Override
    public void markRemoved() {
        super.markRemoved();
        CLIENT.remove(this);
        SERVER.remove(this);
    }

    @Override
    protected void writeData(WriteView view) {
        NbtCompound nbt = new NbtCompound();
        super.writeData(view);
        NbtList list = new NbtList();
        for (BlockPos p : tanks) {
            list.add(net.minecraft.nbt.NbtLong.of(p.asLong()));
        }
        nbt.put("Tanks", list);
        if (holder != null) {
            nbt.put("Holder", net.minecraft.util.Uuids.INT_STREAM_CODEC, holder);
        }
        if (car != null) {
            nbt.put("Car", net.minecraft.util.Uuids.INT_STREAM_CODEC, car);
            nbt.putInt("CarId", carNetId);
        }
        nbt.putBoolean("Pumping", pumping);
        nbt.putDouble("Pumped", pumped);
        Saves.close(view, nbt);
    }

    @Override
    protected void readData(ReadView view) {
        NbtCompound nbt = Saves.open(view);
        super.readData(view);
        tanks.clear();
        NbtList list = nbt.getListOrEmpty("Tanks");
        for (int i = 0; i < list.size(); i++) {
            tanks.add(BlockPos.fromLong(((net.minecraft.nbt.NbtLong) list.get(i)).longValue()));
        }
        holder = nbt.get("Holder", net.minecraft.util.Uuids.INT_STREAM_CODEC).orElse(null);
        car = nbt.get("Car", net.minecraft.util.Uuids.INT_STREAM_CODEC).orElse(null);
        carNetId = nbt.contains("CarId") ? nbt.getInt("CarId", 0) : -1;
        pumping = nbt.getBoolean("Pumping", false);
        pumped = nbt.getDouble("Pumped", 0.0);
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup reg) {
        return createNbt(reg);
    }
}
