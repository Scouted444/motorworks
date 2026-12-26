package com.motorworks;

import net.minecraft.item.tooltip.TooltipType;
import com.motorworks.mc.Data;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.Consumer;

/** The hand tools you use on (or around) cars. What each one does is decided by {@link Kind}. */
public class ToolItem extends Item {
    public enum Kind {
        CATALOGUE("showroom_catalogue", 0,
                "Right-click to look through every car there is", "Pick one and have it delivered: paid in emeralds, free in creative"),
        SPRAY_GUN("spray_gun", 200,
                "Right-click to choose from 40 paint colours", "Right-click a car to respray it", "Sneak + right-click a car to copy its colour"),
        RIM_WRENCH("rim_wrench", 0,
                "Right-click a car for the next set of wheels", "Sneak + right-click for the previous set"),
        KEY_FOB("key_fob", 0,
                "Right-click your car to pair it", "Right-click from a distance to lock or unlock it", "Sneak + right-click to find where you parked"),
        SCANNER("diagnostic_scanner", 0,
                "Right-click a car to read out everything about it"),
        RADAR_GUN("radar_gun", 0,
                "Hold it and aim at a vehicle to clock its speed", "Right-click to freeze the reading");

        public final String id;
        public final int uses;
        public final String[] help;

        Kind(String id, int uses, String... help) {
            this.id = id;
            this.uses = uses;
            this.help = help;
        }
    }

    /** Screens and sounds that only exist on the client, filled in by MotorworksClient. */
    public static Runnable openCatalogue, radarTrigger;
    public static Consumer<Hand> openPalette;
    public static Consumer<CarEntity> openScanner;

    private static final double FOB_RANGE = 128;

    public final Kind kind;

    public ToolItem(Kind kind) {
        super(kind.uses > 0 ? new Settings().maxDamage(kind.uses) : new Settings().maxCount(1));
        this.kind = kind;
    }

    // ------------------------------------------------------------------ spray gun colour

    public static int color(ItemStack stack) {
        NbtCompound n = Data.of(stack);
        return n != null && n.contains("Color") ? Palette.clamp(n.getInt("Color")) : 14;
    }

    public static void setColor(ItemStack stack, int color) {
        Data.putInt(stack, "Color", Palette.clamp(color));
    }

    // ------------------------------------------------------------------ in the air

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        switch (kind) {
            case CATALOGUE -> {
                if (world.isClient && openCatalogue != null) {
                    openCatalogue.run();
                }
            }
            case SPRAY_GUN -> {
                if (world.isClient && openPalette != null) {
                    openPalette.accept(hand);
                }
            }
            case RADAR_GUN -> {
                if (world.isClient && radarTrigger != null) {
                    radarTrigger.run();
                }
                return TypedActionResult.consume(stack);
            }
            case KEY_FOB -> {
                if (user instanceof ServerPlayerEntity sp) {
                    fob(sp, stack);
                }
                user.getItemCooldownManager().set(this, 10);
            }
            default -> {
                if (!world.isClient) {
                    user.sendMessage(Text.literal("Use it on a car"), true);
                }
            }
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    /** Points the fob at the paired car, or failing that the nearest car you own. */
    private void fob(ServerPlayerEntity player, ItemStack stack) {
        ServerWorld world = player.getServerWorld();
        CarEntity car = null;
        java.util.UUID id = Data.uuid(stack, "Car");
        boolean paired = id != null;
        if (paired && world.getEntity(id) instanceof CarEntity c && !c.isRemoved()) {
            car = c;
        }
        if (car == null && !paired) {
            double best = FOB_RANGE * FOB_RANGE;
            for (CarEntity c : world.getEntitiesByClass(CarEntity.class, player.getBoundingBox().expand(FOB_RANGE), c -> player.getUuid().equals(c.getOwner()))) {
                if (c.squaredDistanceTo(player) < best) {
                    best = c.squaredDistanceTo(player);
                    car = c;
                }
            }
        }
        if (car == null || car.squaredDistanceTo(player) > FOB_RANGE * FOB_RANGE) {
            player.sendMessage(Text.literal(paired ? "No signal: your car is out of range" : "None of your cars are in range"), true);
            world.playSound(null, player.getBlockPos(), SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.3f, 0.7f);
            return;
        }
        world.playSound(null, player.getBlockPos(), SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.3f, 1.8f);
        if (!player.isSneaking()) {
            car.toggleLock(player);
            return;
        }
        car.flashLights(60);
        car.getWorld().playSound(null, car.getX(), car.getY(), car.getZ(), ModSounds.HORN, SoundCategory.NEUTRAL, 3f, 1.7f);
        for (int i = 0; i < 40; i++) {                              // a column of sparks to walk towards
            world.spawnParticles(player, ParticleTypes.END_ROD, true, car.getX(), car.getY() + 2 + i * 0.5, car.getZ(), 2, 0.05, 0.1, 0.05, 0.0);
        }
        double dx = car.getX() - player.getX(), dz = car.getZ() - player.getZ();
        float bearing = MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - player.getYaw());
        String way = Math.abs(bearing) < 30 ? "straight ahead" : Math.abs(bearing) > 150 ? "behind you"
                : (Math.abs(bearing) < 60 ? "ahead to the " : Math.abs(bearing) > 120 ? "behind to the " : "to the ") + (bearing > 0 ? "right" : "left");
        player.sendMessage(Text.literal("Your car is " + Math.round(Math.sqrt(dx * dx + dz * dz)) + " blocks away, " + way), true);
    }

