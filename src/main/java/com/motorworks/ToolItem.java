package com.motorworks;

import com.motorworks.mc.Data;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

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
    public static Consumer<InteractionHand> openPalette;
    public static Consumer<CarEntity> openScanner;

    private static final double FOB_RANGE = 128;

    public final Kind kind;

    public ToolItem(Kind kind) {
        super(kind.uses > 0 ? com.motorworks.mc.Reg.item(com.motorworks.mc.Ids.of(kind.id)).durability(kind.uses) : com.motorworks.mc.Reg.item(com.motorworks.mc.Ids.of(kind.id)).stacksTo(1));
        this.kind = kind;
    }

    // ------------------------------------------------------------------ spray gun colour

    public static int color(ItemStack stack) {
        CompoundTag n = Data.of(stack);
        return n != null && n.contains("Color") ? Palette.clamp(n.getIntOr("Color", 0)) : 14;
    }

    public static void setColor(ItemStack stack, int color) {
        Data.putInt(stack, "Color", Palette.clamp(color));
    }

    // ------------------------------------------------------------------ in the air

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        switch (kind) {
            case CATALOGUE -> {
                if (world.isClientSide() && openCatalogue != null) {
                    openCatalogue.run();
                }
            }
            case SPRAY_GUN -> {
                if (world.isClientSide() && openPalette != null) {
                    openPalette.accept(hand);
                }
            }
            case RADAR_GUN -> {
                if (world.isClientSide() && radarTrigger != null) {
                    radarTrigger.run();
                }
                return InteractionResult.CONSUME;
            }
            case KEY_FOB -> {
                if (user instanceof ServerPlayer sp) {
                    fob(sp, stack);
                }
                user.getCooldowns().addCooldown(user.getItemInHand(hand), 10);
            }
            default -> {
                if (!world.isClientSide()) {
                    user.sendOverlayMessage(Component.literal("Use it on a car"));
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Points the fob at the paired car, or failing that the nearest car you own. */
    private void fob(ServerPlayer player, ItemStack stack) {
        ServerLevel world = player.level();
        CarEntity car = null;
        java.util.UUID id = Data.uuid(stack, "Car");
        boolean paired = id != null;
        if (paired && world.getEntity(id) instanceof CarEntity c && !c.isRemoved()) {
            car = c;
        }
        if (car == null && !paired) {
            double best = FOB_RANGE * FOB_RANGE;
            for (CarEntity c : world.getEntitiesOfClass(CarEntity.class, player.getBoundingBox().inflate(FOB_RANGE), c -> player.getUUID().equals(c.getOwner()))) {
                if (c.distanceToSqr(player) < best) {
                    best = c.distanceToSqr(player);
                    car = c;
                }
            }
        }
        if (car == null || car.distanceToSqr(player) > FOB_RANGE * FOB_RANGE) {
            player.sendOverlayMessage(Component.literal(paired ? "No signal: your car is out of range" : "None of your cars are in range"));
            world.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.3f, 0.7f);
            return;
        }
        world.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.3f, 1.8f);
        if (!player.isShiftKeyDown()) {
            car.toggleLock(player);
            return;
        }
        car.flashLights(60);
        car.level().playSound(null, car.getX(), car.getY(), car.getZ(), ModSounds.HORN, SoundSource.NEUTRAL, 3f, 1.7f);
        for (int i = 0; i < 40; i++) {                              // a column of sparks to walk towards
            world.sendParticles(player, ParticleTypes.END_ROD, true, true, car.getX(), car.getY() + 2 + i * 0.5, car.getZ(), 2, 0.05, 0.1, 0.05, 0.0);
        }
        double dx = car.getX() - player.getX(), dz = car.getZ() - player.getZ();
        float bearing = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - player.getYRot());
        String way = Math.abs(bearing) < 30 ? "straight ahead" : Math.abs(bearing) > 150 ? "behind you"
                : (Math.abs(bearing) < 60 ? "ahead to the " : Math.abs(bearing) > 120 ? "behind to the " : "to the ") + (bearing > 0 ? "right" : "left");
        player.sendOverlayMessage(Component.literal("Your car is " + Math.round(Math.sqrt(dx * dx + dz * dz)) + " blocks away, " + way));
    }

    // ------------------------------------------------------------------ on a car

    /** Using this tool on a car: the result, or null to carry on as if it were an ordinary item. */
    public InteractionResult useOnCar(CarEntity car, Player player, InteractionHand hand, ItemStack stack) {
        Level world = car.level();
        boolean client = world.isClientSide();
        switch (kind) {
            case SCANNER -> {
                if (client && openScanner != null) {
                    openScanner.accept(car);
                }
                if (!client) {
                    world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.5f, 1.6f);
                }
            }
            case KEY_FOB -> {
                if (!client) {
                    if (car.getOwner() == null) {
                        car.setOwner(player.getUUID());
                    }
                    if (!car.getOwner().equals(player.getUUID())) {
                        player.sendOverlayMessage(Component.literal("This isn't your car"));
                    } else if (car.getUUID().equals(Data.uuid(stack, "Car"))) {
                        car.toggleLock(player);
                    } else {
                        Data.putUuid(stack, "Car", car.getUUID());
                        Data.putString(stack, "CarName", car.modelText().getString());
                        player.sendOverlayMessage(Component.literal("Key paired with your ").append(car.modelText()));
                        car.flashLights(12);
                        world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.6f, 1.8f);
                    }
                }
            }
            case SPRAY_GUN -> {
                if (!car.getCarType().isPaintable()) {
                    say(player, client, "This one can't be repainted");
                } else if (player.isShiftKeyDown()) {
                    if (!client) {
                        setColor(stack, car.getColor());
                    }
                    say(player, client, "Copied " + Palette.NAMES[car.getColor()]);
                } else if (!car.allows(player)) {
                    say(player, client, "This car is locked");
                } else if (car.getColor() == color(stack)) {
                    say(player, client, "It's already " + Palette.NAMES[color(stack)]);
                } else if (world instanceof ServerLevel sw) {
                    int c = color(stack), rgb = Palette.rgb(c);
                    car.setColor(c);
                    float[] ext = car.getCarType().extent();
                    double r = Math.toRadians(car.getYRot());
                    DustParticleOptions dust = new DustParticleOptions(rgb & 0xFFFFFF, 1.6f);
                    for (int i = 0; i < 48; i++) {
                        double s = (i & 1) == 0 ? 1 : -1, z = ext[1] + (ext[2] - ext[1]) * (i / 48.0), x = s * (ext[0] + 0.15);
                        sw.sendParticles(dust, car.getX() + x * Math.cos(r) - z * Math.sin(r), car.getY() + 0.5 + world.getRandom().nextDouble() * 0.8,
                                car.getZ() + x * Math.sin(r) + z * Math.cos(r), 2, 0.08, 0.15, 0.08, 0);
                    }
                    world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.35f, 1.9f);
                    say(player, false, "Resprayed in " + Palette.NAMES[c]);
                    stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                }
            }
            case RIM_WRENCH -> {
                if (car.getCarType().isBoat() || car.getCarType().straddle() || car.getCarType().isMesh() || car.getCarType().isBike()) {
                    say(player, client, "These wheels can't be swapped");
                } else if (!car.allows(player)) {
                    say(player, client, "This car is locked");
                } else if (!client) {
                    int count = CarSpec.WHEEL_NAMES.length + 1, w = Math.floorMod(CarSpec.wheel(car.getSpec()) + 1 + (player.isShiftKeyDown() ? -1 : 1), count) - 1;
                    car.setSpec(CarSpec.withWheel(car.getSpec(), w));
                    say(player, false, "Wheels: " + (w < 0 ? "Factory" : CarSpec.WHEEL_NAMES[w]));
                    world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 0.8f, 0.7f);
                    world.playSound(null, car.getX(), car.getY(), car.getZ(), com.motorworks.mc.Sounds.CHAIN_PLACE, SoundSource.PLAYERS, 0.9f, 1.2f);
                }
            }
            default -> {
                return null;                                        // the catalogue and radar gun don't touch the car
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void say(Player player, boolean client, String text) {
        if (!client) {
            player.sendOverlayMessage(Component.literal(text));
        }
    }

    // ------------------------------------------------------------------ tooltip

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        if (kind == Kind.SPRAY_GUN) {
            tooltip.accept(Component.literal("Loaded with " + Palette.NAMES[color(stack)]).withStyle(s -> s.withColor(Palette.rgb(color(stack)) | 0x303030)));
        }
        if (kind == Kind.KEY_FOB && Data.has(stack, "CarName")) {
            Component car = Component.literal(Data.of(stack).getStringOr("CarName", ""));
            if (car != null) {
                tooltip.accept(Component.literal("Paired with ").append(car).withStyle(ChatFormatting.AQUA));
            }
        }
        for (String line : kind.help) {
            tooltip.accept(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
    }
}
