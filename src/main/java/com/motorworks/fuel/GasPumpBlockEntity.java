package com.motorworks.fuel;

import com.motorworks.mc.Saves;
import com.motorworks.CarEntity;
import com.motorworks.Motorworks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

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
            if (!p.isRemoved() && p.level == target.level() && target.getUUID().equals(p.car)) {
                return p;
            }
        }
        return null;
    }

    /** Pulls the nozzle back out of the car into the player's hand. */
    public String takeFromCar(Player player, net.minecraft.world.InteractionHand hand) {
        if (!player.getItemInHand(hand).isEmpty()) {
            return "Empty your hand to take the nozzle";
        }
        markCar(false);
        player.setItemInHand(hand, FuelNozzleItem.create(worldPosition));
        holder = player.getUUID();
        car = null;
        pumping = false;
        sync();
        return "Nozzle out: " + Fuel.format(pumped) + " L pumped";
    }

    private void markCar(boolean in) {
        if (car != null && level instanceof ServerLevel sw && sw.getEntity(car) instanceof CarEntity c) {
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
        if (!tank.closerThan(worldPosition, MAX_DISTANCE)) {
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
        if (level == null) {
            return out;
        }
        if (!level.isClientSide()) {
            tanks.removeIf(p -> level.hasChunkAt(p) && !(level.getBlockEntity(p) instanceof FuelTankBlockEntity));
        }
        for (BlockPos p : tanks) {
            if (level.hasChunkAt(p) && level.getBlockEntity(p) instanceof FuelTankBlockEntity t) {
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

    private Vec3 center() {
        return Vec3.atBottomCenterOf(worldPosition).add(0, 1, 0);
    }

    /** Hands the nozzle to a player. Returns a message. */
    public String take(Player player, net.minecraft.world.InteractionHand hand) {
        if (!player.getItemInHand(hand).isEmpty()) {
            return "Empty your hand to take the nozzle";
        }
        player.setItemInHand(hand, FuelNozzleItem.create(worldPosition));
        holder = player.getUUID();
        car = null;
        pumping = false;
        nozzleState(true);
        level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.BLOCKS, 0.8f, 1.2f);
        sync();
        return "Picked up the nozzle: right-click a car to fill it up";
    }

    /** Puts the nozzle in a car's filler (from the holder's hand). Returns a message. */
    public String insert(Player player, CarEntity target) {
        if (target.getFuel() >= target.fuelCapacity() - 0.05) {
            return "That car's tank is already full";
        }
        removeNozzleItems(player);
        holder = null;
        car = target.getUUID();
        carNetId = target.getId();
        target.setNozzleIn(true);
        pumped = 0;
        pumping = available() > 0.05;
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.7f, 1.5f);
        sync();
        return pumping ? "Filling up... right-click the pump to hang the nozzle back up" : "The fuel tanks are empty: fill them with Fuel or Blocks of Fuel";
    }

    /** Hangs the nozzle back on the pump. */
    public void putBack() {
        if (level instanceof ServerLevel sw && holder != null) {
            Player p = sw.getPlayerByUUID(holder);
            if (p != null) {
                removeNozzleItems(p);
            }
        }
        if (level != null && !level.isClientSide()) {
            for (net.minecraft.world.entity.item.ItemEntity e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(worldPosition).inflate(HOSE_REACH + 4), e -> FuelNozzleItem.belongsTo(e.getItem(), worldPosition))) {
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
            level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.BLOCKS, 0.8f, 0.9f);
        }
        sync();
    }

    private void removeNozzleItems(Player player) {
        if (level != null) {
            for (net.minecraft.world.entity.item.ItemEntity e : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(worldPosition).inflate(HOSE_REACH + 4), e -> FuelNozzleItem.belongsTo(e.getItem(), worldPosition))) {
                e.discard();
            }
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (FuelNozzleItem.belongsTo(inv.getItem(i), worldPosition)) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    /** The nozzle has to stay in your hand: switch away from it, drop it or stash it and it goes back. */
    private static boolean hasNozzle(Player player, BlockPos pump) {
        return FuelNozzleItem.belongsTo(player.getMainHandItem(), pump) || FuelNozzleItem.belongsTo(player.getOffhandItem(), pump);
    }

    /** Shows or hides the nozzle hanging on the pump's side (the upper half's model). */
    private void nozzleState(boolean out) {
        for (BlockPos p : new BlockPos[]{worldPosition, worldPosition.above()}) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof GasPumpBlock && s.getValue(GasPumpBlock.FUELING) != out) {
                level.setBlock(p, s.setValue(GasPumpBlock.FUELING, out), 3);
            }
        }
    }

    public static void tick(Level world, BlockPos pos, BlockState state, GasPumpBlockEntity be) {
        if (world.isClientSide() || !(world instanceof ServerLevel sw)) {
            return;
        }
        if (be.holder != null) {
            Player p = sw.getPlayerByUUID(be.holder);
            if (p == null || !p.isAlive() || !hasNozzle(p, pos)) {
                be.putBack();
            } else if (p.position().distanceTo(be.center()) > HOSE_REACH + 1.0) {
                p.sendOverlayMessage(Component.literal("The hose won't reach that far: the nozzle went back on the pump"));
                be.putBack();
            }
        } else if (be.car != null) {
            Entity e = sw.getEntity(be.car);
            if (!(e instanceof CarEntity c) || !c.isAlive() || c.position().distanceTo(be.center()) > HOSE_REACH + 1.5) {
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
                        world.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.8f, 1.3f);
                        be.sync();
                    } else if (world.getGameTime() % 10 == 0) {
                        world.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.25f, 1.6f);
                    }
                    if (world.getGameTime() % 5 == 0) {
                        be.sync();                               // keep the counter on the screen moving
                    }
                }
            }
        }
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    public void setLevel(Level world) {
        super.setLevel(world);
        if (world.isClientSide()) {
            CLIENT.add(this);
        } else {
            SERVER.add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        CLIENT.remove(this);
        SERVER.remove(this);
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        CompoundTag nbt = new CompoundTag();
        super.saveAdditional(view);
        ListTag list = new ListTag();
        for (BlockPos p : tanks) {
            list.add(net.minecraft.nbt.LongTag.valueOf(p.asLong()));
        }
        nbt.put("Tanks", list);
        if (holder != null) {
            nbt.store("Holder", net.minecraft.core.UUIDUtil.CODEC, holder);
        }
        if (car != null) {
            nbt.store("Car", net.minecraft.core.UUIDUtil.CODEC, car);
            nbt.putInt("CarId", carNetId);
        }
        nbt.putBoolean("Pumping", pumping);
        nbt.putDouble("Pumped", pumped);
        Saves.close(view, nbt);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        CompoundTag nbt = Saves.open(view);
        super.loadAdditional(view);
        tanks.clear();
        ListTag list = nbt.getListOrEmpty("Tanks");
        for (int i = 0; i < list.size(); i++) {
            tanks.add(BlockPos.of(((net.minecraft.nbt.LongTag) list.get(i)).longValue()));
        }
        holder = nbt.read("Holder", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        car = nbt.read("Car", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        carNetId = nbt.contains("CarId") ? nbt.getIntOr("CarId", 0) : -1;
        pumping = nbt.getBooleanOr("Pumping", false);
        pumped = nbt.getDoubleOr("Pumped", 0.0);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider reg) {
        return saveWithoutMetadata(reg);
    }
}