    // ------------------------------------------------------------------ on a car

    /** Using this tool on a car: the result, or null to carry on as if it were an ordinary item. */
    public ActionResult useOnCar(CarEntity car, PlayerEntity player, Hand hand, ItemStack stack) {
        World world = car.getWorld();
        boolean client = world.isClient;
        switch (kind) {
            case SCANNER -> {
                if (client && openScanner != null) {
                    openScanner.accept(car);
                }
                if (!client) {
                    world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), SoundCategory.PLAYERS, 0.5f, 1.6f);
                }
            }
            case KEY_FOB -> {
                if (!client) {
                    if (car.getOwner() == null) {
                        car.setOwner(player.getUuid());
                    }
                    if (!car.getOwner().equals(player.getUuid())) {
                        player.sendMessage(Text.literal("This isn't your car"), true);
                    } else if (car.getUuid().equals(Data.uuid(stack, "Car"))) {
                        car.toggleLock(player);
                    } else {
                        Data.putUuid(stack, "Car", car.getUuid());
                        Data.putString(stack, "CarName", Text.Serialization.toJsonString(car.modelText(), world.getRegistryManager()));
                        player.sendMessage(Text.literal("Key paired with your ").append(car.modelText()), true);
                        car.flashLights(12);
                        world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.PLAYERS, 0.6f, 1.8f);
                    }
                }
            }
            case SPRAY_GUN -> {
                if (!car.getCarType().isPaintable()) {
                    say(player, client, "This one can't be repainted");
                } else if (player.isSneaking()) {
                    if (!client) {
                        setColor(stack, car.getColor());
                    }
                    say(player, client, "Copied " + Palette.NAMES[car.getColor()]);
                } else if (!car.allows(player)) {
                    say(player, client, "This car is locked");
                } else if (car.getColor() == color(stack)) {
                    say(player, client, "It's already " + Palette.NAMES[color(stack)]);
                } else if (world instanceof ServerWorld sw) {
                    int c = color(stack), rgb = Palette.rgb(c);
                    car.setColor(c);
                    float[] ext = car.getCarType().extent();
                    double r = Math.toRadians(car.getYaw());
                    DustParticleEffect dust = new DustParticleEffect(new Vector3f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f), 1.6f);
                    for (int i = 0; i < 48; i++) {
                        double s = (i & 1) == 0 ? 1 : -1, z = ext[1] + (ext[2] - ext[1]) * (i / 48.0), x = s * (ext[0] + 0.15);
                        sw.spawnParticles(dust, car.getX() + x * Math.cos(r) - z * Math.sin(r), car.getY() + 0.5 + world.random.nextDouble() * 0.8,
                                car.getZ() + x * Math.sin(r) + z * Math.cos(r), 2, 0.08, 0.15, 0.08, 0);
                    }
                    world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 0.35f, 1.9f);
                    say(player, false, "Resprayed in " + Palette.NAMES[c]);
                    stack.damage(1, player, hand == Hand.MAIN_HAND ? net.minecraft.entity.EquipmentSlot.MAINHAND : net.minecraft.entity.EquipmentSlot.OFFHAND);
                }
            }
            case RIM_WRENCH -> {
                if (car.getCarType().isBoat() || car.getCarType().straddle() || car.getCarType().isMesh() || car.getCarType().isBike()) {
                    say(player, client, "These wheels can't be swapped");
                } else if (!car.allows(player)) {
                    say(player, client, "This car is locked");
                } else if (!client) {
                    int count = CarSpec.WHEEL_NAMES.length + 1, w = Math.floorMod(CarSpec.wheel(car.getSpec()) + 1 + (player.isSneaking() ? -1 : 1), count) - 1;
                    car.setSpec(CarSpec.withWheel(car.getSpec(), w));
                    say(player, false, "Wheels: " + (w < 0 ? "Factory" : CarSpec.WHEEL_NAMES[w]));
                    world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.ITEM_SPYGLASS_USE, SoundCategory.PLAYERS, 0.8f, 0.7f);
                    world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.PLAYERS, 0.9f, 1.2f);
                }
            }
            default -> {
                return null;                                        // the catalogue and radar gun don't touch the car
            }
        }
        return ActionResult.success(client);
    }

    private static void say(PlayerEntity player, boolean client, String text) {
        if (!client) {
            player.sendMessage(Text.literal(text), true);
        }
    }

    // ------------------------------------------------------------------ tooltip

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType tip) {
        if (kind == Kind.SPRAY_GUN) {
            tooltip.add(Text.literal("Loaded with " + Palette.NAMES[color(stack)]).styled(s -> s.withColor(Palette.rgb(color(stack)) | 0x303030)));
        }
        if (kind == Kind.KEY_FOB && Data.has(stack, "CarName")) {
            Text car = Text.Serialization.fromLenientJson(Data.of(stack).getString("CarName"), context.getRegistryLookup());
            if (car != null) {
                tooltip.add(Text.literal("Paired with ").append(car).formatted(Formatting.AQUA));
            }
        }
        for (String line : kind.help) {
            tooltip.add(Text.literal(line).formatted(Formatting.GRAY));
        }
    }
}
