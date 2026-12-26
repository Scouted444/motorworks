package com.motorworks;

import com.motorworks.mc.Data;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A trailer. Right-click its tongue to hitch it to the car parked in front of it (or unhitch it); once hitched it
 * swings along behind the car like a real one, pivoting on its axle. Utility trailers hold a chest's worth of stuff,
 * campers have a door (open it, then click it again to get in) and three seats, and car haulers pick up any empty car
 * left standing on the deck (sneak-click the hauler to roll it back off).
 */
public class TrailerEntity extends Entity implements HasCargo {
    @Override
    public SimpleInventory hold() {
        return storage();
    }

    private static final TrackedData<Integer> TOW = DataTracker.registerData(TrailerEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> COLOR = DataTracker.registerData(TrailerEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> DOOR = DataTracker.registerData(TrailerEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<String> SEATS = DataTracker.registerData(TrailerEntity.class, TrackedDataHandlerRegistry.STRING);

    public final TrailerType type;
    private UUID towUuid;
    private SimpleInventory storage;
    private int doorTimer;

    /** Client animation state. */
    public float prevWheelSpin, wheelSpin, prevDoorAnim, doorAnim;

    public TrailerEntity(EntityType<? extends TrailerEntity> entityType, World world, TrailerType type) {
        super(entityType, world);
        this.type = type;
        this.intersectionChecked = true;
    }

    @Override
    protected void initDataTracker() {
        this.dataTracker.startTracking(TOW, -1);
        this.dataTracker.startTracking(COLOR, 0);
        this.dataTracker.startTracking(DOOR, false);
        this.dataTracker.startTracking(SEATS, "");
    }

    public int getColor() {
        return this.dataTracker.get(COLOR);
    }

    public void setColor(int color) {
        this.dataTracker.set(COLOR, Palette.clamp(color));
    }

    public boolean isDoorOpen() {
        return this.dataTracker.get(DOOR);
    }

    private void setDoorOpen(boolean open) {
        if (open != isDoorOpen()) {
            this.dataTracker.set(DOOR, open);
            getWorld().playSound(null, getX(), getY(), getZ(), open ? SoundEvents.BLOCK_WOODEN_DOOR_OPEN : SoundEvents.BLOCK_WOODEN_DOOR_CLOSE,
                    SoundCategory.NEUTRAL, 0.8f, 1.1f);
        }
        doorTimer = 0;
    }

    /** Camper: who sits where (passenger entity id -> seat), kept on both sides through the passenger order. */
    private int pendingSeat = -1;
    private final java.util.Map<Integer, Integer> seatOf = new java.util.HashMap<>();

    private java.util.Map<Integer, Integer> seats() {
        if (!getWorld().isClient) {
            return seatOf;
        }
        java.util.Map<Integer, Integer> m = new java.util.HashMap<>();
        for (String part : this.dataTracker.get(SEATS).split(",")) {
            int c = part.indexOf(':');
            if (c > 0) {
                try {
                    m.put(Integer.parseInt(part.substring(0, c)), Integer.parseInt(part.substring(c + 1)));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return m;
    }

    private void syncSeats() {
        StringBuilder sb = new StringBuilder();
        seatOf.forEach((id, seat) -> sb.append(id).append(':').append(seat).append(','));
        this.dataTracker.set(SEATS, sb.toString());
    }

    private boolean seatFree(int i) {
        return !seats().containsValue(i);
    }

    private final java.util.Map<Integer, Integer> leftSeat = new java.util.HashMap<>();

    private int seatIndex(Entity passenger) {
        Integer left = leftSeat.get(passenger.getId());
        if (left != null && !hasPassenger(passenger)) {
            return left;
        }
        Integer s = seats().get(passenger.getId());
        return s != null ? s : Math.min(getPassengerList().indexOf(passenger), TrailerType.CAMPER_SEATS.length - 1);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (type == TrailerType.CAMPER && !getWorld().isClient) {
            int s = pendingSeat;
            for (int i = 0; s < 0 && i < TrailerType.CAMPER_SEATS.length; i++) {
                if (seatFree(i)) {
                    s = i;
                }
            }
            seatOf.put(passenger.getId(), Math.max(0, s));
            syncSeats();
        }
    }

    public SimpleInventory storage() {
        if (storage == null && type.slots() > 0) {
            storage = new SimpleInventory(type.slots());
        }
        return storage;
    }

    /** The car this trailer is hitched to, if it's loaded on this side. */
    public CarEntity towingCar() {
        int id = this.dataTracker.get(TOW);
        return id >= 0 && getWorld().getEntityById(id) instanceof CarEntity car && !car.isRemoved() ? car : null;
    }

    /** {half width, rear z, tongue tip z, height}: the box the crosshair traces against. */
    public float[] extent() {
        return new float[]{type.halfWidth, type.rearZ, type.hitchZ + 0.1f, type.height};
    }

    // ------------------------------------------------------------------ geometry helpers

    private static Vec3d left(float yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3d(Math.cos(r), 0, Math.sin(r));
    }

    private static Vec3d fwd(float yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3d(-Math.sin(r), 0, Math.cos(r));
    }

    /** A car's hitch ball, in world space: just behind its back bumper. */
    public static Vec3d hitchOf(CarEntity car) {
        return car.getPos().add(fwd(car.getYaw()).multiply(car.getCarType().extent()[1] - 0.12));
    }

    /** This trailer's coupler (tongue tip), in world space. */
    public Vec3d coupler() {
        return getPos().add(fwd(getYaw()).multiply(type.hitchZ));
    }

    /** Where the player's crosshair hits this trailer, in model space {x, y, z}, or null. */
    private double[] localHit(PlayerEntity player) {
        Vec3d l = left(getYaw()), f = fwd(getYaw());
        Vec3d e = player.getCameraPosVec(1f).subtract(getPos()), d = player.getRotationVec(1f);
        double[] o = {e.dotProduct(l), e.y, e.dotProduct(f)}, v = {d.dotProduct(l), d.y, d.dotProduct(f)};
        float[] ext = extent();
        double[] lo = {-ext[0] - 0.05, 0, ext[1] - 0.05}, hi = {ext[0] + 0.05, ext[3] + 0.05, ext[2]};
        double t0 = 0, t1 = 6;
        for (int a = 0; a < 3; a++) {
            if (Math.abs(v[a]) < 1e-9) {
                if (o[a] < lo[a] || o[a] > hi[a]) {
                    return null;
                }
            } else {
                double ta = (lo[a] - o[a]) / v[a], tb = (hi[a] - o[a]) / v[a];
                t0 = Math.max(t0, Math.min(ta, tb));
                t1 = Math.min(t1, Math.max(ta, tb));
                if (t0 > t1) {
                    return null;
                }
            }
        }
        return new double[]{o[0] + v[0] * t0, o[1] + v[1] * t0, o[2] + v[2] * t0};
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void tick() {
        final double ox = getX(), oy = getY(), oz = getZ();
        final float oyaw = getYaw();
        super.tick();
        World world = getWorld();
        if (!world.isClient) {
            CarEntity car = null;
            if (towUuid != null && world instanceof ServerWorld sw && sw.getEntity(towUuid) instanceof CarEntity c && !c.isRemoved()) {
                car = c;
            }
            int id = car == null ? -1 : car.getId();
            if (this.dataTracker.get(TOW) != id) {
                this.dataTracker.set(TOW, id);
            }
            if (doorTimer > 0 && --doorTimer == 0) {
                setDoorOpen(false);
            }
            if (type == TrailerType.HAULER && !hasPassengers() && age % 5 == 0) {
                loadCar(car);
            }
        }

        CarEntity car = towingCar();
        if (car != null) {
            follow(car);
        } else if (!world.isClient) {
            Vec3d v = getVelocity().add(0, -0.04, 0);
            move(MovementType.SELF, v);
            setVelocity(v.x * 0.5, isOnGround() ? 0 : v.y * 0.98, v.z * 0.5);
        }

        if (world.isClient && WalkIn.roomOf(this) != null) {
            WalkIn.carry(this, ox, oy, oz, oyaw);
        }
        if (WalkIn.roomOf(this) != null) {
            WalkIn.register(this);
        }
        if (world.isClient) {
            prevWheelSpin = wheelSpin;
            double moved = new Vec3d(getX() - ox, 0, getZ() - oz).dotProduct(fwd(getYaw()));
            wheelSpin = (float) ((wheelSpin + Math.toDegrees(moved / type.wheelR)) % 360.0);
            prevDoorAnim = doorAnim;
            doorAnim = MathHelper.clamp(doorAnim + (isDoorOpen() ? 0.16f : -0.16f), 0f, 1f);
        }
    }

    /** Swing behind the car: the coupler stays on the hitch ball, the axle trails along the line between them. */
    private void follow(CarEntity car) {
        Vec3d hitch = hitchOf(car);
        Vec3d axle = getPos();
        double dx = hitch.x - axle.x, dz = hitch.z - axle.z;
        float yaw = getYaw();
        if (dx * dx + dz * dz > 1e-4) {
            yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        }
        // no jack-knifing past 80 degrees
        float rel = MathHelper.clamp(MathHelper.wrapDegrees(yaw - car.getYaw()), -80f, 80f);
        yaw = car.getYaw() + rel;
        Vec3d f = fwd(yaw), l = left(yaw);
        double x = hitch.x - f.x * type.hitchZ, z = hitch.z - f.z * type.hitchZ;
        // its own wheels find their own ground, so it climbs kerbs and hills a moment after the car does
        double w = type.halfWidth * 0.8, base = Math.max(getY(), car.getY() - 1.2);
        double a = CarEntity.groundAt(getWorld(), x + l.x * w, z + l.z * w, base), b = CarEntity.groundAt(getWorld(), x - l.x * w, z - l.z * w, base);
        double want = MathHelper.clamp((a + b) / 2, car.getY() - 1.6, car.getY() + 1.6);
        double gap = want - getY();
        double y = Math.abs(gap) > 3 ? car.getY() : getY() + MathHelper.clamp(gap * 0.45, -0.45, 0.45);
        prevYaw = getYaw();
        setYaw(yaw);
        setPosition(x, y, z);
        setVelocity(Vec3d.ZERO);
        double load = switch (type) {
            case UTILITY -> 0.35;
            case CAMPER -> 0.9;
            case HAULER -> 0.7;
        };
        if (type == TrailerType.HAULER && getFirstPassenger() instanceof CarEntity carried) {
            load += carried.getCarType().mass();
        }
        car.tow(load);
    }

    /** Nose-up angle (degrees, positive = nose down) that keeps the tongue on the hitch while the wheels stay on the ground. */
    public float pitchTo(double carY, double ownY) {
        return (float) -Math.toDegrees(Math.atan2(carY - ownY, type.hitchZ));
    }

    /** Car hauler: an empty car standing still on the deck gets strapped down. */
    private void loadCar(CarEntity tow) {
        Vec3d l = left(getYaw()), f = fwd(getYaw());
        List<CarEntity> cars = getWorld().getEntitiesByClass(CarEntity.class, getBoundingBox().expand(4, 2, 4),
                c -> c != tow && !c.hasPassengers() && !c.hasVehicle() && !c.getCarType().isBike() && !c.isRemoved());
        for (CarEntity c : cars) {
            Vec3d rel = c.getPos().subtract(getPos());
            double x = rel.dotProduct(l), z = rel.dotProduct(f);
            if (Math.abs(x) < 0.9 && z > -2.4 && z < 1.0 && Math.abs(rel.y) < 1.4 && Math.abs(c.getMeasuredSpeed()) < 0.05
                    && towedBy(c) == null) {
                c.startRiding(this, true);
                getWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.NEUTRAL, 1f, 0.8f);
                return;
            }
        }
    }

    /** A trailer hitched to this car, if any. */
    private TrailerEntity towedBy(CarEntity car) {
        for (TrailerEntity t : getWorld().getEntitiesByClass(TrailerEntity.class, car.getBoundingBox().expand(8), t -> t.towUuid != null)) {
            if (t.towUuid.equals(car.getUuid())) {
                return t;
            }
        }
        return null;
    }

    /** The client follows its own copy of the car, so position updates from the server would only fight it. */
    @Override
    public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int steps, boolean interpolate) {
        if (towingCar() == null) {
            super.updateTrackedPositionAndAngles(x, y, z, yaw, pitch, steps, interpolate);
        }
    }

    // ------------------------------------------------------------------ interaction

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }
        ItemStack held = player.getStackInHand(hand);
        boolean client = getWorld().isClient;
        if (held.getItem() instanceof DyeItem dye) {
            if (!client && dye.getColor().getId() != getColor()) {
                setColor(dye.getColor().getId());
                if (!player.getAbilities().creativeMode) {
                    held.decrement(1);
                }
                getWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_DYE_USE, SoundCategory.NEUTRAL, 1f, 1f);
            }
            return ActionResult.success(client);
        }
        WalkIn.Room room = WalkIn.roomOf(this);
        if (room != null && WalkIn.inside(this, player)) {
            double[] in = WalkIn.lookInside(this, player.getCameraPosVec(1f), player.getRotationVec(1f));
            if (in == null || in[3] > 4.5) {
                return ActionResult.PASS;
            }
            if (in[4] == 1 || in[4] == 3) {
                if (!client) {
                    setDoorOpen(in[4] == 1);
                }
                return ActionResult.success(client);
            }
            int seat = WalkIn.seatNear(room, TrailerType.CAMPER_SEATS, in, i -> seatFree(i));
            if (seat >= 0) {
                if (!client) {
                    pendingSeat = seat;
                    player.startRiding(this);
                    pendingSeat = -1;
                }
                return ActionResult.success(client);
            }
            if (in[4] == 2) {
                if (!client) {
                    SimpleInventory inv = storage();
                    player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                            (id, pinv, p) -> GenericContainerScreenHandler.createGeneric9x3(id, pinv, inv), Text.literal("Pantry")));
                }
                return ActionResult.success(client);
            }
            return ActionResult.PASS;
        }
        double[] hit = localHit(player);
        if (hit == null) {
            return ActionResult.PASS;
        }

        // the tongue: hitch / unhitch
        if (hit[2] > type.frontZ + 0.05) {
            if (!client) {
                toggleHitch(player);
            }
            return ActionResult.success(client);
        }

        if (type == TrailerType.HAULER) {
            if (!client) {
                if (hasPassengers()) {
                    if (player.shouldCancelInteraction()) {
                        unloadCar();
                    } else {
                        player.sendMessage(Text.literal("Sneak + right-click to roll the car off"), true);
                    }
                } else {
                    player.sendMessage(Text.literal("Drive a car up onto the deck and get out to load it"), true);
                }
            }
            return ActionResult.success(client);
        }
        if (type == TrailerType.UTILITY) {
            if (!client) {
                SimpleInventory inv = storage();
                player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                        (id, pinv, p) -> GenericContainerScreenHandler.createGeneric9x3(id, pinv, inv), Text.literal("Utility Trailer")));
                getWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_BARREL_OPEN, SoundCategory.NEUTRAL, 0.8f, 1f);
            }
            return ActionResult.success(client);
        }

        // camper: the door is on the kerb side (-x). Open it, then click it again to step in.
        boolean atDoor = hit[0] < -type.halfWidth + 0.1 && hit[2] > TrailerType.DOOR_ZR - 0.05 && hit[2] < TrailerType.DOOR_ZF + 0.05
                && hit[1] > TrailerType.DOOR_Y0 - 0.3 && hit[1] < TrailerType.DOOR_Y1;
        if (!atDoor) {
            if (!client) {
                player.sendMessage(Text.literal("The door's on the other side"), true);
            }
            return ActionResult.PASS;
        }
        if (!client) {
            setDoorOpen(!isDoorOpen());                             // open it and walk in
        }
        return ActionResult.success(client);
    }

    private void toggleHitch(PlayerEntity player) {
        if (towUuid != null) {
            towUuid = null;
            this.dataTracker.set(TOW, -1);
            player.sendMessage(Text.literal("Unhitched"), true);
            getWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_CHAIN_BREAK, SoundCategory.NEUTRAL, 1f, 1f);
            return;
        }
        Vec3d coupler = coupler();
        CarEntity best = null;
        double bestD = 2.5 * 2.5;
        for (CarEntity car : getWorld().getEntitiesByClass(CarEntity.class, getBoundingBox().expand(8),
                c -> !c.getCarType().isBike() && !c.isRemoved() && !c.hasVehicle())) {
            if (car.hasPassenger(this) || car.getVehicle() == this || (type == TrailerType.HAULER && hasPassenger(car))) {
                continue;
            }
            double d = hitchOf(car).squaredDistanceTo(coupler);
            if (d < bestD && towedBy(car) == null) {
                best = car;
                bestD = d;
            }
        }
        if (best == null) {
            player.sendMessage(Text.literal("Back a car up to the tongue first"), true);
            return;
        }
        towUuid = best.getUuid();
        this.dataTracker.set(TOW, best.getId());
        follow(best);
        player.sendMessage(Text.literal("Hitched"), true);
        getWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.NEUTRAL, 1f, 1.1f);
    }

    /** Car hauler: roll the car back off the deck onto the ground behind. */
    private void unloadCar() {
        for (Entity e : List.copyOf(getPassengerList())) {
            if (e instanceof CarEntity car) {
                car.stopRiding();
                Vec3d spot = getPos().add(fwd(getYaw()).multiply(type.rearZ - car.getCarType().extent()[2] - 0.4));
                car.refreshPositionAndAngles(spot.x, getY(), spot.z, getYaw(), 0f);
                car.setVelocity(Vec3d.ZERO);
                if (getWorld() instanceof ServerWorld sw) {
                    sw.getChunkManager().sendToNearbyPlayers(car, new net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket(car));
                }
                getWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_CHAIN_BREAK, SoundCategory.NEUTRAL, 1f, 0.8f);
            }
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (getWorld().isClient || isRemoved()) {
            return true;
        }
        if (source.getAttacker() instanceof PlayerEntity in && WalkIn.inside(this, in)) {
            return false;
        }
        if (source.getAttacker() instanceof PlayerEntity player && !hasPassengers()) {
            if (!player.getAbilities().creativeMode) {
                ItemStack stack = new ItemStack(type.item);
                Data.putInt(stack, "Color", getColor());
                dropStack(stack);
            }
            if (storage != null) {
                ItemScatterer.spawn(getWorld(), this, storage);
            }
            discard();
            return true;
        }
        if (source.getAttacker() instanceof PlayerEntity player) {
            player.sendMessage(Text.literal(type == TrailerType.HAULER ? "Unload the car first" : "Someone's inside"), true);
        }
        return false;
    }

    // ------------------------------------------------------------------ passengers

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        if (type == TrailerType.HAULER) {
            return passenger instanceof CarEntity && getPassengerList().isEmpty();
        }
        return type == TrailerType.CAMPER && passenger instanceof PlayerEntity && getPassengerList().size() < TrailerType.CAMPER_SEATS.length;
    }

    @Override
    protected void updatePassengerPosition(Entity passenger, PositionUpdater positionUpdater) {
        if (!hasPassenger(passenger)) {
            return;
        }
        Vec3d l = left(getYaw()), f = fwd(getYaw());
        if (passenger instanceof CarEntity car) {
            Vec3d p = getPos().add(f.multiply(TrailerType.DECK_Z));
            positionUpdater.accept(car, p.x, getY() + TrailerType.DECK_Y, p.z);
            car.setYaw(getYaw());
            car.prevYaw = prevYaw;
            return;
        }
        double[] s = TrailerType.CAMPER_SEATS[Math.max(0, seatIndex(passenger))];
        Vec3d p = getPos().add(l.multiply(-s[0])).add(f.multiply(s[1]));
        positionUpdater.accept(passenger, p.x, getY() + s[2], p.z);
    }

    @Override
    public double getMountedHeightOffset() {
        return 0.5;
    }

    @Override
    public Vec3d updatePassengerForDismount(LivingEntity passenger) {
        if (type == TrailerType.CAMPER) {
            return WalkIn.standUpSpot(this, WalkIn.CAMPER, TrailerType.CAMPER_SEATS[Math.max(0, seatIndex(passenger))][1]);
        }
        // step out of the door, on the kerb side
        Vec3d spot = getPos().add(left(getYaw()).multiply(-(type.halfWidth + 0.7))).add(fwd(getYaw()).multiply(0.12));
        Box box = passenger.getBoundingBox().offset(spot.x - passenger.getX(), getY() + 0.05 - passenger.getY(), spot.z - passenger.getZ());
        if (getWorld().isSpaceEmpty(passenger, box)) {
            return new Vec3d(spot.x, getY() + 0.05, spot.z);
        }
        return super.updatePassengerForDismount(passenger);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        Integer was = getWorld().isClient ? null : seatOf.remove(passenger.getId());
        if (was != null) {
            leftSeat.put(passenger.getId(), was);
            syncSeats();
        }
    }

    // ------------------------------------------------------------------ properties

    @Override
    public boolean canHit() {
        return !isRemoved();
    }

    @Override
    public boolean isCollidable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected MoveEffect getMoveEffect() {
        return MoveEffect.NONE;
    }

    @Override
    public ItemStack getPickBlockStack() {
        return new ItemStack(type.item);
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        if (nbt.contains("Color")) {
            setColor(nbt.getInt("Color"));
        }
        towUuid = nbt.containsUuid("Tow") ? nbt.getUuid("Tow") : null;
        if (storage() != null && nbt.contains("Items")) {
            DefaultedList<ItemStack> list = DefaultedList.ofSize(storage.size(), ItemStack.EMPTY);
            Inventories.readNbt(nbt.getCompound("Items"), list);
            for (int i = 0; i < list.size(); i++) {
                storage.setStack(i, list.get(i));
            }
        }
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Color", getColor());
        if (towUuid != null) {
            nbt.putUuid("Tow", towUuid);
        }
        if (storage != null) {
            DefaultedList<ItemStack> list = DefaultedList.ofSize(storage.size(), ItemStack.EMPTY);
            for (int i = 0; i < storage.size(); i++) {
                list.set(i, storage.getStack(i));
            }
            nbt.put("Items", Inventories.writeNbt(new NbtCompound(), list));
        }
    }
}
