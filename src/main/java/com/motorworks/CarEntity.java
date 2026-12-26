package com.motorworks;

import net.minecraft.storage.WriteView;
import net.minecraft.storage.ReadView;
import com.motorworks.mc.Saves;
import com.motorworks.mc.Data;
import com.motorworks.mc.Ids;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A drivable car.
 *
 * Driving is simulated on the driver's client (exactly like boats and horses are) and synced to the server via
 * the vanilla vehicle-move packet. Unoccupied cars are simulated on the server. Everyone else just interpolates.
 */
public class CarEntity extends Entity implements HasCargo {
    @Override
    public net.minecraft.inventory.SimpleInventory hold() {
        return locked ? null : cargo();                          // (a locked car keeps hoppers out as well)
    }

    /** The tank, for anything that pours fuel in. */
    private final com.motorworks.fuel.FuelStore tank = new com.motorworks.fuel.FuelStore() {
        @Override
        public double getFuel() {
            return CarEntity.this.getFuel();
        }

        @Override
        public double fuelCapacity() {
            return CarEntity.this.fuelCapacity();
        }

        @Override
        public void setFuel(double litres) {
            CarEntity.this.setFuel(litres);
        }
    };

    private static final TrackedData<Integer> COLOR = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    /** Model year and upgrades, packed by {@link CarSpec}. */
    private static final TrackedData<Integer> SPEC = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    /** Car audio: -1 off, 0..n radio station, RADIO_CD = the CD in the slot. Everyone in the car hears it. */
    private static final TrackedData<Integer> RADIO = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    /** The CD in the slot: "" empty, "file:<song file>" a burned CD, or "disc:<item id>" a music disc. */
    private static final TrackedData<String> CD = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.STRING);
    /** Indicators: 0 off, 1 left, 2 right, 3 hazards. */
    private static final TrackedData<Integer> SIGNAL = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    /** Police cars: 0 off, 1 lights, 2 lights and siren. */
    private static final TrackedData<Integer> LIGHTS = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> POLICE_MODE = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    /** Police radio channel 1..9. */
    private static final TrackedData<Integer> RADIO_CHANNEL = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    /** The laptop mounted in a police car (empty if none). */
    private static final TrackedData<ItemStack> LAPTOP = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.ITEM_STACK);
    /** Litres in the tank; -1 = never set (a brand new car comes full). */
    private static final TrackedData<Float> FUEL = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.FLOAT);
    /** The fuel filler door is open; a pump's nozzle is in the filler. */
    private static final TrackedData<Boolean> FUEL_DOOR = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> NOZZLE_IN = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    /** The number plate; empty = the car's own registration, made from its id. */
    private static final TrackedData<String> PLATE = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.STRING);
    /** Number plate style: 0 classic, 1 yellow, 2 black, 3 blue, 4 green. */
    private static final TrackedData<Integer> PLATE_STYLE = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    /** Open doors: bit (2 * door + side), side 0 left / 1 right. */
    private static final TrackedData<Integer> DOORS = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    /** Who sits where: "entityId:seat,..." (the driver is whoever is in seat 0). */
    private static final TrackedData<String> SEATS = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.STRING);
    /** Mechanical condition, 100 = as new. Crashes wear it down; a Repair Kit or a Car Lift puts it right. */
    private static final TrackedData<Float> CONDITION = DataTracker.registerData(CarEntity.class, TrackedDataHandlerRegistry.FLOAT);
    public static final int SIGNAL_OFF = 0, SIGNAL_LEFT = 1, SIGNAL_RIGHT = 2, SIGNAL_HAZARD = 3;

    /** Whoever placed (or bought) the car; only they can lock and unlock it. */
    private java.util.UUID owner;
    private boolean locked;
    private float signalStartYaw;
    private int lockFlash, signalBeforeFlash;
    public static final int RADIO_CD = 99;
    /** Set by the client initializer: whether this player wants rough roads to shake the car. */
    public static BooleanSupplier shakeHook = () -> false;
    private static final double[] STEP_HEIGHTS = {0.07, 0.13, 0.19, 0.3, 0.5, 0.75, 1.02};

    /** Set by the client initializer; starts the looping engine sound for a car that just got a driver. */
    public static Consumer<CarEntity> engineSoundHook = car -> {
    };

    /** Set by the client initializer; true while the driver holds the handbrake key (jump). Always false on a server. */
    public static BooleanSupplier handbrakeHook = () -> false;

    /** Set by the client initializer: tells the server which breakable blocks the driver's car just went through. */
    public static java.util.function.BiConsumer<CarEntity, List<BlockPos>> smashHook = (car, blocks) -> {
    };
    /** Client: whether this server lets cars smash through things (sent on joining). */
    public static boolean smashAllowed = true;

    private final CarType carType;

    // ---- physics state ----
    private float steerAngle;          // front wheel angle in degrees, positive = left (boats; cars keep theirs in physics)
    /** Tyres, weight and grip. Lives wherever the car is simulated: the driver's client, or the server when parked. */
    private final CarPhysics physics = new CarPhysics();
    private boolean driving;
    private int airTicks;
    private int bumpTicks, stepTicks;
    /** Halfway up a slope or a step: not resting on anything this instant, but not flying either. */
    private boolean holding;

    private boolean grounded() {
        return isOnGround() || holding;
    }
    /** A trailer on the hook reports its weight here every tick. */
    private int towTicks;
    private double towMass;
    /** Server: ticks left of being shoved along by another car. */
    private int shoveTicks;
    /** Manual gearbox (driver's client only). */
    public boolean manual;
    private int manualGear = 1;
    private int hornCooldown;
    /** Cruise control set speed in blocks/tick; 0 = off. Lives on the driver's client, which is where the car is simulated. */
    private double cruiseSpeed;
    /** Ticks left of the torque cut while the gearbox changes up. */
    private int shiftCut;
    private double lastLongAccel;

    // ---- remote interpolation ----
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYaw;

    // ---- values used by the renderer / sound (valid on both sides) ----
    public float wheelSpin, prevWheelSpin;          // degrees
    public float visualSteer, prevVisualSteer;      // degrees, positive = left
    public float bodyRoll, prevBodyRoll;            // degrees
    public float bodyPitch, prevBodyPitch;          // degrees, suspension (positive = nose down)
    public float groundPitch, prevGroundPitch;      // degrees, the whole car following the terrain (positive = nose down)
    public float groundRoll, prevGroundRoll;        // degrees (positive = left side up)
    public float bodyHeave, prevBodyHeave;          // blocks, the body bobbing on its springs
    private float heaveVel;
    /** 0..1: how hard the back and front tyres are sliding, and the driven wheels spinning, for smoke, marks and squeal. */
    public float rearSkid, frontSkid, wheelspin;
    /** What it's driving on, refreshed every tick (null in the air). */
    public BlockState groundState;
    public Surface surface = Surface.HARD;
    public float stepOffset, prevStepOffset;        // blocks; negative right after climbing a ledge, eases back to 0
    private float rollVel, pitchVel;                // suspension spring velocities
    private boolean wasGrounded = true;
    private double lastVy;
    private int gear = 1;                           // 1..n, 0 = neutral (parked), -1 = reverse
    /** Counts down from SHIFT_ANIM_TICKS after every gear change; drives the driver's hand-to-shifter animation. */
    public int shiftAnim;
    public static final int SHIFT_ANIM_TICKS = 12;
    private float rpm;                              // 0..1
    private double measuredSpeed;                   // signed forward speed in blocks/tick
    private double prevMeasuredSpeed;
    private float yawVelocity;
    /** Server: where it was last tick, and its evened-out movement per tick. */
    private double trailX, trailZ, paceX, paceZ;
    private float trailYaw, paceYaw;
    private boolean engineStarted;

    public CarEntity(EntityType<?> type, World world, CarType carType) {
        super(type, world);
        this.carType = carType;
        this.dataTracker.set(COLOR, carType.defaultColor);
        this.dataTracker.set(SPEC, carType.defaultSpec());
    }

    // ------------------------------------------------------------------ data

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        // NOTE: runs from the Entity constructor, before our fields are assigned.
        builder.add(COLOR, 14);
        builder.add(SPEC, CarSpec.DEFAULT);
        builder.add(RADIO, -1);
        builder.add(CD, "");
        builder.add(SIGNAL, 0);
        builder.add(POLICE_MODE, 0);
        builder.add(LIGHTS, 0);
        builder.add(RADIO_CHANNEL, 1);
        builder.add(LAPTOP, ItemStack.EMPTY);
        builder.add(FUEL, -1f);
        builder.add(FUEL_DOOR, false);
        builder.add(NOZZLE_IN, false);
        builder.add(PLATE, "");
        builder.add(PLATE_STYLE, 0);
        builder.add(DOORS, 0);
        builder.add(SEATS, "");
        builder.add(CONDITION, 100f);
    }

    @Override
    protected void readCustomData(ReadView view) {
        NbtCompound nbt = Saves.open(view);
        if (nbt.contains("Color")) {
            setColor(nbt.getInt("Color", 0));
        }
        if (nbt.contains("Spec")) {
            setSpec(nbt.getInt("Spec", 0));
        }
        if (nbt.contains("Radio")) {
            setRadio(nbt.getInt("Radio", 0));
        }
        setCd(nbt.getString("Cd", ""));
        nbt.get("Owner", net.minecraft.util.Uuids.INT_STREAM_CODEC).ifPresent(id -> owner = id);
        locked = nbt.getBoolean("Locked", false);
        setLights(nbt.getInt("Lights", 0));
        if (nbt.contains("RadioChannel")) {
            setRadioChannel(nbt.getInt("RadioChannel", 0));
        }
        setLaptop(nbt.contains("Laptop") ? view.read("Laptop", ItemStack.CODEC).orElse(ItemStack.EMPTY) : ItemStack.EMPTY);
        if (nbt.contains("Fuel")) {
            setFuel(nbt.getDouble("Fuel", 0.0));
        }
        if (nbt.contains("Condition")) {
            setCondition(nbt.getFloat("Condition", 0f));
        }
        setPlate(nbt.getString("Plate", ""));
        setPlateStyle(nbt.getInt("PlateStyle", 0));
        if (cargo() != null && nbt.contains("Cargo")) {
            net.minecraft.util.collection.DefaultedList<ItemStack> list = net.minecraft.util.collection.DefaultedList.ofSize(cargo.size(), ItemStack.EMPTY);
            net.minecraft.inventory.Inventories.readData(view.getReadView("Cargo"), list);
            for (int i = 0; i < list.size(); i++) {
                cargo.setStack(i, list.get(i));
            }
        }
    }

    @Override
    protected void writeCustomData(WriteView view) {
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("Color", getColor());
        nbt.putInt("Spec", getSpec());
        nbt.putInt("Radio", getRadio());
        nbt.putString("Cd", getCd());
        if (owner != null) {
            nbt.put("Owner", net.minecraft.util.Uuids.INT_STREAM_CODEC, owner);
        }
        nbt.putBoolean("Locked", locked);
        nbt.putInt("Lights", getLights());
        nbt.putInt("RadioChannel", getRadioChannel());
        if (!getLaptop().isEmpty()) {
            view.put("Laptop", ItemStack.CODEC, getLaptop());
        }
        nbt.putDouble("Fuel", getFuel());
        nbt.putFloat("Condition", getCondition());
        if (!this.dataTracker.get(PLATE).isEmpty()) {
            nbt.putString("Plate", this.dataTracker.get(PLATE));
        }
        nbt.putInt("PlateStyle", getPlateStyle());
        if (cargo != null) {
            net.minecraft.util.collection.DefaultedList<ItemStack> list = net.minecraft.util.collection.DefaultedList.ofSize(cargo.size(), ItemStack.EMPTY);
            for (int i = 0; i < cargo.size(); i++) {
                list.set(i, cargo.getStack(i));
            }
            net.minecraft.inventory.Inventories.writeData(view.get("Cargo"), list);
        }
        Saves.close(view, nbt);
    }

    // ------------------------------------------------------------------ fuel

    public double fuelCapacity() {
        return carType.fuelCapacity();
    }

    public double getFuel() {
        float f = this.dataTracker.get(FUEL);
        return f < 0f ? fuelCapacity() : f;
    }

    public void setFuel(double litres) {
        this.dataTracker.set(FUEL, (float) MathHelper.clamp(litres, 0.0, fuelCapacity()));
    }

    public boolean hasFuel() {
        return carType.sail || getFuel() > 0.0;
    }

    // ------------------------------------------------------------------ condition

    public float getCondition() {
        return this.dataTracker.get(CONDITION);
    }

    public void setCondition(float condition) {
        this.dataTracker.set(CONDITION, MathHelper.clamp(condition, 0f, 100f));
    }

    /** Too battered to run at all. */
    public boolean isBroken() {
        return getCondition() <= 0f;
    }

    /** A knock: takes some condition off (unless the server has damage switched off, or the driver is in creative). */
    public void wear(float amount) {
        if (getEntityWorld().isClient() || amount <= 0 || !MotorRules.on(getEntityWorld(), MotorRules.CAR_DAMAGE)
                || getControllingPassenger() instanceof PlayerEntity p && p.getAbilities().creativeMode) {
            return;
        }
        boolean was = isBroken();
        setCondition(getCondition() - amount);
        if (!was && isBroken()) {
            getEntityWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.NEUTRAL, 1f, 0.5f);
            if (getControllingPassenger() instanceof PlayerEntity p) {
                p.sendMessage(net.minecraft.text.Text.literal("It's broken down! Use a Repair Kit, or put it on a Car Lift"), true);
            }
        }
    }

    /** How good it is off the tarmac, 0..1: the model, plus its suspension. */
    public double offroad() {
        return MathHelper.clamp(carType.offroad() + new double[]{0, -0.2, 0.25}[CarSpec.suspension(getSpec())], 0, 1);
    }

    /** Called every tick by a trailer on the hook. */
    public void tow(double mass) {
        towTicks = 3;
        towMass = mass;
    }

    private int hoistTicks;
    private double hoistY;

    /** Server: a car lift is holding it up at this height. */
    public void hoist(double y) {
        hoistTicks = 3;
        hoistY = y;
    }

    /** The same, easing it over the middle of the lift as it goes. */
    public void hoistAt(double x, double y, double z) {
        hoist(y);
        setPosition(getX() + (x - getX()) * 0.08, getY(), getZ() + (z - getZ()) * 0.08);
    }

    public boolean isHoisted() {
        return hoistTicks > 0;
    }

    /** Server: standing on a turntable, which eases it to the middle and carries it round. */
    public void turnWith(double x, double y, double z, float degrees) {
        hoistAt(x, y, z);
        setYaw(getYaw() + degrees);
    }

    /** Server: another car has run into this one. */
    public void shove(double vx, double vz) {
        Vec3d v = getVelocity();
        setVelocity(v.x + vx, v.y, v.z + vz);
        velocityDirty = true;
        shoveTicks = 30;
    }

    public boolean isElectric() {
        return carType.electric;
    }

    /** Longest number plate, and the characters a plate may have. */
    public static final int PLATE_MAX = 8;

    /** Cleans up typed plate text: upper case, letters, digits, spaces and dashes, at most PLATE_MAX long. */
    public static String cleanPlate(String s) {
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toUpperCase(java.util.Locale.ROOT).toCharArray()) {
            if ((ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9') || ch == ' ' || ch == '-') {
                sb.append(ch);
            }
            if (sb.length() >= PLATE_MAX) {
                break;
            }
        }
        return sb.toString().trim();
    }

    /** What's on the number plates: the owner's choice, or a registration made from the car's id (like ABC-123). */
    public String getPlate() {
        String p = this.dataTracker.get(PLATE);
        if (!p.isEmpty()) {
            return p;
        }
        long h = Math.abs(getUuid().getLeastSignificantBits() ^ getUuid().getMostSignificantBits());
        String letters = "ABCDEFGHJKLMNPRSTUVWXYZ";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            sb.append(letters.charAt((int) (h % letters.length())));
            h /= letters.length();
        }
        return sb.append('-').append(String.format(java.util.Locale.ROOT, "%03d", h % 1000)).toString();
    }

    public void setPlate(String plate) {
        this.dataTracker.set(PLATE, cleanPlate(plate == null ? "" : plate));
    }

    public static final String[] PLATE_STYLES = {"Classic", "Yellow", "Black", "Blue", "Green"};

    public int getPlateStyle() {
        return this.dataTracker.get(PLATE_STYLE);
    }

    public void setPlateStyle(int style) {
        this.dataTracker.set(PLATE_STYLE, Math.floorMod(style, PLATE_STYLES.length));
    }

    // ------------------------------------------------------------------ doors and seats

    /** Client: how far each door is open, for the renderer. */
    public final float[] doorAnim = new float[8], prevDoorAnim = new float[8];
    private final int[] doorTimer = new int[8];
    private final java.util.Map<Integer, Integer> seatMap = new java.util.HashMap<>();
    private String seatCache = null;
    private final java.util.Map<Integer, Integer> seatParsed = new java.util.HashMap<>();
    private int pendingSeat = -1;
    private final java.util.Map<Integer, Integer> leftSeat = new java.util.HashMap<>();
    /** Client: plays the first-person reach to a door handle (model-space point). */
    public static java.util.function.BiConsumer<CarEntity, double[]> localDoorAnim;

    public boolean isDoorOpen(int i) {
        return (this.dataTracker.get(DOORS) & (1 << i)) != 0;
    }

    public void setDoorOpen(int i, boolean open) {
        int bits = this.dataTracker.get(DOORS);
        int nb = open ? bits | (1 << i) : bits & ~(1 << i);
        if (nb != bits) {
            this.dataTracker.set(DOORS, nb);
            getEntityWorld().playSound(null, getX(), getY(), getZ(), open ? SoundEvents.BLOCK_IRON_DOOR_OPEN : SoundEvents.BLOCK_IRON_DOOR_CLOSE,
                    SoundCategory.NEUTRAL, 0.45f, open ? 1.5f : 1.7f);
        }
        if (open) {
            doorTimer[i] = 0;
        }
    }

    /** Which door (2 * door + side) this player is looking at from outside, within reach; -1 for none. */
    // ------------------------------------------------------------ cargo (box truck)

    private net.minecraft.inventory.SimpleInventory cargo;

    /** The cargo hold, or null for vehicles without one. */
    public net.minecraft.inventory.SimpleInventory cargo() {
        if (cargo == null && carType.cargoSlots() > 0) {
            cargo = new net.minecraft.inventory.SimpleInventory(carType.cargoSlots());
        }
        return cargo;
    }

    /** Is the player standing behind the vehicle, facing its back (the cargo doors)? */
    public boolean lookingAtRear(PlayerEntity player) {
        double r = Math.toRadians(getYaw());
        Vec3d left = new Vec3d(Math.cos(r), 0, Math.sin(r)), fwd = new Vec3d(-Math.sin(r), 0, Math.cos(r));
        Vec3d e = player.getCameraPosVec(1f).subtract(getEntityPos()), d = player.getRotationVec(1f);
        float[] ext = carType.extent();
        double ex = e.dotProduct(left), ez = e.dotProduct(fwd), dz = d.dotProduct(fwd), dx = d.dotProduct(left);
        if (ez > ext[1] + 0.1 || dz <= 0.05) {
            return false;
        }
        double t = (ext[1] - ez) / dz;
        double hx = ex + dx * t, hy = e.y + d.y * t;
        return t < 4 && Math.abs(hx) < ext[0] && hy > 0.2 && hy < ext[3];
    }

    private void openCargo(PlayerEntity player) {
        net.minecraft.inventory.SimpleInventory inv = cargo();
        boolean small = inv.size() <= 27;
        player.openHandledScreen(new net.minecraft.screen.SimpleNamedScreenHandlerFactory(
                (id, pinv, p) -> small ? net.minecraft.screen.GenericContainerScreenHandler.createGeneric9x3(id, pinv, inv)
                        : net.minecraft.screen.GenericContainerScreenHandler.createGeneric9x6(id, pinv, inv),
                net.minecraft.text.Text.literal(carType == CarType.RV ? "Pantry" : carType.design != null ? carType.design.cargoName() : "Cargo")));
        getEntityWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_BARREL_OPEN, SoundCategory.NEUTRAL, 1f, 0.8f);
    }

    /** How far from a door (blocks, from the side of your body) you can open it. */
    public static final double DOOR_REACH = 1.0;
    /** Set by lookedAtDoor: a door was in your sights but you were too far from it. */
    private boolean tooFar;

    public int lookedAtDoor(PlayerEntity player) {
        CarType.Door[] ds = carType.doors();
        if (ds.length == 0) {
            return -1;
        }
        double r = Math.toRadians(getYaw());
        Vec3d left = new Vec3d(Math.cos(r), 0, Math.sin(r)), fwd = new Vec3d(-Math.sin(r), 0, Math.cos(r));
        Vec3d e = player.getCameraPosVec(1f).subtract(getEntityPos()), d = player.getRotationVec(1f);
        double base = stepOffset + rideOffset() + carType.bodyLift();
        double ex = e.dotProduct(left), ez = e.dotProduct(fwd), ey = e.y - base;
        double dx = d.dotProduct(left), dz = d.dotProduct(fwd), dy = d.y;
        Vec3d feet = player.getEntityPos().subtract(getEntityPos());
        double fx = feet.dotProduct(left), fz = feet.dotProduct(fwd);
        int best = -1;
        double bestT = 4.0;
        tooFar = false;
        for (int i = 0; i < ds.length * 2; i++) {
            CarType.Door door = ds[i / 2];
            double sgn = i % 2 == 0 ? 1 : -1;
            if (!door.on(i % 2)) {
                continue;                                    // no door on that side
            }
            if (ex * sgn < door.xo - 0.05 || Math.abs(dx) < 1e-6) {
                continue;                                    // stand on that side, outside the car
            }
            double t = (sgn * door.xo - ex) / dx;
            if (t <= 0 || t >= bestT) {
                continue;
            }
            double hz = ez + dz * t, hy = ey + dy * t;
            double top = door.window ? door.top : door.belt + 0.15;
            if (hz >= door.zr - 0.05 && hz <= Math.max(door.zf, door.window ? door.bzf : door.zf) + 0.05 && hy >= door.sill - 0.1 && hy <= top) {
                // within a block of the door: the gap between your side and the door skin, and not off past its ends
                double gap = fx * sgn - 0.3 - door.xo;
                double along = Math.max(0, Math.max(door.zr - fz, fz - door.zf) - 0.3);
                if (gap > DOOR_REACH || along > DOOR_REACH) {
                    tooFar = true;
                    continue;
                }
                best = i;
                bestT = t;
            }
        }
        return best;
    }

    /** Seat this passenger sits in. */
    public int seatOf(Entity passenger) {
        java.util.Map<Integer, Integer> map = seats();
        Integer st = map.get(passenger.getId());
        if (st != null && st < carType.seats.length) {
            return st;
        }
        int i = getPassengerList().indexOf(passenger);
        return Math.max(0, Math.min(i, carType.seats.length - 1));
    }

    private java.util.Map<Integer, Integer> seats() {
        if (!getEntityWorld().isClient()) {
            return seatMap;
        }
        String str = this.dataTracker.get(SEATS);
        if (!str.equals(seatCache)) {
            seatCache = str;
            seatParsed.clear();
            for (String part : str.split(",")) {
                int c = part.indexOf(':');
                if (c > 0) {
                    try {
                        seatParsed.put(Integer.parseInt(part.substring(0, c)), Integer.parseInt(part.substring(c + 1)));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return seatParsed;
    }

    private void syncSeats() {
        StringBuilder sb = new StringBuilder();
        for (java.util.Map.Entry<Integer, Integer> en : seatMap.entrySet()) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(en.getKey()).append(':').append(en.getValue());
        }
        this.dataTracker.set(SEATS, sb.toString());
    }

    public boolean seatTaken(int seat) {
        for (Entity p : getPassengerList()) {
            if (seatOf(p) == seat) {
                return true;
            }
        }
        return false;
    }

    /** The free seat a door leads to: the driver's seat for the front-left door, else the nearest seat on that side. */
    public int seatForDoor(int door) {
        CarType.Door[] ds = carType.doors();
        if (door < 0 || door / 2 >= ds.length) {
            return -1;
        }
        CarType.Door d = ds[door / 2];
        double side = door % 2 == 0 ? 1 : -1, zc = (d.zr + d.zf) / 2;
        if (door == 0 && !seatTaken(0)) {
            return 0;
        }
        int best = -1;
        double bestScore = 1e9;
        for (int i = 0; i < carType.seats.length; i++) {
            if (seatTaken(i)) {
                continue;
            }
            double[] seat = carType.seats[i];
            boolean sameSide = Math.signum(-seat[0]) == side || Math.abs(seat[0]) < 0.2;
            if (!(d.anySeat || sameSide || ds.length == 1)) {
                continue;
            }
            double score = Math.abs(seat[1] - zc) + (sameSide ? 0 : 3) + (i == 0 ? 0.6 : 0);
            if (score < bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    /** The door nearest a seat (for getting out): on its side if there is one, else the nearest anywhere. */
    public int doorForSeat(int seat) {
        CarType.Door[] ds = carType.doors();
        if (ds.length == 0 || seat < 0 || seat >= carType.seats.length) {
            return -1;
        }
        double[] st = carType.seats[seat];
        int side = -st[0] > 0 ? 0 : 1;
        int best = -1;
        double bd = 1e9;
        for (int i = 0; i < ds.length * 2; i++) {
            CarType.Door d = ds[i / 2];
            if (!d.on(i % 2)) {
                continue;
            }
            double dd = Math.abs((d.zr + d.zf) / 2 - st[1]) + (i % 2 == side ? 0 : 1.5);
            if (dd < bd) {
                bd = dd;
                best = i;
            }
        }
        return best;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!getEntityWorld().isClient()) {
            int seat = pendingSeat;
            if (seat < 0 || seatMap.containsValue(seat)) {
                seat = 0;
                for (int i = 0; i < carType.seats.length; i++) {
                    if (!seatMap.containsValue(i)) {
                        seat = i;
                        break;
                    }
                }
            }
            seatMap.put(passenger.getId(), seat);
            syncSeats();
        }
    }

    public boolean isFuelDoorOpen() {
        return this.dataTracker.get(FUEL_DOOR);
    }

    public void setFuelDoorOpen(boolean open) {
        if (open != isFuelDoorOpen()) {
            this.dataTracker.set(FUEL_DOOR, open);
            getEntityWorld().playSound(null, getX(), getY(), getZ(), open ? SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN : SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE,
                    SoundCategory.NEUTRAL, 0.35f, 1.9f);
        }
    }

    public boolean isNozzleIn() {
        return this.dataTracker.get(NOZZLE_IN);
    }

    public void setNozzleIn(boolean in) {
        this.dataTracker.set(NOZZLE_IN, in);
    }

    /** The fuel filler in world space (relative to the car's position), at the given yaw. */
    public Vec3d fuelCapOffset(float yaw) {
        float[] c = carType.fuelCap();
        return toWorldOffset(new Vec3d(c[0] - 0.02, c[1] + rideOffset(), c[2]), yaw, 0f, 0f);
    }

    /** How close you have to stand to the fuel filler to reach it: one block. */
    public static final double FUEL_CAP_REACH = 1.0;

    /** Is this player standing by the fuel filler and looking right at it? */
    public boolean lookingAtFuelCap(PlayerEntity player) {
        Vec3d eye = player.getCameraPosVec(1f);
        Vec3d dir = player.getRotationVec(1f);
        Vec3d cap = getEntityPos().add(fuelCapOffset(getYaw()));
        double dx = cap.x - player.getX(), dz = cap.z - player.getZ();
        if (dx * dx + dz * dz > FUEL_CAP_REACH * FUEL_CAP_REACH) {
            return false;                                // too far away: walk up to it
        }
        Vec3d rel = cap.subtract(eye);
        double t = rel.dotProduct(dir);
        if (t < 0.1 || t > 2.6) {
            return false;
        }
        return rel.subtract(dir.multiply(t)).length() < 0.32;
    }

    /** Client: fuel door swing for the renderer, 0 shut .. 1 open. */
    public float prevFuelDoorAnim, fuelDoorAnim;
    /** Client: plays the first-person arm animation for opening the filler (0), putting the nozzle in (1), or closing it (2). */
    public static java.util.function.BiConsumer<CarEntity, Integer> localFuelAnim;

    private int outOfGasNag;

    /** Server: burns fuel while someone is driving. Roughly 3-5 km of driving on a full tank. */
    private void tickFuel() {
        if (carType.sail || !(getControllingPassenger() instanceof PlayerEntity driver)
                || !MotorRules.on(getEntityWorld(), MotorRules.CAR_FUEL)) {
            return;
        }
        if (isFuelDoorOpen() && !isNozzleIn() && Math.abs(measuredSpeed) > 0.08) {
            setFuelDoorOpen(false);                                  // it swings shut once you drive off
        }
        double fuel = getFuel();
        if (fuel <= 0.0) {
            if (driver.forwardSpeed != 0f && outOfGasNag-- <= 0) {
                driver.sendMessage(net.minecraft.text.Text.literal(isElectric() ? "Battery flat! Charge up at a gas pump"
                        : "Out of gas! Fill up at a gas pump or pour in a gas can"), true);
                outOfGasNag = 40;
            }
            return;
        }
        double moving = Math.abs(measuredSpeed);
        double use = (0.0008                                          // idling
                + moving * 0.0050                                     // per block travelled
                + Math.max(0f, driver.forwardSpeed) * 0.0014)         // foot on the gas
                * carType.fuelUse();                                  // and how thirsty this car is
        int spec = getSpec();
        if (carType.design != null) {
            use *= 1.0;                                               // (a showroom car's own figures already allow for its age)
        } else if (CarSpec.era(spec) == CarSpec.SEVENTIES) {
            use *= 1.4;                                               // thirsty old V8s
        } else if (CarSpec.era(spec) == CarSpec.MODERN) {
            use *= 0.8;
        }
        use *= 1.0 + 0.1 * CarSpec.engine(spec);
        if (isElectric()) {
            use *= 0.7;
        }
        setFuel(fuel - use);
        if (fuel - use <= 0.0) {
            outOfGasNag = 0;
        }
    }

    // ---------------------------------------------------------- signals, police, locks

    public int getSignal() {
        return this.dataTracker.get(SIGNAL);
    }

    /** Driver's indicator keys: pressing the same side again cancels it; hazards toggle. */
    public void setSignal(int signal) {
        int now = getSignal();
        int next = signal == now ? SIGNAL_OFF : signal;
        this.dataTracker.set(SIGNAL, MathHelper.clamp(next, 0, 3));
        signalStartYaw = getYaw();
    }

    public int getPoliceMode() {
        return this.dataTracker.get(POLICE_MODE);
    }

    public void setPoliceMode(int mode) {
        this.dataTracker.set(POLICE_MODE, carType == CarType.POLICE ? Math.floorMod(mode, 3) : 0);
    }

    public int getRadioChannel() {
        return this.dataTracker.get(RADIO_CHANNEL);
    }

    public void setRadioChannel(int ch) {
        this.dataTracker.set(RADIO_CHANNEL, MathHelper.clamp(ch, 1, 9));
    }

    public ItemStack getLaptop() {
        return this.dataTracker.get(LAPTOP);
    }

    public void setLaptop(ItemStack stack) {
        this.dataTracker.set(LAPTOP, stack.copy());
    }

    public void setOwner(java.util.UUID owner) {
        this.owner = owner;
    }

    public java.util.UUID getOwner() {
        return owner;
    }

    /** The lights switch: 0 auto (on after dark while driven), 1 on, 2 high beam, 3 off. */
    public int getLights() {
        return this.dataTracker.get(LIGHTS);
    }

    public void setLights(int mode) {
        this.dataTracker.set(LIGHTS, Math.floorMod(mode, 4));
    }

    public boolean isLocked() {
        return locked;
    }

    /** Locks or unlocks the car for its owner (by hand or with the key fob); an unclaimed car becomes theirs. */
    public void toggleLock(PlayerEntity player) {
        if (owner == null) {
            owner = player.getUuid();
        }
        if (!owner.equals(player.getUuid())) {
            player.sendMessage(net.minecraft.text.Text.literal("This isn't your car"), true);
            return;
        }
        locked = !locked;
        player.sendMessage(net.minecraft.text.Text.literal(locked ? "Locked" : "Unlocked"), true);
        getEntityWorld().playSound(null, getX(), getY(), getZ(), ModSounds.HORN, SoundCategory.NEUTRAL, 0.5f, locked ? 1.9f : 1.6f);
        flashLights(locked ? 12 : 22);                              // the indicators flash to confirm
    }

    public void flashLights(int ticks) {
        if (lockFlash == 0) {
            signalBeforeFlash = getSignal();
        }
        this.dataTracker.set(SIGNAL, SIGNAL_HAZARD);
        lockFlash = ticks;
    }

    /** Whether this player may use the car (it's unlocked, or it's theirs). */
    public boolean allows(PlayerEntity player) {
        return !locked || owner == null || owner.equals(player.getUuid()) || player.isCreativeLevelTwoOp();
    }

    /** Indicators switch themselves off once a turn is finished, like the real thing. */
    private void tickSignals() {
        if (lockFlash > 0) {
            if (--lockFlash == 0) {
                this.dataTracker.set(SIGNAL, signalBeforeFlash);
            }
            return;
        }
        int s = getSignal();
        if (s == SIGNAL_LEFT || s == SIGNAL_RIGHT) {
            float turned = MathHelper.wrapDegrees(getYaw() - signalStartYaw);
            if (Math.abs(turned) > 50f && Math.abs(yawVelocity) < 0.8f) {
                this.dataTracker.set(SIGNAL, SIGNAL_OFF);
            }
        }
    }

    public CarType getCarType() {
        return carType;
    }

    public int getColor() {
        return Palette.clamp(this.dataTracker.get(COLOR));
    }

    public void setColor(int color) {
        this.dataTracker.set(COLOR, Palette.clamp(color));
    }

    public int getSpec() {
        return this.dataTracker.get(SPEC);
    }

    public void setSpec(int spec) {
        this.dataTracker.set(SPEC, carType.onlyEra >= 0 ? CarSpec.withEra(spec, carType.onlyEra) : spec);
    }

    /** "1959 Marlowe Belvoir" */
    public net.minecraft.text.Text modelText() {
        net.minecraft.text.MutableText name = net.minecraft.text.Text.translatable("item.motorworks." + carType.id);
        return carType.brand == CarType.Brand.NONE ? name : net.minecraft.text.Text.literal(carType.year(getEra()) + " ").append(name);
    }

    public int getRadio() {
        return this.dataTracker.get(RADIO);
    }

    public void setRadio(int radio) {
        this.dataTracker.set(RADIO, radio);
    }

    public String getCd() {
        return this.dataTracker.get(CD);
    }

    public void setCd(String cd) {
        this.dataTracker.set(CD, cd == null ? "" : cd);
    }

    /** Pops the CD out of the slot as an item next to the car. */
    public void ejectCd() {
        ItemStack stack = CdItem.fromSlot(getCd());
        if (!stack.isEmpty() && !getEntityWorld().isClient()) {
            spill(stack, 1.0f);
        }
        setCd("");
        if (getRadio() == RADIO_CD) {
            setRadio(-1);
        }
    }

    public int getEra() {
        return CarSpec.era(getSpec());
    }

    /** Effective numbers: the model's base values scaled by model year and upgrades. */
    public double maxSpeed() {
        return carType.maxSpeed * CarSpec.speedMul(getSpec());
    }

    public double accel() {
        return carType.accel * CarSpec.accelMul(getSpec());
    }

    public double brake() {
        return carType.brake * CarSpec.brakeMul(getSpec());
    }

    /** Body ride-height change from the suspension upgrade (blocks). */
    public float rideOffset() {
        return CarSpec.rideOffset(getSpec());
    }

    /**
     * Turns an offset in the car's own frame (x = left, y = up, z = forward) into a world offset, using the same
     * order as the renderer: roll, then pitch (positive = nose down), then yaw.
     */
    public static net.minecraft.util.math.Vec3d toWorldOffset(net.minecraft.util.math.Vec3d local, float yawDeg, float pitchDeg, float rollDeg) {
        double r = Math.toRadians(rollDeg), p = Math.toRadians(pitchDeg), yaw = Math.toRadians(-yawDeg);
        double x1 = local.x * Math.cos(r) - local.y * Math.sin(r), y1 = local.x * Math.sin(r) + local.y * Math.cos(r), z1 = local.z;
        double y2 = y1 * Math.cos(p) - z1 * Math.sin(p), z2 = y1 * Math.sin(p) + z1 * Math.cos(p);
        double x3 = x1 * Math.cos(yaw) + z2 * Math.sin(yaw), z3 = -x1 * Math.sin(yaw) + z2 * Math.cos(yaw);
        return new net.minecraft.util.math.Vec3d(x3, y2, z3);
    }

    public double getMeasuredSpeed() {
        return measuredSpeed;
    }

    public double getCruiseSpeed() {
        return cruiseSpeed;
    }

    public boolean isCruising() {
        return cruiseSpeed > 0.0;
    }

    /** Current gear: -1 reverse, 0 neutral, 1..n forward. */
    public int getGear() {
        return gear;
    }

    /** Engine speed, 0 = idle .. 1 = red line. */
    public float getRpm() {
        return rpm;
    }

    public int gearCount() {
        if (carType.electric) {
            return 1;                                       // electric: single-speed
        }
        return carType.maxSpeed > 1.3 ? 6 : carType.maxSpeed < 1.0 ? 4 : 5;   // by model, not upgrades
    }

    /**
     * Driver pressed the cruise key: switches cruise off, or holds the current speed. Returns false if it could not
     * engage (too slow, reversing or in the air). Call on the driver's client only.
     */
    public boolean toggleCruise() {
        if (cruiseSpeed > 0.0) {
            cruiseSpeed = 0.0;
            return true;
        }
        if (measuredSpeed < 0.15 || !isOnGround()) {
            return false;
        }
        cruiseSpeed = Math.min(maxSpeed(), measuredSpeed);
        return true;
    }

    public double getMeasuredAcceleration() {
        return measuredSpeed - prevMeasuredSpeed;
    }

    public float getYawVelocity() {
        return yawVelocity;
    }

    public ItemStack toStack() {
        ItemStack stack = new ItemStack(carType.item);
        Data.putInt(stack, "Color", getColor());
        Data.putInt(stack, "Spec", getSpec());
        Data.putDouble(stack, "Fuel", getFuel());
        if (getCondition() < 100f) {
            Data.putFloat(stack, "Condition", getCondition());
        }
        if (!this.dataTracker.get(PLATE).isEmpty()) {
            Data.putString(stack, "Plate", this.dataTracker.get(PLATE));
        }
        if (getPlateStyle() != 0) {
            Data.putInt(stack, "PlateStyle", getPlateStyle());
        }
        if (hasCustomName()) {
            Data.name(stack, getCustomName());
        }
        return stack;
    }

    @Override
    public ItemStack getPickBlockStack() {
        return toStack();
    }

    // ------------------------------------------------------------ properties

    @Override
    public boolean canHit() {
        return !isRemoved();
    }

    @Override
    public boolean isCollidable(Entity other) {
        return WalkIn.roomOf(this) == null;          // walk-in vehicles collide through their room boxes instead
    }

    /** Height of the body's model origin above the entity's feet. */
    public double bodyBase() {
        return stepOffset + rideOffset() + carType.bodyLift();
    }

    @Override
    protected MoveEffect getMoveEffect() {
        return MoveEffect.NONE;
    }

    // ----------------------------------------------------------- interaction

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        ItemStack held = player.getStackInHand(hand);

        // Owner: sneak + right-click with an empty hand locks or unlocks the car.
        if (player.isSneaking() && held.isEmpty() && hand == Hand.MAIN_HAND) {
            if (!getEntityWorld().isClient()) {
                toggleLock(player);
            }
            return ActionResult.SUCCESS;
        }
        if (held.getItem() instanceof ToolItem tool) {
            ActionResult used = tool.useOnCar(this, player, hand, held);
            if (used != null) {
                return used;
            }
        }
        if (!allows(player)) {
            if (!getEntityWorld().isClient()) {
                player.sendMessage(net.minecraft.text.Text.literal("This car is locked"), true);
                getEntityWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.NEUTRAL, 0.4f, 1.6f);
            }
            return ActionResult.SUCCESS;
        }

        if (held.isOf(com.motorworks.block.ModBlocks.REPAIR_KIT)) {
            if (!getEntityWorld().isClient()) {
                if (getCondition() >= 100f) {
                    player.sendMessage(net.minecraft.text.Text.literal("There's nothing wrong with it"), true);
                } else {
                    setCondition(getCondition() + 50f);
                    if (!player.getAbilities().creativeMode) {
                        held.decrement(1);
                    }
                    getEntityWorld().playSound(null, getX(), getY(), getZ(), ModSounds.RATCHET, SoundCategory.NEUTRAL, 0.9f, 1f);
                    player.sendMessage(net.minecraft.text.Text.literal("Repaired: " + Math.round(getCondition()) + "%"), true);
                }
            }
            return ActionResult.SUCCESS;
        }
        // up on a lift: right-clicking the car with an empty hand brings it down again
        if (held.isEmpty() && hand == Hand.MAIN_HAND && !player.isSneaking() && com.motorworks.block.CarLiftBlock.toggleUnder(this, player)) {
            return ActionResult.SUCCESS;
        }

        // A License Plate item: swap it onto the car, and get the old plates back.
        if (held.getItem() instanceof LicensePlateItem) {
            if (!getEntityWorld().isClient()) {
                if (!allows(player)) {
                    player.sendMessage(net.minecraft.text.Text.literal("This car is locked: only its owner can change the plates"), true);
                } else {
                    String text = LicensePlateItem.text(held);
                    int style = LicensePlateItem.style(held);
                    ItemStack old = LicensePlateItem.create(getPlate(), getPlateStyle());
                    if (!text.isEmpty()) {
                        setPlate(text);
                    }
                    setPlateStyle(style);
                    if (!player.getAbilities().creativeMode) {
                        held.decrement(1);
                        player.getInventory().offerOrDrop(old);
                    }
                    getEntityWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.NEUTRAL, 0.8f, 1.3f);
                    player.sendMessage(net.minecraft.text.Text.literal("New plates fitted: " + getPlate()), true);
                }
            }
            return ActionResult.SUCCESS;
        }

        // The fuel filler on the right-hand rear quarter: open its door with your other hand, then put the nozzle in.
        boolean nozzle = held.getItem() instanceof com.motorworks.fuel.FuelNozzleItem;
        boolean atCap = lookingAtFuelCap(player);
        if (atCap && (nozzle || held.isEmpty() || held.getItem() instanceof com.motorworks.fuel.GasCanItem) && !carType.sail) {
            boolean open = isFuelDoorOpen();
            int anim = -1;
            if (!open) {
                anim = 0;
                if (!getEntityWorld().isClient()) {
                    setFuelDoorOpen(true);
                }
            } else if (nozzle) {
                anim = 1;
                if (!getEntityWorld().isClient()) {
                    com.motorworks.fuel.GasPumpBlockEntity pump = com.motorworks.fuel.FuelNozzleItem.pumpFor(getEntityWorld(), held, player);
                    if (pump == null) {
                        held.setCount(0);
                    } else {
                        player.sendMessage(net.minecraft.text.Text.literal(pump.insert(player, this)), true);
                    }
                }
            } else if (held.isEmpty() && isNozzleIn()) {
                anim = 1;                                            // take the nozzle back out into your hand
                if (!getEntityWorld().isClient()) {
                    com.motorworks.fuel.GasPumpBlockEntity pump = com.motorworks.fuel.GasPumpBlockEntity.dockedIn(this);
                    if (pump != null) {
                        player.sendMessage(net.minecraft.text.Text.literal(pump.takeFromCar(player, hand)), true);
                    } else {
                        setNozzleIn(false);
                    }
                }
            } else if (held.isEmpty()) {
                anim = 2;
                if (!getEntityWorld().isClient()) {
                    setFuelDoorOpen(false);
                }
            }
            if (anim >= 0) {
                if (getEntityWorld().isClient() && localFuelAnim != null) {
                    localFuelAnim.accept(this, anim);
                }
                return ActionResult.SUCCESS;
            }
        }
        if (nozzle) {
            if (!getEntityWorld().isClient()) {
                player.sendMessage(net.minecraft.text.Text.literal(isFuelDoorOpen() ? "Stand by the open filler and aim the nozzle at it"
                        : "The filler's on the right-hand side, just ahead of the back wheel: walk up to it and right-click to open it"), true);
            }
            return ActionResult.SUCCESS;
        }

        // A gas can pours into the tank.
        if (held.getItem() instanceof com.motorworks.fuel.GasCanItem && com.motorworks.fuel.GasCanItem.fuel(held) > 0.0 && isFuelDoorOpen()) {
            if (!getEntityWorld().isClient()) {
                double space = fuelCapacity() - getFuel();
                double poured = Math.min(space, com.motorworks.fuel.GasCanItem.fuel(held));
                if (poured < 0.05) {
                    player.sendMessage(net.minecraft.text.Text.literal("The tank is already full"), true);
                } else {
                    setFuel(getFuel() + poured);
                    com.motorworks.fuel.GasCanItem.setFuel(held, com.motorworks.fuel.GasCanItem.fuel(held) - poured);
                    player.sendMessage(net.minecraft.text.Text.literal("Poured in " + com.motorworks.fuel.Fuel.format(poured) + " L  ("
                            + com.motorworks.fuel.Fuel.format(getFuel()) + " / " + (int) fuelCapacity() + " L)"), true);
                    getEntityWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.NEUTRAL, 0.8f, 0.9f);
                }
            }
            return ActionResult.SUCCESS;
        }

        // Buckets of fuel, and other mods' canisters and buckets of it, pour in too.
        if (atCap && isFuelDoorOpen() && !isElectric() && !carType.sail && !held.isEmpty() && !held.isOf(net.minecraft.item.Items.BUCKET)
                && !(held.getItem() instanceof com.motorworks.fuel.GasCanItem)) {
            boolean fuel = held.isOf(Motorworks.GASOLINE_BUCKET);
            net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> in = fuel ? null
                    : net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.ITEM.find(held, net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.withConstant(held));
            if (in != null) {
                for (net.fabricmc.fabric.api.transfer.v1.storage.StorageView<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> v : in.nonEmptyViews()) {
                    fuel |= com.motorworks.fuel.Fuel.quality(v.getResource().getFluid()) > 0;
                }
            }
            if (fuel) {
                if (!getEntityWorld().isClient()) {
                    String said = com.motorworks.fuel.FuelUse.hand(getEntityWorld(), getBlockPos(), player, hand, tank);
                    player.sendMessage(net.minecraft.text.Text.literal(said != null && !said.isEmpty() ? said : said == null ? "There isn't room for all of that" : "Fuel: "
                            + com.motorworks.fuel.Fuel.format(getFuel()) + " / " + (int) fuelCapacity() + " L"), true);
                }
                return ActionResult.SUCCESS;
            }
        }

        if (held.getItem() instanceof com.motorworks.fuel.GasCanItem && !isFuelDoorOpen()) {
            if (!getEntityWorld().isClient()) {
                player.sendMessage(net.minecraft.text.Text.literal("Open the filler first: it's on the right-hand rear side"), true);
            }
            return ActionResult.SUCCESS;
        }

        // Police cars: a Police Laptop goes on the stand over the centre console.
        if (carType == CarType.POLICE && held.isOf(Motorworks.POLICE_LAPTOP) && getLaptop().isEmpty()) {
            if (!getEntityWorld().isClient()) {
                setLaptop(held.copyWithCount(1));
                if (!player.getAbilities().creativeMode) {
                    held.decrement(1);
                }
                player.sendMessage(net.minecraft.text.Text.literal("Laptop mounted - open it with the police radio key or the touchscreen"), true);
                getEntityWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_METAL_PLACE, SoundCategory.NEUTRAL, 0.8f, 1.2f);
            }
            return ActionResult.SUCCESS;
        }

        // Upgrade kits.
        if (held.getItem() instanceof UpgradeKitItem kit && carType.isPaintable()) {
            boolean olderKit = kit.kind == UpgradeKitItem.Kind.SEVENTIES || kit.kind == UpgradeKitItem.Kind.CLASSIC || kit.kind == UpgradeKitItem.Kind.MID;
            boolean body = olderKit || kit.kind == UpgradeKitItem.Kind.MODERN;
            if (body && carType.onlyEra >= 0) {
                if (!getEntityWorld().isClient()) {
                    player.sendMessage(net.minecraft.text.Text.literal("There's no body kit for this one: it only ever came as the "
                            + carType.year(0) + " model"), true);
                }
                return ActionResult.SUCCESS;
            }
            UpgradeKitItem.Result result = olderKit && carType.modernOnly ? null : kit.apply(getSpec());
            if (!getEntityWorld().isClient()) {
                if (result == null) {
                    player.sendMessage(net.minecraft.text.Text.literal("This car already has that"), true);
                } else {
                    setSpec(result.spec());
                    player.sendMessage(net.minecraft.text.Text.literal(result.message()), true);
                    if (!player.getAbilities().creativeMode) {
                        held.decrement(1);
                    }
                    getEntityWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_SMITHING_TABLE_USE, SoundCategory.NEUTRAL, 1.0f, 1.0f);
                }
            }
            return ActionResult.SUCCESS;
        }

        // Sneak + dye recolours the neon (if fitted).
        if (player.isSneaking() && held.getItem() instanceof DyeItem neonDye && CarSpec.neon(getSpec()) >= 0) {
            if (!getEntityWorld().isClient()) {
                setSpec(CarSpec.withNeon(getSpec(), neonDye.getColor().getIndex()));
                if (!player.getAbilities().creativeMode) {
                    held.decrement(1);
                }
                player.sendMessage(net.minecraft.text.Text.literal("Neon: " + Palette.NAMES[neonDye.getColor().getIndex()]), true);
                getEntityWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_DYE_USE, SoundCategory.NEUTRAL, 1.0f, 1.4f);
            }
            return ActionResult.SUCCESS;
        }

        // CDs and music discs go in the car's CD slot.
        String slot = CdItem.toSlot(held);
        if (slot != null && !player.isSneaking()) {
            if (!getEntityWorld().isClient()) {
                if (!getCd().isEmpty()) {
                    player.sendMessage(net.minecraft.text.Text.literal("There's already a CD in - eject it from the touchscreen (N)"), true);
                } else {
                    setCd(slot);
                    setRadio(RADIO_CD);
                    if (!player.getAbilities().creativeMode) {
                        held.decrement(1);
                    }
                    player.sendMessage(net.minecraft.text.Text.literal("CD in: " + CdItem.slotTitle(slot)), true);
                }
            }
            return ActionResult.SUCCESS;
        }

        // Dye repaints the car.
        if (carType.isPaintable() && held.getItem() instanceof DyeItem dye) {
            int newColor = dye.getColor().getIndex();
            if (newColor == getColor()) {
                return ActionResult.PASS;
            }
            if (!getEntityWorld().isClient()) {
                setColor(newColor);
                if (!player.getAbilities().creativeMode) {
                    held.decrement(1);
                }
                getEntityWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_DYE_USE, SoundCategory.NEUTRAL, 1.0f, 1.0f);
            }
            return ActionResult.SUCCESS;
        }

        WalkIn.Room room = WalkIn.roomOf(this);
        if (room != null && WalkIn.inside(this, player)) {
            return interactInside(player, room);
        }
        if (carType.cargoSlots() > 0 && room == null && !player.shouldCancelInteraction() && lookingAtRear(player)) {
            if (!getEntityWorld().isClient()) {
                if (!allows(player)) {
                    player.sendMessage(net.minecraft.text.Text.literal("This car is locked"), true);
                } else {
                    openCargo(player);
                }
            }
            return ActionResult.SUCCESS;
        }
        int door = lookedAtDoor(player);
        if (player.shouldCancelInteraction()) {
            if (door >= 0 && isDoorOpen(door)) {                 // sneak-click an open door to shut it
                if (!getEntityWorld().isClient()) {
                    setDoorOpen(door, false);
                }
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        }
        if (carType.doors().length == 0) {                      // bikes and imported models: hop straight on
            if (!getEntityWorld().isClient()) {
                return player.startRiding(this) ? ActionResult.CONSUME : ActionResult.PASS;
            }
            return ActionResult.SUCCESS;
        }
        if (door < 0) {
            if (!getEntityWorld().isClient()) {
                player.sendMessage(net.minecraft.text.Text.literal(tooFar ? "Get closer to the door"
                        : "Open a door to get in: look at one and right-click"), true);
            }
            return ActionResult.SUCCESS;
        }
        if (!isDoorOpen(door)) {
            if (getEntityWorld().isClient()) {
                if (localDoorAnim != null) {
                    CarType.Door d = carType.doors()[door / 2];
                    double sx = door % 2 == 0 ? 1 : -1;
                    localDoorAnim.accept(this, new double[]{sx * (d.xo + 0.03), d.belt - 0.08, d.handleZ()});
                }
            } else {
                setDoorOpen(door, true);
            }
            return ActionResult.SUCCESS;
        }
        if (room != null && door == 3) {                        // the RV's own door: walk in, or click it shut
            if (!getEntityWorld().isClient()) {
                setDoorOpen(door, false);
            }
            return ActionResult.SUCCESS;
        }
        int seat = seatForDoor(door);
        if (seat < 0) {
            if (!getEntityWorld().isClient()) {
                player.sendMessage(net.minecraft.text.Text.literal("No free seat by this door"), true);
            }
            return ActionResult.SUCCESS;
        }
        if (!getEntityWorld().isClient()) {
            pendingSeat = seat;
            boolean ok = player.startRiding(this);
            pendingSeat = -1;
            if (ok) {
                doorTimer[door] = 10;                            // and pull it shut behind you
            }
            return ok ? ActionResult.CONSUME : ActionResult.PASS;
        }
        return ActionResult.SUCCESS;
    }

    /** Clicking things from inside the RV: the door, a seat, the kitchen cupboards. */
    private ActionResult interactInside(PlayerEntity player, WalkIn.Room room) {
        double[] hit = WalkIn.lookInside(this, player.getCameraPosVec(1f), player.getRotationVec(1f));
        boolean client = getEntityWorld().isClient();
        if (hit == null || hit[3] > 4.5) {
            return ActionResult.PASS;
        }
        int what = (int) hit[4];
        if (what == 1 || what == 3) {
            if (!client) {
                setDoorOpen(room.doorBit, what == 1);
            }
            return ActionResult.SUCCESS;
        }
        int seat = WalkIn.seatNear(room, carType.seats, hit, i -> !seatTaken(i));
        if (seat >= 0) {
            if (!client) {
                pendingSeat = seat;
                player.startRiding(this);
                pendingSeat = -1;
            }
            return ActionResult.SUCCESS;
        }
        if (what == 2) {
            if (!client) {
                openCargo(player);
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    private void spill(ItemStack stack, float up) {
        if (getEntityWorld() instanceof net.minecraft.server.world.ServerWorld sw) {
            dropStack(sw, stack, up);
        }
    }

    private void spill(ItemStack stack) {
        spill(stack, 0f);
    }

    /** Punching an empty car picks it back up as an item. */
    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, DamageSource source, float amount) {
        if (isAlwaysInvulnerableTo(source)) {
            return false;
        }
        if (getEntityWorld().isClient() || isRemoved()) {
            return true;
        }
        if (source.getAttacker() instanceof PlayerEntity inside && WalkIn.inside(this, inside)) {
            return false;                                        // punching the walls from inside does nothing
        }
        if (source.getAttacker() instanceof PlayerEntity player) {
            if (!allows(player)) {
                player.sendMessage(net.minecraft.text.Text.literal("This car is locked"), true);
                return false;
            }
            if (!hasPassengers()) {
                ejectLaptop();
                if (cargo != null) {
                    net.minecraft.util.ItemScatterer.spawn(getEntityWorld(), this, cargo);   // the load tips out
                }
                if (!player.getAbilities().creativeMode) {
                    spill(toStack());
                }
                ejectCd();
                discard();
            }
            return true;
        }
        return false;
    }

    /** Takes the laptop off the mount and drops it (picking the car up, or "Take laptop"). */
    public void ejectLaptop() {
        if (!getLaptop().isEmpty() && !getEntityWorld().isClient()) {
            spill(getLaptop());
            setLaptop(ItemStack.EMPTY);
        }
    }

    public void honk() {
        if (hornCooldown > 0) {
            return;
        }
        hornCooldown = 8;
        com.motorworks.block.BoomGateBlock.honked(getEntityWorld(), getBlockPos());
        getEntityWorld().playSound(null, getX(), getY(), getZ(), ModSounds.HORN, SoundCategory.NEUTRAL, 2.5f, carType.hornPitch);
    }

    // ------------------------------------------------------------ passengers

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengerList().size() < carType.seats.length;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        for (Entity p : getPassengerList()) {
            if (seatOf(p) == 0) {
                return p instanceof LivingEntity living ? living : null;
            }
        }
        return null;
    }

    @Override
    protected void updatePassengerPosition(Entity passenger, PositionUpdater positionUpdater) {
        if (!hasPassenger(passenger)) {
            return;
        }
        int index = seatOf(passenger);
        double[] seat = carType.seats[index];
        // The seat rides on the car body, which tilts to follow the ground (and eases up ledges): turn the seat offset
        // the same way the renderer turns the body (roll, then pitch, then yaw) so riders move with their seats.
        net.minecraft.util.math.Vec3d off = toWorldOffset(new net.minecraft.util.math.Vec3d(-seat[0], seat[2] + rideOffset(), seat[1]),
                getYaw(), groundPitch, groundRoll);
        positionUpdater.accept(passenger, getX() + off.x, getY() + stepOffset + off.y, getZ() + off.z);

        // Turn the rider's view with the car, like a boat does.
        passenger.setYaw(passenger.getYaw() + yawVelocity);
        passenger.setHeadYaw(passenger.getHeadYaw() + yawVelocity);
        clampPassengerYaw(passenger);
    }

    @Override
    public void onPassengerLookAround(Entity passenger) {
        clampPassengerYaw(passenger);
    }

    private void clampPassengerYaw(Entity passenger) {
        if (passenger instanceof LivingEntity living) {
            living.lastBodyYaw = lastYaw;
            living.bodyYaw = getYaw();
        }
        float relative = MathHelper.wrapDegrees(passenger.getYaw() - getYaw());
        float clamped = MathHelper.clamp(relative, -120.0f, 120.0f);
        passenger.lastYaw += clamped - relative;
        passenger.setYaw(passenger.getYaw() + clamped - relative);
        passenger.setHeadYaw(passenger.getYaw());
    }

    /** Getting out of the driver's seat parks the car right there: no rolling on, no drifting off. */
    @Override
    protected void removePassenger(Entity passenger) {
        boolean wasDriver = passenger == getControllingPassenger();
        if (!getEntityWorld().isClient()) {
            Integer seat = seatMap.remove(passenger.getId());
            if (seat != null) {
                leftSeat.put(passenger.getId(), seat);           // dismounting asks where they sat after this
            }
            syncSeats();
            WalkIn.Room room = WalkIn.roomOf(this);
            int door = room != null && seat != null && seat >= room.firstSeat ? -1 : doorForSeat(seat == null ? 0 : seat);
            if (door >= 0 && !isDoorOpen(door)) {
                setDoorOpen(door, true);
                doorTimer[door] = 16;                            // it swings shut behind them
            }
        }
        super.removePassenger(passenger);
        if (wasDriver) {
            driving = false;
            physics.rest();
            Vec3d v = getVelocity();
            setVelocity(0.0, Math.min(0.0, v.y), 0.0);
            cruiseSpeed = 0.0;
            velocityDirty = true;
            if (getEntityWorld().isClient()) {
                lerpSteps = 0;                                   // stay exactly where we were driving it
                if (localDriverExit != null) {
                    localDriverExit.accept(this, passenger);     // tell the server where that was
                }
            } else {
                if (passenger instanceof PlayerEntity p) {
                    parkDriver = p.getUuid();
                    parkTime = getEntityWorld().getTime();
                }
                syncPositionExactly();
            }
        }
    }

    // The driver's game runs the car, so the server is always a moment behind it. When they get out, their game sends
    // the car's final spot and the server parks it there, instead of the car (and driver) snapping back.
    public static java.util.function.BiConsumer<CarEntity, Entity> localDriverExit;

    /** Server: send everyone the car's exact position (not a relative nudge), so every client's base is right again. */
    private void syncPositionExactly() {
        if (getEntityWorld() instanceof net.minecraft.server.world.ServerWorld sw) {
            sw.getChunkManager().sendToNearbyPlayers(this, net.minecraft.network.packet.s2c.play.EntityPositionSyncS2CPacket.create(this));
        }
    }
    private java.util.UUID parkDriver;
    private long parkTime;

    /** Server: park the car where its last driver's game had it. */
    public void parkAt(net.minecraft.server.network.ServerPlayerEntity player, double x, double y, double z, float yaw) {
        if (parkDriver == null || !parkDriver.equals(player.getUuid()) || getEntityWorld().getTime() - parkTime > 60
                || getControllingPassenger() != null || squaredDistanceTo(x, y, z) > 12 * 12) {
            return;
        }
        parkDriver = null;
        double dx = x - getX(), dy = y - getY(), dz = z - getZ();
        refreshPositionAndAngles(x, y, z, yaw, getPitch());
        setVelocity(0.0, 0.0, 0.0);
        velocityDirty = true;
        syncPositionExactly();
        if (dx * dx + dy * dy + dz * dz > 0.01 && player.getVehicle() == null && player.squaredDistanceTo(this) < 16 * 16) {
            player.networkHandler.requestTeleport(player.getX() + dx, player.getY() + dy, player.getZ() + dz, player.getYaw(), player.getPitch());
        }
    }

    /** Let people step out beside the car instead of on the roof. */
    @Override
    public Vec3d updatePassengerForDismount(LivingEntity passenger) {
        Integer left = leftSeat.remove(passenger.getId());
        int index = left != null ? left : seatOf(passenger);
        WalkIn.Room room = WalkIn.roomOf(this);
        if (room != null && index >= room.firstSeat && index < carType.seats.length) {
            return WalkIn.standUpSpot(this, room, carType.seats[index][0], carType.seats[index][1]);   // stand up inside
        }
        double side = (index >= 0 && index < carType.seats.length && carType.seats[index][0] > 0) ? 1.0 : -1.0;
        double yawRad = Math.toRadians(getYaw());
        double rx = -Math.cos(yawRad), rz = -Math.sin(yawRad);
        double dist = carType.width / 2.0 + 0.9;
        for (double s : new double[]{side, -side}) {
            Vec3d spot = new Vec3d(getX() + rx * s * dist, getY() + 0.05, getZ() + rz * s * dist);
            Box box = passenger.getBoundingBox().offset(spot.x - passenger.getX(), spot.y - passenger.getY(), spot.z - passenger.getZ());
            if (!blocked(box)) {
                return spot;
            }
        }
        return super.updatePassengerForDismount(passenger);
    }

    // ------------------------------------------------------------------ tick

    private final net.minecraft.entity.PositionInterpolator follow = new net.minecraft.entity.PositionInterpolator(this) {
        @Override
        public void refreshPositionAndAngles(Vec3d to, float yaw, float pitch) {
            lerpX = to.x;
            lerpY = to.y;
            lerpZ = to.z;
            lerpYaw = yaw;
            lerpSteps = 2;
        }

        @Override
        public Vec3d getLerpedPos() {
            return lerpSteps > 0 ? new Vec3d(lerpX, lerpY, lerpZ) : getEntityPos();
        }
    };

    /** Where the server says the car is: eased towards over a couple of ticks (see tick). */
    @Override
    public net.minecraft.entity.PositionInterpolator getInterpolator() {
        return follow;
    }

    @Override
    public void tick() {
        final double ox = getX(), oy = getY(), oz = getZ();
        final float oyaw = getYaw();
        super.tick();
        final World world = getEntityWorld();

        if (hornCooldown > 0) {
            hornCooldown--;
        }

        // strapped down on a car hauler: the trailer carries it, nothing to drive
        final boolean simulatedHere = isLogicalSideForUpdatingMovement() && !(getVehicle() instanceof TrailerEntity);
        if (simulatedHere) {
            lerpSteps = 0;
            drive();
            if (world.isClient()) {
                // The server's small position updates are relative to this tracked base. The game ignores them while
                // we drive, so keep the base where the car really is: otherwise, the moment we get out, the next
                // update lands on an old base and the car jumps back to where the drive started.
                updateTrackedPosition(getX(), getY(), getZ());
            }
        } else if (world.isClient() && lerpSteps > 0) {
            double k = 1.0 / lerpSteps;
            double nx = getX() + (lerpX - getX()) * k;
            double ny = getY() + (lerpY - getY()) * k;
            double nz = getZ() + (lerpZ - getZ()) * k;
            float dyaw = MathHelper.wrapDegrees(lerpYaw - getYaw());
            setYaw(getYaw() + dyaw * (float) k);
            lerpSteps--;
            setPosition(nx, ny, nz);
            setRotation(getYaw(), getPitch());
        }

        updateVisualState();
        if (world.isClient() && WalkIn.roomOf(this) != null) {
            WalkIn.carry(this, ox, oy, oz, oyaw);                  // whoever's standing inside rides along
        }
        if (WalkIn.roomOf(this) != null) {
            WalkIn.register(this);
        }
        if (!world.isClient()) {
            tickSignals();
            boolean moving = Math.abs(measuredSpeed) > 0.12;
            for (int i = 0; i < 8; i++) {
                if (isDoorOpen(i) && (moving || doorTimer[i] > 0 && --doorTimer[i] == 0)) {
                    setDoorOpen(i, false);
                }
            }
            tickFuel();
        }

        if (world.isClient()) {
            if (hasPassengers()) {
                if (!engineStarted && !carType.sail) {
                    engineStarted = true;
                    engineSoundHook.accept(this);
                }
            } else {
                engineStarted = false;
            }
        } else {
            serverCollisionEffects(simulatedHere);
        }
    }

    /** Derives wheel spin, steering, gear/RPM, suspension and terrain tilt from how the car actually moved this tick. */
    private void updateVisualState() {
        for (int i = 0; i < 8; i++) {
            prevDoorAnim[i] = doorAnim[i];
            float target = isDoorOpen(i) ? 1f : 0f;
            doorAnim[i] += MathHelper.clamp(target - doorAnim[i], -0.16f, 0.16f);
        }
        prevFuelDoorAnim = fuelDoorAnim;
        float doorTarget = isFuelDoorOpen() ? 1f : 0f;
        fuelDoorAnim += MathHelper.clamp(doorTarget - fuelDoorAnim, -0.2f, 0.2f);
        double dx = getX() - lastX;
        double dz = getZ() - lastZ;
        if (!getEntityWorld().isClient()) {
            // the driver's position reports land between ticks (sometimes none, sometimes two), and reset lastX as they
            // do: so the server keeps its own trail, evened out over a few ticks
            double rx = getX() - trailX, rz = getZ() - trailZ;
            float ry = MathHelper.wrapDegrees(getYaw() - trailYaw);
            if (age < 2 || rx * rx + rz * rz > 36) {
                rx = rz = ry = 0;                                        // just placed, or teleported
            }
            trailX = getX();
            trailZ = getZ();
            trailYaw = getYaw();
            paceX += (rx - paceX) * 0.4;
            paceZ += (rz - paceZ) * 0.4;
            paceYaw += (ry - paceYaw) * 0.4f;
            dx = paceX;
            dz = paceZ;
            yawVelocity = paceYaw;
        } else {
            yawVelocity = MathHelper.wrapDegrees(getYaw() - lastYaw);
        }
        double yawRad = Math.toRadians(getYaw());
        double forward = dx * -Math.sin(yawRad) + dz * Math.cos(yawRad);

        prevMeasuredSpeed = measuredSpeed;
        measuredSpeed = forward;

        prevWheelSpin = wheelSpin;
        wheelSpin += (float) Math.toDegrees(forward / carType.wheelRadius);
        if (wheelSpin > 3600f || wheelSpin < -3600f) {
            wheelSpin %= 360f;
            prevWheelSpin = wheelSpin;
        }

        // Front wheel angle that would produce the observed turn rate (bicycle model, inverted).
        prevVisualSteer = visualSteer;
        float targetSteer = 0f;
        if (Math.abs(forward) > 0.03) {
            double turnLeftRad = Math.toRadians(-yawVelocity);
            targetSteer = (float) MathHelper.clamp(Math.toDegrees(Math.atan(turnLeftRad * carType.wheelbase / forward)), -40.0, 40.0);
        }
        updateTyres(dx, dz, yawRad, forward);
        if (driving && !carType.isBoat()) {
            targetSteer = (float) physics.steer;                  // the driver sees the real thing
        } else if (!carType.isBoat() && !carType.isBike() && rearSkid > 0.05f && forward > 0.1) {
            // sliding: the front wheels point where the nose is actually going (opposite lock)
            double lat = dx * Math.cos(yawRad) + dz * Math.sin(yawRad);
            targetSteer = (float) MathHelper.clamp(Math.toDegrees(Math.atan2(lat + Math.toRadians(-yawVelocity) * carType.wheelbase / 2, forward)), -40, 40);
        }
        visualSteer += (targetSteer - visualSteer) * 0.45f;

        updateGearbox(forward);

        // Ledge climbs are instant in the simulation; the picture eases up instead of popping.
        prevStepOffset = stepOffset;
        stepOffset *= 0.72f;
        if (Math.abs(stepOffset) < 0.004f) {
            stepOffset = 0f;
        }

        // Suspension: the body is a sprung mass. Corners roll it outwards, throttle/brake pitch it, landings thump it.
        prevBodyRoll = bodyRoll;
        prevBodyPitch = bodyPitch;
        boolean grounded = grounded();
        if (grounded && !wasGrounded && lastVy < -0.85 && driving && getEntityWorld().isClient()) {
            impactHook.accept(this, 0, 0, -lastVy, true);              // a big drop lands hard
        }
        if (grounded && !wasGrounded && lastVy < -0.2) {
            pitchVel += (float) MathHelper.clamp(-lastVy * 3.0, 0.0, 2.5);
            heaveVel -= (float) MathHelper.clamp(-lastVy * 0.10, 0.0, 0.10);
        }
        wasGrounded = grounded;
        lastVy = getVelocity().y;
        // 70s cars ride soft: they lean further in corners, squat and dive more, and bounce a little longer
        boolean soft = CarSpec.family(CarSpec.era(getSpec())) == CarSpec.SEVENTIES;
        float lean = soft ? 1.7f : 1.0f, damp = soft ? 0.70f : 0.62f;
        float targetRoll = MathHelper.clamp((float) (forward * -yawVelocity * 0.9 * lean), -4.0f * lean, 4.0f * lean);
        float targetPitch = MathHelper.clamp((float) (-(measuredSpeed - prevMeasuredSpeed) * 55.0 * lean), -3.0f * lean, 3.0f * lean);
        rollVel = rollVel * damp + (targetRoll - bodyRoll) * 0.16f;
        pitchVel = pitchVel * damp + (targetPitch - bodyPitch) * 0.16f;
        bodyRoll = MathHelper.clamp(bodyRoll + rollVel, -5.0f * lean, 5.0f * lean);
        bodyPitch = MathHelper.clamp(bodyPitch + pitchVel, -4.0f * lean, 4.0f * lean);

        // the springs up and down: landings and ledges squash them, rough ground keeps them busy
        prevBodyHeave = bodyHeave;
        if (!carType.isBoat()) {
            if (grounded && surface.rough > 0 && Math.abs(forward) > 0.12 && shakeHook.getAsBoolean()) {
                heaveVel += (float) ((random.nextFloat() - 0.5) * 0.022 * surface.rough * Math.min(1.0, Math.abs(forward)) * (1.0 - 0.4 * offroad()));
            }
            heaveVel = heaveVel * (soft ? 0.74f : 0.62f) - bodyHeave * 0.22f;
            bodyHeave = MathHelper.clamp(bodyHeave + heaveVel, -0.09f, 0.07f);
        }

        if (carType.isBoat()) {
            double surface = waterSurface();
            afloat = !Double.isNaN(surface) && surface > getY() + 0.05;
            // bob on the water: a slow roll and pitch, the bow lifting as the hull gets up on the plane
            prevGroundPitch = groundPitch;
            prevGroundRoll = groundRoll;
            float tt = age + getId() * 7;
            float swell = afloat ? 1f : 0f;
            float plane = carType == CarType.SPEEDBOAT ? 5f : carType == CarType.YACHT ? 2f : carType == CarType.SAILBOAT ? 1f : 0f;
            float bow = (float) MathHelper.clamp(measuredSpeed / maxSpeed(), 0.0, 1.0);
            groundPitch = swell * (MathHelper.sin(tt * 0.07f) * 0.9f - plane * bow * (1.4f - bow));
            groundRoll = swell * MathHelper.sin(tt * 0.05f + 1.3f) * (carType == CarType.JET_SKI ? 0.6f : 1.4f);
            if (carType.sail && afloat) {
                groundRoll += (windFromLeft() ? -1f : 1f) * sailDraw * 9f;   // heeling over under sail
            }
            boatWake();
        } else {
            updateGroundTilt(grounded, forward);
        }
        if (carType.straddle()) {
            updateBikeVisuals(forward);
        }
    }

    /** Client and server: reads the ground under the car and works out, from how it's really moving, what the tyres are up to. */
    private void updateTyres(double dx, double dz, double yawRad, double forward) {
        if (carType.isBoat() || !getEntityWorld().isClient()) {
            return;
        }
        groundState = grounded() || airTicks < 3 ? Surface.under(getEntityWorld(), getX(), getY(), getZ()) : null;
        if (groundState != null) {
            surface = Surface.of(groundState);
        }
        float rear = 0, front = 0, spin = 0;
        double v = Math.hypot(dx, dz);
        if (driving) {
            rear = (float) physics.rearSlip;
            front = (float) physics.frontSlip;
            spin = (float) physics.wheelspin;
        } else if (v > 0.15 && !carType.isBike()) {
            double lat = dx * Math.cos(yawRad) + dz * Math.sin(yawRad), turn = Math.toRadians(-yawVelocity) * carType.wheelbase / 2;
            rear = (float) MathHelper.clamp((Math.abs(Math.atan2(lat - turn, Math.abs(forward))) - 0.14) / 0.24, 0, 1);
            double slowing = Math.abs(prevMeasuredSpeed) - Math.abs(measuredSpeed);
            if (slowing > brake() * 0.75) {
                front = 0.6f;
            }
            if (forward > 0 && forward < 0.35 && forward - prevMeasuredSpeed > 0.045) {
                spin = 0.6f;
            }
        }
        if (groundState == null) {
            rear = front = spin = 0;
        }
        rearSkid += (rear - rearSkid) * 0.5f;
        frontSkid += (front - frontSkid) * 0.5f;
        wheelspin += (spin - wheelspin) * 0.5f;
    }

    /** Which end the engine drives (for smoke and marks). */
    public double driveFront() {
        return carType.driveFront(getEra());
    }

    /** Automatic gearbox: picks the gear for the road speed, works out engine RPM, and cuts torque briefly on upshifts. */
    private void updateGearbox(double forward) {
        int before = gear;
        updateGearboxInner(forward);
        if (shiftAnim > 0) {
            shiftAnim--;
        }
        if (gear != before && getControllingPassenger() != null) {
            shiftAnim = SHIFT_ANIM_TICKS;
        }
    }

    private void updateGearboxInner(double forward) {
        int n = gearCount();
        double frac = Math.abs(forward) / maxSpeed();
        if (manual && driving) {
            manualGear = MathHelper.clamp(manualGear, -1, n);
            gear = manualGear;
            double top = gear < 0 ? 0.35 : gearTop(Math.max(1, gear), n);
            float target = (float) MathHelper.clamp(0.14 + 0.86 * frac / top, 0.12, 1.0);
            rpm += (target - rpm) * 0.5f;
            return;
        }
        if (forward < -0.01) {
            gear = -1;
            rpm = (float) Math.min(1.0, 0.2 + frac / 0.35 * 0.8);
            return;
        }
        if (frac < 0.005 && !hasPassengers()) {
            gear = 0;
            rpm = 0f;
            return;
        }
        if (gear < 1) {
            gear = 1;
        }
        // Gear i covers speeds up to top(i); the spacing tightens in the higher gears like a real box.
        double up = gearTop(gear, n);
        double down = gear > 1 ? gearTop(gear - 1, n) * 0.82 : 0.0;
        if (frac > up && gear < n) {
            gear++;
            shiftCut = 5;
        } else if (frac < down && gear > 1) {
            gear--;
        }
        double lo = gear > 1 ? gearTop(gear - 1, n) * 0.62 : 0.0, hi = gearTop(gear, n);
        float target = (float) MathHelper.clamp(0.18 + 0.82 * (frac - lo) / (hi - lo), 0.12, 1.0);
        rpm += (target - rpm) * 0.5f;
    }

    private static double gearTop(int gear, int n) {
        double t = (double) gear / n;
        return Math.min(1.02, 0.08 + 0.94 * Math.pow(t, 0.80));
    }

    /** Manual gearbox: switch it on or off. Returns whether it's now on. */
    public boolean toggleManual() {
        manual = !manual;
        manualGear = Math.max(1, gear);
        return manual;
    }

    /** Manual gearbox: up or down a gear (down past first is neutral, then reverse). */
    public void shift(int by) {
        int next = MathHelper.clamp(manualGear + by, -1, gearCount());
        if (next < 0 && measuredSpeed > 0.08) {
            return;                                             // not while you're rolling forwards
        }
        if (next != manualGear) {
            manualGear = next;
            shiftCut = 3;
        }
    }

    /**
     * Probes the ground under all four wheels and tilts the whole car to match: up stairs and slopes, across kerbs.
     * In the air, the nose follows the flight path instead.
     */
    private void updateGroundTilt(boolean grounded, double forward) {
        prevGroundPitch = groundPitch;
        prevGroundRoll = groundRoll;
        float targetPitch, targetRoll;
        if (grounded) {
            double yawRad = Math.toRadians(getYaw());
            double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);   // forward
            double lx = Math.cos(yawRad), lz = Math.sin(yawRad);    // left
            double half = carType.wheelbase / 2.0, track = Math.max(0.6, carType.width * 0.40);
            double y0 = getY();
            double fl = groundAt(getX() + fx * half + lx * track, getZ() + fz * half + lz * track, y0);
            double fr = groundAt(getX() + fx * half - lx * track, getZ() + fz * half - lz * track, y0);
            double rl = groundAt(getX() - fx * half + lx * track, getZ() - fz * half + lz * track, y0);
            double rr = groundAt(getX() - fx * half - lx * track, getZ() - fz * half - lz * track, y0);
            double front = (fl + fr) / 2, rear = (rl + rr) / 2, left = (fl + rl) / 2, right = (fr + rr) / 2;
            targetPitch = (float) -Math.toDegrees(Math.atan2(front - rear, carType.wheelbase));
            targetRoll = (float) Math.toDegrees(Math.atan2(left - right, track * 2));
        } else {
            double vy = getVelocity().y;
            targetPitch = (float) MathHelper.clamp(Math.toDegrees(Math.atan2(-vy, Math.max(0.2, Math.abs(forward)))) * 0.5, -20.0, 20.0);
            targetRoll = groundRoll * 0.9f;
        }
        targetPitch = MathHelper.clamp(targetPitch, -30f, 30f);
        targetRoll = MathHelper.clamp(targetRoll, -25f, 25f);
        groundPitch += (targetPitch - groundPitch) * (grounded ? 0.35f : 0.12f);
        groundRoll += (targetRoll - groundRoll) * (grounded ? 0.35f : 0.12f);
    }

    /** Height of the ground at (x, z), looking from a little above y0 downwards; clamped to a sensible range. */
    private double groundAt(double x, double z, double y0) {
        return groundAt(getEntityWorld(), x, z, y0);
    }

    static double groundAt(World world, double x, double z, double y0) {
        BlockPos up = BlockPos.ofFloored(x, y0 + 1.15, z);
        if (!world.getBlockState(up).getCollisionShape(world, up).isEmpty()) {
            return y0;                                          // that's a wall, not a hill
        }
        for (int dy = 1; dy >= -2; dy--) {
            BlockPos pos = BlockPos.ofFloored(x, y0 + dy, z);
            BlockState state = world.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(world, pos);
            if (!shape.isEmpty()) {
                net.minecraft.util.hit.BlockHitResult hit = shape.raycast(new Vec3d(x, pos.getY() + 1.6, z), new Vec3d(x, pos.getY() - 0.01, z), pos);
                if (hit == null) {
                    continue;                                   // the wheel's over the lower half of a stair: look further down
                }
                double top = hit.getPos().y;
                if (top <= y0 + 1.1) {
                    return MathHelper.clamp(top, y0 - 1.2, y0 + 1.1);
                }
            }
        }
        return y0 - 1.2;
    }

    // --------------------------------------------------------------- driving

    /** Engine force: strong low down, tailing off towards top speed; briefly cut while changing gear. */
    private double power(double speed) {
        double top = maxSpeed();
        double taper = 1.0 - Math.pow(Math.min(1.0, Math.max(0.0, speed) / top), 1.6);
        float c = getCondition();
        double health = c < 25f ? 0.55 : c < 50f ? 0.85 : 1.0;
        if (manual && driving) {
            if (manualGear == 0 || isElectric() && manualGear > 1) {
                return 0.0;
            }
            // right gear: a touch better than the automatic. Too high: it bogs down. Too low: it hits the limiter.
            double rev = Math.abs(speed) / top / gearTop(Math.max(1, manualGear), gearCount());
            double pull = rev > 1.0 ? 0.0 : rev > 0.55 ? 1.05 : MathHelper.clamp(0.30 + rev * 1.35 + (manualGear == 1 ? 0.6 : 0), 0.3, 1.05);
            return taper * pull * (1.0 + 0.10 * Math.max(0, 3 - manualGear)) * (shiftCut > 0 ? 0.35 : 1.0) * health;
        }
        double gearBoost = 1.0 + 0.10 * Math.max(0, 3 - gear);    // shorter gears pull harder
        return taper * gearBoost * (shiftCut > 0 ? 0.35 : 1.0) * health;
    }

    /** Loads the car's numbers into the tyre model: they change with model year, upgrades and what's hitched on. */
    private void setUpPhysics() {
        int spec = getSpec(), era = CarSpec.era(spec), family = CarSpec.family(era);
        CarPhysics ph = physics;
        ph.maxSpeed = maxSpeed();
        ph.accel = accel();
        ph.brake = brake() * 0.88;
        ph.wheelbase = carType.wheelbase;
        double sporty = Math.min(1.9, carType.maxSpeed) - 0.9;
        ph.grip = (0.026 + 0.014 * sporty) * CarSpec.gripMul(spec);
        ph.driveFront = carType.driveFront(era);
        ph.stability = switch (family) {
            case CarSpec.MODERN -> 0.9;
            case CarSpec.MID -> 0.65;
            case CarSpec.SEVENTIES -> 0.05;
            default -> 0.35;
        };
        ph.abs = family == CarSpec.MODERN || family == CarSpec.MID;
        ph.bike = carType.isBike();
        ph.towing = towTicks > 0 ? Math.min(1.2, towMass / Math.max(0.5, carType.mass()) * 0.8) : 0.0;
    }

    /** Reads the ground under both axles into the tyre model. */
    private void readGround(double fx, double fz) {
        double half = carType.wheelbase / 2.0, off = offroad();
        World world = getEntityWorld();
        boolean wet = world.hasRain(BlockPos.ofFloored(getX(), getY() + 1.2, getZ()));
        BlockState f = Surface.under(world, getX() + fx * half, getY(), getZ() + fz * half);
        BlockState r = Surface.under(world, getX() - fx * half, getY(), getZ() - fz * half);
        Surface front = f == null ? null : Surface.of(f), rear = r == null ? null : Surface.of(r);
        physics.gripFront = front == null ? 0.25 : front.gripFor(off, wet);
        physics.gripRear = rear == null ? 0.25 : rear.gripFor(off, wet);
        physics.drag = ((front == null ? 0 : front.dragFor(off)) + (rear == null ? 0 : rear.dragFor(off))) / 2;
        physics.slope = Math.toRadians(MathHelper.clamp(groundPitch, -30f, 30f));
    }

    private void drive() {
        final CarType t = carType;
        final LivingEntity driver = getControllingPassenger();
        if (shiftCut > 0) {
            shiftCut--;
        }
        if (towTicks > 0) {
            towTicks--;
        }
        if (bumpTicks > 0) {
            bumpTicks--;
        }

        float throttle = 0f;
        float steerInput = 0f;
        boolean handbrake = false;
        if (driver instanceof PlayerEntity player) {
            throttle = MathHelper.clamp(player.forwardSpeed, -1f, 1f);
            steerInput = MathHelper.clamp(player.sidewaysSpeed, -1f, 1f);
            handbrake = handbrakeHook.getAsBoolean();
        }

        if (t.isBoat()) {
            driveBoat(driver, throttle, steerInput);
            return;
        }

        final CarPhysics ph = physics;
        final double depth = getFluidHeight(net.minecraft.registry.tag.FluidTags.WATER);
        final boolean water = depth > 0.05;
        airTicks = grounded() ? 0 : airTicks + 1;
        holding = false;
        // the wheels hang down and stay in touch for a moment as the ground drops away
        final boolean ground = airTicks < 4;
        Vec3d vel = getVelocity();

        // Heading basis: f = forward, l = left. Velocity is split into "along the car" and "sideways" parts so the car can slide.
        double yawRad = Math.toRadians(getYaw());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
        double lx = Math.cos(yawRad), lz = Math.sin(yawRad);
        double speed = vel.x * fx + vel.z * fz;
        double slide = vel.x * lx + vel.z * lz;

        if (driver == null) {                               // parked: the handbrake's on, unless something shoves it
            driving = false;
            cruiseSpeed = 0.0;
            if (hoistTicks > 0) {
                hoistTicks--;
                setPosition(getX(), hoistY, getZ());
                setVelocity(Vec3d.ZERO);
                fallDistance = 0;
                ph.rest();
                return;
            }
            if (shoveTicks > 0) {
                shoveTicks--;
                double grip = 0.016 * Surface.of(getEntityWorld().getBlockState(BlockPos.ofFloored(getX(), getY() - 0.2, getZ()))).grip;
                double v = Math.hypot(vel.x, vel.z), k = v < grip ? 0 : (v - grip) / v;
                if (k == 0) {
                    shoveTicks = 0;
                }
                vel = new Vec3d(vel.x * k, vel.y, vel.z * k);
            } else {
                vel = new Vec3d(0, vel.y, 0);
            }
            ph.rest();
            double vy = water ? Math.max(vel.y - 0.02, -0.12) * 0.8 : (vel.y - 0.08) * 0.98;
            setVelocity(vel.x, vy, vel.z);
            move(MovementType.SELF, getVelocity());
            return;
        }
        if (!driving) {                                     // just got in
            driving = true;
            manualGear = 1;
            ph.rest();
            ph.steer = 0;
        }

        // ---- out of fuel, broken down or flooded: the engine is dead. You can still brake and coast, but not accelerate.
        boolean creative = driver instanceof PlayerEntity p && p.getAbilities().creativeMode;
        double snorkel = 0.75 + 0.55 * offroad() + rideOffset() + (t.design != null && t.design.snorkel ? 0.5 : 0) + t.height * 0.12;
        boolean flooded = water && depth > snorkel;
        if (!hasFuel() && !creative || isBroken() || flooded) {
            cruiseSpeed = 0.0;
            if (throttle > 0f || (throttle < 0f && speed <= 0.005)) {
                throttle = 0f;
            }
        }

        // ---- cruise control: holds a set speed. Brake, handbrake, a crash, water or leaving the seat cancel it; W raises it.
        if (cruiseSpeed > 0.0) {
            if (throttle < 0f || handbrake || water || horizontalCollision || speed < 0.08) {
                cruiseSpeed = 0.0;
            } else if (throttle > 0f) {
                cruiseSpeed = Math.min(maxSpeed(), cruiseSpeed + 0.0015);
            }
        }
        final boolean cruising = cruiseSpeed > 0.0;

        if (ground || water) {
            setUpPhysics();
            readGround(fx, fz);
            if (airTicks > 0) {
                ph.gripFront *= 0.6;
                ph.gripRear *= 0.6;
            }
            ph.speed = speed;
            ph.slide = slide;

            // ---- pedals: S brakes, then reverses once you've stopped
            double engine = 0, pedal = 0;
            if (cruising && throttle == 0f) {
                double error = cruiseSpeed - speed;
                if (error >= 0.0) {
                    engine = accel() * MathHelper.clamp(error * 60.0, 0.0, 1.0) * power(speed) + ph.resistance(speed);
                } else {
                    pedal = Math.min(0.35, -error * 0.5 / brake());
                }
            } else if (manual && manualGear < 0) {              // manual, in reverse: W backs up
                if (throttle > 0f) {
                    engine = -accel() * 0.6 * throttle * (1.0 - Math.max(0, -speed) / (maxSpeed() * 0.35));
                } else if (throttle < 0f) {
                    pedal = -throttle;
                }
            } else if (throttle > 0f) {
                if (speed < -0.02) {
                    pedal = throttle;
                } else {
                    engine = accel() * throttle * power(speed);
                }
            } else if (throttle < 0f) {
                if (speed > 0.02 || manual) {
                    pedal = -throttle;
                } else {
                    engine = accel() * 0.6 * throttle * (1.0 - Math.max(0, -speed) / (maxSpeed() * 0.35));
                }
            } else {
                engine = -MathHelper.clamp(speed * 0.010, -0.006, 0.006);       // engine braking
            }
            if (steerInput < 0.01f && steerInput > -0.01f) {
                steerInput = 0f;
            }
            ph.tick(engine, pedal, steerInput, handbrake && !t.isBike());
            if (handbrake && t.isBike()) {
                ph.speed -= Math.signum(ph.speed) * Math.min(Math.abs(ph.speed), brake() * 0.5);
            }
            speed = ph.speed;
            slide = ph.slide;
            if (throttle == 0f && !cruising && Math.abs(speed) < 0.012 && Math.abs(slide) < 0.02) {
                speed = 0.0;                                    // it doesn't creep off down hills by itself
                slide *= 0.5;
                ph.yawRate *= 0.5;
            }
            if (water) {                                        // the deeper, the harder it pushes back
                double deep = MathHelper.clamp(depth / 1.1, 0.0, 1.0);
                speed *= 1.0 - 0.13 * deep;
                slide *= 1.0 - 0.25 * deep;
            }
            // the car turns as it slides, so its new velocity is measured along its new heading
            setYaw(getYaw() - (float) Math.toDegrees(ph.yawRate));
            yawRad = Math.toRadians(getYaw());
            fx = -Math.sin(yawRad);
            fz = Math.cos(yawRad);
            lx = Math.cos(yawRad);
            lz = Math.sin(yawRad);
            vel = new Vec3d(fx * speed + lx * slide, vel.y, fz * speed + lz * slide);
        } else {
            vel = new Vec3d(vel.x * 0.995, vel.y, vel.z * 0.995);   // airborne: keep momentum, and whatever spin it left with
            ph.yawRate = MathHelper.clamp(ph.yawRate * 0.97, -0.12, 0.12);
            setYaw(getYaw() - (float) Math.toDegrees(ph.yawRate));
        }

        double kept = smashThrough(vel);
        vel = vel.multiply(kept, 1.0, kept);

        // Climb stairs, slabs and full-block ledges. Done before gravity is applied: if gravity (-0.08) were part of the
        // same movement it would eat into the lift and a 1.0-high ledge could never be cleared.
        boolean stepped = false;
        if (ground && vel.x * vel.x + vel.z * vel.z > 1.0E-4) {
            double before = getY();
            stepped = tryStepUp(vel.x, vel.z);
            stepTicks = stepped ? 4 : stepTicks;
            double up = getY() - before;
            if (up > 0.2) {                                     // hitting a ledge costs speed and jolts the springs
                double lost = (up > 0.6 ? 0.13 : 0.03) * up * (1.0 - 0.75 * offroad());
                vel = vel.multiply(1.0 - lost, 1.0, 1.0 - lost);
                double hit = Math.min(1.0, Math.abs(speed));
                heaveVel -= (float) (0.05 * up * hit);
                pitchVel -= (float) (1.6 * up * hit * Math.signum(speed));
            }
        }

        double vy;
        if (stepped) {
            vy = 0.0;                                   // hold the raised height for this tick; gravity resumes next tick
        } else if (water) {
            vy = Math.max(vel.y - 0.02, -0.12) * 0.8;
        } else {
            vy = (vel.y - 0.08) * 0.98;
            double v = Math.hypot(vel.x, vel.z);
            if (stepTicks > 0) {
                stepTicks--;
            } else if (airTicks == 1 && vy > -0.35 && v < 0.75 && blocked(getBoundingBox().offset(vel.x, v < 0.45 ? -1.05 : -0.62, vel.z))) {
                vy = -0.45;                             // rolling down a step: follow the ground instead of flying off it
            }
        }

        if (!stepped && ground && vy < 0 && !water) {
            // climbing a slope: don't sink back into it on the way up, or its next tread would be a wall
            Box box = getBoundingBox();
            double dy = net.minecraft.util.shape.VoxelShapes.calculateMaxOffset(Direction.Axis.Y, box, getEntityWorld().getBlockCollisions(this, box.stretch(0, vy, 0)), vy);
            if (dy < -1e-4 && blocked(box.offset(vel.x, dy + 0.002, vel.z)) && !blocked(box.offset(vel.x, 0.002, vel.z))) {
                vy = 0.0;
                holding = true;
            }
        }
        holding |= stepped;
        setVelocity(vel.x, vy, vel.z);
        double beforeX = getX(), beforeZ = getZ();
        move(MovementType.SELF, getVelocity());

        // Hitting a wall: head-on it bounces back a little; at an angle it scrapes along and gets turned to run beside it.
        if (horizontalCollision) {
            double movedX = getX() - beforeX, movedZ = getZ() - beforeZ;
            boolean hitX = Math.abs(vel.x) > 0.03 && Math.abs(movedX) < Math.abs(vel.x) - 1e-4;
            boolean hitZ = Math.abs(vel.z) > 0.03 && Math.abs(movedZ) < Math.abs(vel.z) - 1e-4;
            double bx = hitX ? -vel.x * 0.22 : getVelocity().x, bz = hitZ ? -vel.z * 0.22 : getVelocity().z;
            if (hitX != hitZ) {
                double into = hitX ? Math.abs(vel.x) : Math.abs(vel.z), along = hitX ? vel.z : vel.x;
                double scrape = Math.min(Math.abs(along), into * 0.25);
                if (hitX) {
                    bz -= Math.signum(along) * scrape;
                } else {
                    bx -= Math.signum(along) * scrape;
                }
                if (Math.abs(along) > into * 0.6 && speed > 0.1) {
                    float wall = hitX ? (along > 0 ? 0f : 180f) : (along > 0 ? -90f : 90f);
                    float turn = MathHelper.wrapDegrees(wall - getYaw());
                    ph.yawRate = -Math.toRadians(MathHelper.clamp(turn * 0.22f, -7f, 7f));
                }
            } else {
                ph.yawRate *= 0.3;
            }
            setVelocity(bx, getVelocity().y, bz);
            double hit = Math.hypot(hitX ? vel.x : 0, hitZ ? vel.z : 0);
            CarEntity other = getEntityWorld().isClient() && hit > 0.05 ? carAhead(vel.x / Math.max(1e-6, vel.horizontalLength()), vel.z / Math.max(1e-6, vel.horizontalLength())) : null;
            if (other != null) {
                // another car gives way: keep the share of the speed that our weight earns us
                double share = 0.85 * t.mass() / (t.mass() + other.carType.mass());
                // (it takes the other one a few ticks to get out of the way: that's all one knock, so only lose the speed once)
                double keep = bumpTicks > 0 ? 1.0 : share;
                setVelocity(vel.x * keep, getVelocity().y, vel.z * keep);
                hit *= 1.0 - share * 0.6;
            }
            if (hit > 0.16 && getEntityWorld().isClient() && softWall(vel)) {
                hit *= 0.3;
            }
            if (bumpTicks > 0) {
                hit = 0;                                        // still the same knock
            }
            if (getEntityWorld().isClient() && hit > 0.16) {
                impactHook.accept(this, vel.x, vel.z, hit, false);
                bumpTicks = other != null ? 12 : 4;
            }
            if (getEntityWorld().isClient() && hit > 0.22) {
                getEntityWorld().playSoundClient(getX(), getY(), getZ(), ModSounds.CRASH, SoundCategory.NEUTRAL,
                        (float) Math.min(1.0, 0.3 + hit), 0.9f + random.nextFloat() * 0.2f, false);
                pitchVel += (float) (Math.signum(speed) * Math.min(2.6, hit * 3.5));
                rollVel += (random.nextFloat() - 0.5f) * 2f;
            }
        }
    }

    public static final net.minecraft.registry.tag.TagKey<net.minecraft.block.Block> CUSHIONING = net.minecraft.registry.tag.TagKey.of(
            net.minecraft.registry.RegistryKeys.BLOCK, Ids.of("cushioning"));

    /** Is it a tyre wall (or something as soft) it has just hit? */
    private boolean softWall(Vec3d vel) {
        double v = Math.max(1e-6, vel.horizontalLength());
        Box touch = getBoundingBox().offset(vel.x / v * 0.4, 0.1, vel.z / v * 0.4);
        for (BlockPos p : BlockPos.iterate(BlockPos.ofFloored(touch.minX, touch.minY, touch.minZ), BlockPos.ofFloored(touch.maxX, touch.minY + 0.9, touch.maxZ))) {
            if (getEntityWorld().getBlockState(p).isIn(CUSHIONING)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ smashing through things

    public static final net.minecraft.registry.tag.TagKey<net.minecraft.block.Block> SMASHABLE = net.minecraft.registry.tag.TagKey.of(
            net.minecraft.registry.RegistryKeys.BLOCK, Ids.of("smashable"));
    /** Cones and the like: a nudge is enough. */
    public static final net.minecraft.registry.tag.TagKey<net.minecraft.block.Block> FLIMSY = net.minecraft.registry.tag.TagKey.of(
            net.minecraft.registry.RegistryKeys.BLOCK, Ids.of("flimsy"));
    /** Slowest speed that goes through a breakable block, blocks per tick. */
    public static final double SMASH_SPEED = 0.35;

    /** Driver's client: leaves, glass, traffic cones and the like don't stop a car that's really moving. Returns the share of its speed it keeps. */
    private double smashThrough(Vec3d vel) {
        double v = Math.hypot(vel.x, vel.z);
        if (!getEntityWorld().isClient() || !smashAllowed || v < 0.08) {
            return 1.0;
        }
        Box ahead = getBoundingBox().stretch(vel.x * 1.6, 0, vel.z * 1.6).expand(0.12, 0, 0.12).withMinY(getY() + 0.05);
        List<BlockPos> hits = null;
        for (BlockPos p : BlockPos.iterate(BlockPos.ofFloored(ahead.minX, ahead.minY, ahead.minZ), BlockPos.ofFloored(ahead.maxX, ahead.maxY, ahead.maxZ))) {
            BlockState st = getEntityWorld().getBlockState(p);
            if (!st.isAir() && (st.isIn(FLIMSY) || v >= SMASH_SPEED && st.isIn(SMASHABLE)) && !st.getCollisionShape(getEntityWorld(), p).isEmpty()) {
                if (hits == null) {
                    hits = new java.util.ArrayList<>();
                }
                hits.add(p.toImmutable());
                if (hits.size() >= 48) {
                    break;
                }
            }
        }
        if (hits != null) {
            smashHook.accept(this, hits);
            return Math.max(0.55, 1.0 - 0.012 * hits.size());   // each one takes a little of the speed
        }
        return 1.0;
    }

    // ------------------------------------------------------------------ boats

    /** Client and server: is the hull in the water right now (for the renderer's wake and bob). */
    public boolean afloat;
    /** Sailboats: 0..1 how well the sail is drawing (for the boom and the HUD). */
    public float sailDraw;
    private int ironsNag;

    /** Height of the water surface under the hull, or NaN if there's no water there. */
    private double waterSurface() {
        BlockPos.Mutable p = new BlockPos.Mutable();
        double best = Double.NaN;
        int x = MathHelper.floor(getX()), z = MathHelper.floor(getZ());
        for (int by = MathHelper.floor(getY()) - 1; by <= MathHelper.floor(getY()) + 2; by++) {
            p.set(x, by, z);
            net.minecraft.fluid.FluidState fs = getEntityWorld().getFluidState(p);
            if (fs.isIn(net.minecraft.registry.tag.FluidTags.WATER)) {
                double top = by + fs.getHeight(getEntityWorld(), p);
                if (Double.isNaN(best) || top > best) {
                    best = top;
                }
            }
        }
        return best;
    }

    /**
     * Which way the wind blows towards (degrees, same convention as entity yaw). It changes gently over each
     * Minecraft day, the same for everyone in the world.
     */
    public static float windYaw(World world) {
        long time = world.getTimeOfDay();
        long day = Math.floorDiv(time, 24000L);
        double f = (time - day * 24000L) / 24000.0;
        double a = windHash(day), b = windHash(day + 1);
        double d = MathHelper.wrapDegrees(b - a);
        double s = f * f * (3 - 2 * f);                               // smooth from one day's wind to the next
        return (float) MathHelper.wrapDegrees(a + d * s);
    }

    private static double windHash(long day) {
        long h = day * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) % 3600L / 10.0;
    }

    /**
     * Angle between the bow and where the wind comes from, 0..180 degrees: under ~40 the sail can't draw ("in irons"),
     * around 90 (a beam reach) is fastest, dead downwind is a bit slower.
     */
    public float angleOffWind() {
        float from = windYaw(getEntityWorld()) + 180f;
        return Math.abs(MathHelper.wrapDegrees(getYaw() - from));
    }

    /** Is the wind coming over the boat's left side (so the boom swings out to the right)? */
    public boolean windFromLeft() {
        float from = windYaw(getEntityWorld()) + 180f;
        return MathHelper.wrapDegrees(from - getYaw()) < 0;
    }

    private static float sailEfficiency(float off) {
        if (off < 38f) {
            return 0f;
        }
        if (off < 95f) {
            return (off - 38f) / 57f;
        }
        return 1f - (off - 95f) / 85f * 0.3f;                        // running downwind: still good, a bit slower
    }

    /**
     * Boat handling: floats at its waterline, the engine (or the sail) pushes along the hull, water drag holds it back,
     * the rudder turns it (it needs way on: little steering when stopped), and the hull slides sideways in turns before
     * the water grips it. Out of the water it's beached: it barely moves.
     */
    private void driveBoat(LivingEntity driver, float throttle, float steerInput) {
        final CarType t = carType;
        double surface = waterSurface();
        afloat = !Double.isNaN(surface) && surface > getY() + 0.05;
        Vec3d vel = getVelocity();
        double yawRad = Math.toRadians(getYaw());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad), lx = Math.cos(yawRad), lz = Math.sin(yawRad);
        double speed = vel.x * fx + vel.z * fz;
        double slide = vel.x * lx + vel.z * lz;
        final double speedBefore = speed;
        boolean creative = driver instanceof PlayerEntity p && p.getAbilities().creativeMode;
        boolean engine = driver != null && (t.sail || hasFuel() || creative);
        double vy;

        if (afloat) {
            // ---- thrust
            double top = maxSpeed();
            if (engine && t.sail) {
                float eff = sailEfficiency(angleOffWind());
                sailDraw += (eff * (throttle > 0f ? 1f : 0.35f) - sailDraw) * 0.08f;
                speed += accel() * 2.2 * sailDraw * (1.0 - Math.max(0.0, speed) / (top * (0.45 + 0.55 * eff) + 0.01));
                if (throttle < 0f) {
                    speed = Math.max(-0.06, speed - 0.004);                // drop the sail and paddle back
                }
                if (driver instanceof PlayerEntity p && !getEntityWorld().isClient() && eff == 0f && throttle > 0f && ironsNag-- <= 0) {
                    p.sendMessage(net.minecraft.text.Text.literal("In irons: the wind's dead ahead. Turn across it to sail"), true);
                    ironsNag = 60;
                }
            } else if (engine && throttle > 0f) {
                speed += accel() * throttle * (1.0 - Math.max(0.0, speed) / top);
            } else if (engine && throttle < 0f) {
                speed = speed > 0.02 ? speed - brake() * 0.5 : Math.max(-top * 0.3, speed + accel() * 0.5 * throttle);
            }
            // ---- water drag (and a parked boat drifts to a stop)
            speed -= speed * (driver == null ? 0.05 : 0.012) + speed * Math.abs(speed) * 0.006;
            if (Math.abs(speed) < 0.002 && throttle == 0f) {
                speed = 0.0;
            }
            // ---- rudder: needs water flowing past it; prop wash gives a little bite even when slow
            float way = (float) Math.min(1.0, Math.abs(speed) / 0.35);
            float bite = way * 0.85f + (engine && throttle != 0f && !t.sail ? 0.25f : 0.08f);
            float target = driver == null ? 0f : steerInput * 30f;
            steerAngle += MathHelper.clamp(target - steerAngle, -4f, 4f);
            double omega = steerAngle / 30f * t.turnRate * Math.min(1f, bite) * (speed < -0.01 ? -1 : 1);
            double worldX = fx * speed + lx * slide, worldZ = fz * speed + lz * slide;
            setYaw(getYaw() - (float) omega);
            yawRad = Math.toRadians(getYaw());
            fx = -Math.sin(yawRad);
            fz = Math.cos(yawRad);
            lx = Math.cos(yawRad);
            lz = Math.sin(yawRad);
            speed = worldX * fx + worldZ * fz;
            slide = (worldX * lx + worldZ * lz) * (this.carType == CarType.JET_SKI ? 0.86 : 0.90);
            // ---- float: a damped spring holds the hull at its waterline
            double sink = surface - t.draft - getY();
            vy = (vel.y + sink * 0.10) * 0.78;
            vy = MathHelper.clamp(vy, -0.3, 0.3);
            fallDistance = 0f;
        } else {
            sailDraw *= 0.9f;
            if (isOnGround()) {                                         // beached: shove it a little at a time
                speed = speed * 0.4 + (engine ? throttle * 0.012 : 0.0);
                slide *= 0.4;
                float target = driver == null ? 0f : steerInput * 30f;
                steerAngle += MathHelper.clamp(target - steerAngle, -4f, 4f);
                setYaw(getYaw() - steerAngle / 30f * 0.8f * Math.signum((float) speed));
            }
            vy = (vel.y - 0.08) * 0.98;
        }
        lastLongAccel = speed - speedBefore;
        setVelocity(fx * speed + lx * slide, vy, fz * speed + lz * slide);
        move(MovementType.SELF, getVelocity());
        if (horizontalCollision && Math.abs(speed) > 0.3 && getEntityWorld().isClient()) {
            getEntityWorld().playSoundClient(getX(), getY(), getZ(), SoundEvents.ENTITY_BOAT_PADDLE_LAND, SoundCategory.NEUTRAL, 1f, 0.6f, false);
        }
    }

    /** Client: spray off the bow and a foaming wake behind a moving boat. */
    private void boatWake() {
        if (!afloat || Math.abs(measuredSpeed) < 0.08 || !getEntityWorld().isClient()) {
            return;
        }
        float[] ext = carType.extent();
        double yawRad = Math.toRadians(getYaw());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad), lx = Math.cos(yawRad), lz = Math.sin(yawRad);
        double wy = getY() + carType.draft + 0.05;
        int n = (int) Math.min(6, Math.abs(measuredSpeed) * 7);
        for (int i = 0; i < n; i++) {
            double side = random.nextBoolean() ? 1 : -1;
            double sx = getX() + fx * (ext[1] + 0.1) + lx * side * ext[0] * random.nextDouble();
            double sz = getZ() + fz * (ext[1] + 0.1) + lz * side * ext[0] * random.nextDouble();
            getEntityWorld().addParticleClient(net.minecraft.particle.ParticleTypes.SPLASH, sx, wy, sz, -fx * 0.1, 0.12, -fz * 0.1);
            if (random.nextInt(3) == 0) {
                getEntityWorld().addParticleClient(net.minecraft.particle.ParticleTypes.BUBBLE, sx, wy - 0.3, sz, 0, 0.02, 0);
            }
        }
        if (Math.abs(measuredSpeed) > 0.4) {
            for (int side = -1; side <= 1; side += 2) {
                double bx = getX() + fx * (ext[2] - 0.4) + lx * side * ext[0] * 0.8;
                double bz = getZ() + fz * (ext[2] - 0.4) + lz * side * ext[0] * 0.8;
                getEntityWorld().addParticleClient(net.minecraft.particle.ParticleTypes.SPLASH, bx, wy, bz, lx * side * 0.15, 0.2, lz * side * 0.15);
            }
        }
    }

    // ------------------------------------------------------------------ motorcycles

    /** Client: the bike's lean (degrees, + = to the left), front-wheel lift, and kickstand (0 up .. 1 down). */
    public float bikeLean, prevBikeLean, wheelie, prevWheelie, standAnim, prevStandAnim;
    /** Client: 0..1 how far the rider's foot is down (stopped with someone on). */
    public float footDown, prevFootDown;

    private void updateBikeVisuals(double forward) {
        prevBikeLean = bikeLean;
        prevWheelie = wheelie;
        prevStandAnim = standAnim;
        prevFootDown = footDown;
        boolean ridden = getControllingPassenger() != null;
        boolean jetSki = carType == CarType.JET_SKI;
        float target;
        float maxLean = carType == CarType.CRUISER ? 32f : carType == CarType.DIRT_BIKE ? 42f : jetSki ? 30f : 48f;
        if (ridden || jetSki) {
            // lean to balance the turn: tan(lean) = sideways acceleration / gravity
            double omega = Math.toRadians(-yawVelocity);
            target = (float) Math.toDegrees(Math.atan2(forward * omega, 0.08));
            target = MathHelper.clamp(target, -maxLean, maxLean);
            boolean stopped = Math.abs(forward) < 0.035;
            if (stopped && !jetSki) {
                target = 4f;                                              // foot down on the left
            }
            footDown += ((stopped && !jetSki && ridden ? 1f : 0f) - footDown) * 0.25f;
        } else {
            target = 9.5f;                                                // parked on its side stand
            footDown *= 0.6f;
        }
        bikeLean += (target - bikeLean) * (ridden ? 0.22f : 0.15f);
        standAnim += ((!ridden && !jetSki ? 1f : 0f) - standAnim) * 0.2f;
        // hard launches lift the front wheel (the sport and dirt bikes); it drops back as speed builds
        float push = (float) (measuredSpeed - prevMeasuredSpeed);
        float lift = 0f;
        if (ridden && !jetSki && carType != CarType.CRUISER && forward > 0.02 && forward < 0.7 && push > 0.03) {
            lift = MathHelper.clamp((push - 0.03f) * 600f, 0f, 14f);
        }
        if (jetSki && afloat) {
            lift = (float) MathHelper.clamp(forward * 6.0, 0.0, 4.0);     // the nose rides up as it planes
        }
        wheelie += (lift - wheelie) * (lift > wheelie ? 0.35f : 0.12f);
    }

    /** Lifts the car onto a ledge ahead of it (smallest lift that clears it). Returns true if it stepped. */
    private boolean tryStepUp(double dx, double dz) {
        Box box = getBoundingBox();
        if (!blocked(box.offset(dx, 0.002, dz))) {
            return false;
        }
        for (double up : STEP_HEIGHTS) {
            if (!blocked(box.offset(dx, up + 0.004, dz)) && !blocked(box.offset(0.0, up + 0.004, 0.0))) {
                setPosition(getX(), getY() + up, getZ());
                fallDistance = 0.0f;
                stepOffset -= (float) up;      // draw the car where it was and let it ease up
                return true;
            }
        }
        return false;
    }

    private boolean blocked(Box box) {
        return getEntityWorld().getBlockCollisions(this, box).iterator().hasNext();
    }

    // -------------------------------------------------- server-side impacts

    private void serverCollisionEffects(boolean simulatedHere) {
        LivingEntity driver = getControllingPassenger();
        if (driver == null || simulatedHere) {
            return;
        }
        double v = Math.hypot(paceX, paceZ);
        if (v > 0.30) {
            runOver(driver, v, paceX, paceZ);
        } else if (v < 0.12 && driver.forwardSpeed > 0f && !carType.isBoat()) {
            double yawRad = Math.toRadians(getYaw());
            shunt(-Math.sin(yawRad), Math.cos(yawRad), 0);          // leaning on something: push it along
        }
    }

    /** Set by the client initializer: tells the server how hard the driver's car just hit something. */
    public static ImpactHook impactHook = (car, vx, vz, hit, landing) -> {
    };

    public interface ImpactHook {
        void accept(CarEntity car, double vx, double vz, double hit, boolean landing);
    }

    private long lastImpact;

    /** Server: the driver's game says the car hit something (or landed) this hard, blocks per tick lost. */
    public void impact(double vx, double vz, double hit, boolean landing) {
        if (getEntityWorld().getTime() - lastImpact < 4 || !(hit > 0) || hit > 6) {
            return;
        }
        lastImpact = getEntityWorld().getTime();
        if (landing) {
            wear((float) ((hit - 0.6) * 22.0 * (1.0 - 0.5 * offroad())));
            return;
        }
        wear((float) ((hit - 0.2) * 30.0));
        double v = Math.max(1e-6, Math.hypot(vx, vz));
        shunt(vx / v, vz / v, hit);
        if (hit > 0.45) {
            crash(hit);
        }
    }

    /** Runs into (or leans on) other cars: they get shoved, by how hard the hit was and how heavy each of them is. */
    private void shunt(double nx, double nz, double lost) {
        boolean pushing = lost <= 0;
        CarEntity other = carAhead(nx, nz);
        if (other == null) {
            return;
        }
        double share = carType.mass() / (carType.mass() + other.carType.mass());
        double push = pushing ? 0.05 * share * 2 : lost * share * 1.5;
        other.shove(nx * push, nz * push);
        if (!pushing) {
            other.wear((float) (lost * 22 * share));
        }
    }

    /** The car touching this one on the side it's heading (nx, nz: unit direction), or null. */
    private CarEntity carAhead(double nx, double nz) {
        for (CarEntity other : getEntityWorld().getEntitiesByClass(CarEntity.class, getBoundingBox().expand(0.3).stretch(nx * 0.5, 0, nz * 0.5),
                c -> c != this && !c.isRemoved() && !c.hasVehicle())) {
            if ((other.getX() - getX()) * nx + (other.getZ() - getZ()) * nz > 0) {
                return other;
            }
        }
        return null;
    }

    private void runOver(LivingEntity driver, double horizontalSpeed, double dx, double dz) {
        Box area = getBoundingBox().expand(0.25, 0.0, 0.25);
        List<LivingEntity> victims = getEntityWorld().getEntitiesByClass(LivingEntity.class, area,
                e -> e.isAlive() && e != driver && !hasPassenger(e) && !e.isSpectator());
        if (victims.isEmpty()) {
            return;
        }
        DamageSource source = driver instanceof PlayerEntity player
                ? getEntityWorld().getDamageSources().playerAttack(player)
                : getEntityWorld().getDamageSources().generic();
        float damage = (float) ((horizontalSpeed - 0.25) * 18.0);
        for (LivingEntity victim : victims) {
            if (victim.sidedDamage(source, damage)) {
                victim.takeKnockback(0.9, -dx, -dz);
            }
        }
    }

    private void crash(double speedLost) {
        // seat belts and airbags got better over the years
        float belts = switch (CarSpec.family(getEra())) {
            case CarSpec.MODERN -> 0.55f;
            case CarSpec.MID -> 0.75f;
            default -> 1f;
        };
        float damage = (float) (Math.min(1.4, speedLost - 0.35) * 12.0) * (carType.isBike() ? 1.3f : belts);
        for (Entity passenger : getPassengerList()) {
            if (passenger instanceof LivingEntity living) {
                living.sidedDamage(getEntityWorld().getDamageSources().flyIntoWall(), damage);
            }
        }
        getEntityWorld().playSound(null, getX(), getY(), getZ(), ModSounds.CRASH, SoundCategory.NEUTRAL, 1.2f, 0.85f);
    }
}
