package com.motorworks;

import com.motorworks.mc.Saves;
import com.motorworks.mc.Data;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A trailer. Right-click its tongue to hitch it to the car parked in front of it (or unhitch it); once hitched it
 * swings along behind the car like a real one, pivoting on its axle. Utility trailers hold a chest's worth of stuff,
 * campers have a door (open it, then click it again to get in) and three seats, and car haulers pick up any empty car
 * left standing on the deck (sneak-click the hauler to roll it back off).
 */
public class TrailerEntity extends Entity implements HasCargo {
    @Override
    public SimpleContainer hold() {
        return storage();
    }

    private static final EntityDataAccessor<Integer> TOW = SynchedEntityData.defineId(TrailerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(TrailerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DOOR = SynchedEntityData.defineId(TrailerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> SEATS = SynchedEntityData.defineId(TrailerEntity.class, EntityDataSerializers.STRING);

    public final TrailerType type;
    private UUID towUuid;
    private SimpleContainer storage;
    private int doorTimer;

    /** Client animation state. */
    public float prevWheelSpin, wheelSpin, prevDoorAnim, doorAnim;

    public TrailerEntity(EntityType<? extends TrailerEntity> entityType, Level world, TrailerType type) {
        super(entityType, world);
        this.type = type;
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TOW, -1);
        builder.define(COLOR, 0);
        builder.define(DOOR, false);
        builder.define(SEATS, "");
    }

    public int getColor() {
        return this.entityData.get(COLOR);
    }

    public void setColor(int color) {
        this.entityData.set(COLOR, Palette.clamp(color));
    }

    public boolean isDoorOpen() {
        return this.entityData.get(DOOR);
    }

    private void setDoorOpen(boolean open) {
        if (open != isDoorOpen()) {
            this.entityData.set(DOOR, open);
            level().playSound(null, getX(), getY(), getZ(), open ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.WOODEN_DOOR_CLOSE,
                    SoundSource.NEUTRAL, 0.8f, 1.1f);
        }
        doorTimer = 0;
    }

    /** Camper: who sits where (passenger entity id -> seat), kept on both sides through the passenger order. */
    private int pendingSeat = -1;
    private final java.util.Map<Integer, Integer> seatOf = new java.util.HashMap<>();

    private java.util.Map<Integer, Integer> seats() {
        if (!level().isClientSide()) {
            return seatOf;
        }
        java.util.Map<Integer, Integer> m = new java.util.HashMap<>();
        for (String part : this.entityData.get(SEATS).split(",")) {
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
        this.entityData.set(SEATS, sb.toString());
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
        return s != null ? s : Math.min(getPassengers().indexOf(passenger), TrailerType.CAMPER_SEATS.length - 1);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (type == TrailerType.CAMPER && !level().isClientSide()) {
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

    public SimpleContainer storage() {
        if (storage == null && type.slots() > 0) {
            storage = new SimpleContainer(type.slots());
        }
        return storage;
    }

    /** The car this trailer is hitched to, if it's loaded on this side. */
    public CarEntity towingCar() {
        int id = this.entityData.get(TOW);
        return id >= 0 && level().getEntity(id) instanceof CarEntity car && !car.isRemoved() ? car : null;
    }

    /** {half width, rear z, tongue tip z, height}: the box the crosshair traces against. */
    public float[] extent() {
        return new float[]{type.halfWidth, type.rearZ, type.hitchZ + 0.1f, type.height};
    }

    // ------------------------------------------------------------------ geometry helpers

    private static Vec3 left(float yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3(Math.cos(r), 0, Math.sin(r));
    }

    private static Vec3 fwd(float yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    /** A car's hitch ball, in world space: just behind its back bumper. */
    public static Vec3 hitchOf(CarEntity car) {
        return car.position().add(fwd(car.getYRot()).scale(car.getCarType().extent()[1] - 0.12));
    }

    /** This trailer's coupler (tongue tip), in world space. */
    public Vec3 coupler() {
        return position().add(fwd(getYRot()).scale(type.hitchZ));
    }

    /** Where the player's crosshair hits this trailer, in model space {x, y, z}, or null. */
    private double[] localHit(Player player) {
        Vec3 l = left(getYRot()), f = fwd(getYRot());
        Vec3 e = player.getEyePosition(1f).subtract(position()), d = player.getViewVector(1f);
        double[] o = {e.dot(l), e.y, e.dot(f)}, v = {d.dot(l), d.y, d.dot(f)};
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
        final float oyaw = getYRot();
        super.tick();
        Level world = level();
        if (!world.isClientSide()) {
            CarEntity car = null;
            if (towUuid != null && world instanceof ServerLevel sw && sw.getEntity(towUuid) instanceof CarEntity c && !c.isRemoved()) {
                car = c;
            }
            int id = car == null ? -1 : car.getId();
            if (this.entityData.get(TOW) != id) {
                this.entityData.set(TOW, id);
            }
            if (doorTimer > 0 && --doorTimer == 0) {
                setDoorOpen(false);
            }
            if (type == TrailerType.HAULER && !isVehicle() && tickCount % 5 == 0) {
                loadCar(car);
            }
        }

        CarEntity car = towingCar();
        if (car != null) {
            follow(car);
        } else if (!world.isClientSide()) {
            Vec3 v = getDeltaMovement().add(0, -0.04, 0);
            move(MoverType.SELF, v);
            setDeltaMovement(v.x * 0.5, onGround() ? 0 : v.y * 0.98, v.z * 0.5);
        }

        if (world.isClientSide() && WalkIn.roomOf(this) != null) {
            WalkIn.carry(this, ox, oy, oz, oyaw);
        }
        if (WalkIn.roomOf(this) != null) {
            WalkIn.register(this);
        }
        if (world.isClientSide()) {
            prevWheelSpin = wheelSpin;
            double moved = new Vec3(getX() - ox, 0, getZ() - oz).dot(fwd(getYRot()));
            wheelSpin = (float) ((wheelSpin + Math.toDegrees(moved / type.wheelR)) % 360.0);
            prevDoorAnim = doorAnim;
            doorAnim = Math.clamp(doorAnim + (isDoorOpen() ? 0.16f : -0.16f), 0f, 1f);
        }
    }

    /** Swing behind the car: the coupler stays on the hitch ball, the axle trails along the line between them. */
    private void follow(CarEntity car) {
        Vec3 hitch = hitchOf(car);
        Vec3 axle = position();
        double dx = hitch.x - axle.x, dz = hitch.z - axle.z;
        float yaw = getYRot();
        if (dx * dx + dz * dz > 1e-4) {
            yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        }
        // no jack-knifing past 80 degrees
        float rel = Math.clamp(Mth.wrapDegrees(yaw - car.getYRot()), -80f, 80f);
        yaw = car.getYRot() + rel;
        Vec3 f = fwd(yaw), l = left(yaw);
        double x = hitch.x - f.x * type.hitchZ, z = hitch.z - f.z * type.hitchZ;
        // its own wheels find their own ground, so it climbs kerbs and hills a moment after the car does
        double w = type.halfWidth * 0.8, base = Math.max(getY(), car.getY() - 1.2);
        double a = CarEntity.groundAt(level(), x + l.x * w, z + l.z * w, base), b = CarEntity.groundAt(level(), x - l.x * w, z - l.z * w, base);
        double want = Math.clamp((a + b) / 2, car.getY() - 1.6, car.getY() + 1.6);
        double gap = want - getY();
        double y = Math.abs(gap) > 3 ? car.getY() : getY() + Math.clamp(gap * 0.45, -0.45, 0.45);
        yRotO = getYRot();
        setYRot(yaw);
        setPos(x, y, z);
        setDeltaMovement(Vec3.ZERO);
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
        Vec3 l = left(getYRot()), f = fwd(getYRot());
        List<CarEntity> cars = level().getEntitiesOfClass(CarEntity.class, getBoundingBox().inflate(4, 2, 4),
                c -> c != tow && !c.isVehicle() && !c.isPassenger() && !c.getCarType().isBike() && !c.isRemoved());
        for (CarEntity c : cars) {
            Vec3 rel = c.position().subtract(position());
            double x = rel.dot(l), z = rel.dot(f);
            if (Math.abs(x) < 0.9 && z > -2.4 && z < 1.0 && Math.abs(rel.y) < 1.4 && Math.abs(c.getMeasuredSpeed()) < 0.05
                    && towedBy(c) == null) {
                c.startRiding(this, true, true);
                level().playSound(null, getX(), getY(), getZ(), com.motorworks.mc.Sounds.CHAIN_PLACE, SoundSource.NEUTRAL, 1f, 0.8f);
                return;
            }
        }
    }

    /** A trailer hitched to this car, if any. */
    private TrailerEntity towedBy(CarEntity car) {
        for (TrailerEntity t : level().getEntitiesOfClass(TrailerEntity.class, car.getBoundingBox().inflate(8), t -> t.towUuid != null)) {
            if (t.towUuid.equals(car.getUUID())) {
                return t;
            }
        }
        return null;
    }

    /** The client follows its own copy of the car, so position updates from the server would only fight it. */
    @Override
    protected net.minecraft.world.entity.InterpolationHandler createInterpolationHandler() {
        return new com.motorworks.mc.Following() {
            @Override
            public boolean interpolateTo(net.minecraft.world.entity.PositionPath to, float yaw, float pitch, boolean teleport) {
                return towingCar() != null;
            }

            @Override
            public net.minecraft.core.PositionAndRotation target() {
                return net.minecraft.core.PositionAndRotation.of(position(), getYRot(), getXRot());
            }
        };
    }

    // ------------------------------------------------------------------ interaction

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 where) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (held.getItem() instanceof DyeItem dye) {
            if (!client && dye.getDefaultInstance().get(net.minecraft.core.component.DataComponents.DYE).getId() != getColor()) {
                setColor(dye.getDefaultInstance().get(net.minecraft.core.component.DataComponents.DYE).getId());
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.DYE_USE, SoundSource.NEUTRAL, 1f, 1f);
            }
            return InteractionResult.SUCCESS;
        }
        WalkIn.Room room = WalkIn.roomOf(this);
        if (room != null && WalkIn.inside(this, player)) {
            double[] in = WalkIn.lookInside(this, player.getEyePosition(1f), player.getViewVector(1f));
            if (in == null || in[3] > 4.5) {
                return InteractionResult.PASS;
            }
            if (in[4] == 1 || in[4] == 3) {
                if (!client) {
                    setDoorOpen(in[4] == 1);
                }
                return InteractionResult.SUCCESS;
            }
            int seat = WalkIn.seatNear(room, TrailerType.CAMPER_SEATS, in, i -> seatFree(i));
            if (seat >= 0) {
                if (!client) {
                    pendingSeat = seat;
                    player.startRiding(this);
                    pendingSeat = -1;
                }
                return InteractionResult.SUCCESS;
            }
            if (in[4] == 2) {
                if (!client) {
                    SimpleContainer inv = storage();
                    player.openMenu(new SimpleMenuProvider(
                            (id, pinv, p) -> ChestMenu.threeRows(id, pinv, inv), Component.literal("Pantry")));
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
        double[] hit = localHit(player);
        if (hit == null) {
            return InteractionResult.PASS;
        }

        // the tongue: hitch / unhitch
        if (hit[2] > type.frontZ + 0.05) {
            if (!client) {
                toggleHitch(player);
            }
            return InteractionResult.SUCCESS;
        }

        if (type == TrailerType.HAULER) {
            if (!client) {
                if (isVehicle()) {
                    if (player.isSecondaryUseActive()) {
                        unloadCar();
                    } else {
                        player.sendOverlayMessage(Component.literal("Sneak + right-click to roll the car off"));
                    }
                } else {
                    player.sendOverlayMessage(Component.literal("Drive a car up onto the deck and get out to load it"));
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (type == TrailerType.UTILITY) {
            if (!client) {
                SimpleContainer inv = storage();
                player.openMenu(new SimpleMenuProvider(
                        (id, pinv, p) -> ChestMenu.threeRows(id, pinv, inv), Component.literal("Utility Trailer")));
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.BARREL_OPEN, SoundSource.NEUTRAL, 0.8f, 1f);
            }
            return InteractionResult.SUCCESS;
        }

        // camper: the door is on the kerb side (-x). Open it, then click it again to step in.
        boolean atDoor = hit[0] < -type.halfWidth + 0.1 && hit[2] > TrailerType.DOOR_ZR - 0.05 && hit[2] < TrailerType.DOOR_ZF + 0.05
                && hit[1] > TrailerType.DOOR_Y0 - 0.3 && hit[1] < TrailerType.DOOR_Y1;
        if (!atDoor) {
            if (!client) {
                player.sendOverlayMessage(Component.literal("The door's on the other side"));
            }
            return InteractionResult.PASS;
        }
        if (!client) {
            setDoorOpen(!isDoorOpen());                             // open it and walk in
        }
        return InteractionResult.SUCCESS;
    }

    private void toggleHitch(Player player) {
        if (towUuid != null) {
            towUuid = null;
            this.entityData.set(TOW, -1);
            player.sendOverlayMessage(Component.literal("Unhitched"));
            level().playSound(null, getX(), getY(), getZ(), com.motorworks.mc.Sounds.CHAIN_BREAK, SoundSource.NEUTRAL, 1f, 1f);
            return;
        }
        Vec3 coupler = coupler();
        CarEntity best = null;
        double bestD = 2.5 * 2.5;
        for (CarEntity car : level().getEntitiesOfClass(CarEntity.class, getBoundingBox().inflate(8),
                c -> !c.getCarType().isBike() && !c.isRemoved() && !c.isPassenger())) {
            if (car.hasPassenger(this) || car.getVehicle() == this || (type == TrailerType.HAULER && hasPassenger(car))) {
                continue;
            }
            double d = hitchOf(car).distanceToSqr(coupler);
            if (d < bestD && towedBy(car) == null) {
                best = car;
                bestD = d;
            }
        }
        if (best == null) {
            player.sendOverlayMessage(Component.literal("Back a car up to the tongue first"));
            return;
        }
        towUuid = best.getUUID();
        this.entityData.set(TOW, best.getId());
        follow(best);
        player.sendOverlayMessage(Component.literal("Hitched"));
        level().playSound(null, getX(), getY(), getZ(), com.motorworks.mc.Sounds.CHAIN_PLACE, SoundSource.NEUTRAL, 1f, 1.1f);
    }

    /** Car hauler: roll the car back off the deck onto the ground behind. */
    private void unloadCar() {
        for (Entity e : List.copyOf(getPassengers())) {
            if (e instanceof CarEntity car) {
                car.stopRiding();
                Vec3 spot = position().add(fwd(getYRot()).scale(type.rearZ - car.getCarType().extent()[2] - 0.4));
                car.snapTo(spot.x, getY(), spot.z, getYRot(), 0f);
                car.setDeltaMovement(Vec3.ZERO);
                if (level() instanceof ServerLevel sw) {
                    sw.getChunkSource().sendToTrackingPlayersAndSelf(car, net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket.of(car));
                }
                level().playSound(null, getX(), getY(), getZ(), com.motorworks.mc.Sounds.CHAIN_BREAK, SoundSource.NEUTRAL, 1f, 0.8f);
            }
        }
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel world, DamageSource source, float amount) {
        if (isInvulnerableToBase(source)) {
            return false;
        }
        if (level().isClientSide() || isRemoved()) {
            return true;
        }
        if (source.getEntity() instanceof Player in && WalkIn.inside(this, in)) {
            return false;
        }
        if (source.getEntity() instanceof Player player && !isVehicle()) {
            if (!player.getAbilities().instabuild) {
                ItemStack stack = new ItemStack(type.item);
                Data.putInt(stack, "Color", getColor());
                spawnAtLocation(world, stack);
            }
            if (storage != null) {
                Containers.dropContents(level(), this, storage);
            }
            discard();
            return true;
        }
        if (source.getEntity() instanceof Player player) {
            player.sendOverlayMessage(Component.literal(type == TrailerType.HAULER ? "Unload the car first" : "Someone's inside"));
        }
        return false;
    }

    // ------------------------------------------------------------------ passengers

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        if (type == TrailerType.HAULER) {
            return passenger instanceof CarEntity && getPassengers().isEmpty();
        }
        return type == TrailerType.CAMPER && passenger instanceof Player && getPassengers().size() < TrailerType.CAMPER_SEATS.length;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction positionUpdater) {
        if (!hasPassenger(passenger)) {
            return;
        }
        Vec3 l = left(getYRot()), f = fwd(getYRot());
        if (passenger instanceof CarEntity car) {
            Vec3 p = position().add(f.scale(TrailerType.DECK_Z));
            positionUpdater.accept(car, p.x, getY() + TrailerType.DECK_Y, p.z);
            car.setYRot(getYRot());
            car.yRotO = yRotO;
            return;
        }
        double[] s = TrailerType.CAMPER_SEATS[Math.max(0, seatIndex(passenger))];
        Vec3 p = position().add(l.scale(-s[0])).add(f.scale(s[1]));
        positionUpdater.accept(passenger, p.x, getY() + s[2], p.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (type == TrailerType.CAMPER) {
            return WalkIn.standUpSpot(this, WalkIn.CAMPER, TrailerType.CAMPER_SEATS[Math.max(0, seatIndex(passenger))][1]);
        }
        // step out of the door, on the kerb side
        Vec3 spot = position().add(left(getYRot()).scale(-(type.halfWidth + 0.7))).add(fwd(getYRot()).scale(0.12));
        AABB box = passenger.getBoundingBox().move(spot.x - passenger.getX(), getY() + 0.05 - passenger.getY(), spot.z - passenger.getZ());
        if (level().noCollision(passenger, box)) {
            return new Vec3(spot.x, getY() + 0.05, spot.z);
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        Integer was = level().isClientSide() ? null : seatOf.remove(passenger.getId());
        if (was != null) {
            leftSeat.put(passenger.getId(), was);
            syncSeats();
        }
    }

    // ------------------------------------------------------------------ properties

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith(Entity other) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(type.item);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
        CompoundTag nbt = Saves.open(view);
        if (nbt.contains("Color")) {
            setColor(nbt.getIntOr("Color", 0));
        }
        towUuid = nbt.read("Tow", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        if (storage() != null && nbt.contains("Items")) {
            NonNullList<ItemStack> list = NonNullList.withSize(storage.getContainerSize(), ItemStack.EMPTY);
            ContainerHelper.loadAllItems(view.childOrEmpty("Items"), list);
            for (int i = 0; i < list.size(); i++) {
                storage.setItem(i, list.get(i));
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("Color", getColor());
        if (towUuid != null) {
            nbt.store("Tow", net.minecraft.core.UUIDUtil.CODEC, towUuid);
        }
        if (storage != null) {
            NonNullList<ItemStack> list = NonNullList.withSize(storage.getContainerSize(), ItemStack.EMPTY);
            for (int i = 0; i < storage.getContainerSize(); i++) {
                list.set(i, storage.getItem(i));
            }
            ContainerHelper.saveAllItems(view.child("Items"), list);
        }
        Saves.close(view, nbt);
    }
}
