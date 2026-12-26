package com.motorworks;

import com.motorworks.mc.Net;
import com.motorworks.mc.Ids;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * The Motorworks dealership, used by the computer-mod apps (Devices Mod laptop, MineDevice phone): pick a model,
 * year and colour, pay in emeralds, and the car is delivered next to you a few seconds later.
 */
public final class Dealer {
    public static final Identifier ORDER_PACKET = Ids.of("order_car");
    private static final int DELIVERY_TICKS = 100;

    private record Pending(UUID player, CarType type, int color, int spec, int due) {
    }

    private static final List<Pending> PENDING = new ArrayList<>();
    private static int now;

    private Dealer() {
    }

    /** The models you can order, in showroom order. */
    public static List<CarType> catalogue() {
        List<CarType> out = new ArrayList<>();
        for (CarType t : CarType.values()) {
            if (t.brand != CarType.Brand.NONE && t.item != null) {
                out.add(t);
            }
        }
        return out;
    }

    /** One particular version of a model: which car type, and its model year. */
    public record Version(CarType type, int era) {
    }

    /** A model line ("Halden Larkspur") with every version of it that was made, oldest first. */
    public record Line(CarType.Brand brand, String key, List<Version> versions) {
    }

    private static List<Line> lines;

    /** The catalogue sorted into model lines, for picking a model and then a year. */
    public static List<Line> lines() {
        if (lines == null) {
            java.util.Map<String, Line> out = new java.util.LinkedHashMap<>();
            for (CarType t : catalogue()) {
                String key = t.design != null ? t.design.fullName() : t.id;
                Line line = out.computeIfAbsent(key, k -> new Line(t.brand, k, new ArrayList<>()));
                for (int era : eras(t)) {
                    line.versions().add(new Version(t, era));
                }
            }
            lines = List.copyOf(out.values());
        }
        return lines;
    }

    /** The model years a car comes in (CarSpec eras). */
    public static int[] eras(CarType type) {
        return type.onlyEra >= 0 ? new int[]{type.onlyEra} : type.modernOnly ? new int[]{CarSpec.MODERN} : CarSpec.ORDER.clone();
    }

    /** Price in emeralds: quicker and newer cars cost more. */
    public static int price(CarType type, int era) {
        if (type.design != null) {
            return type.design.price();
        }
        int age = new int[]{1, 2, 3, 0}[era];          // 70s cars are the cheapest
        return (int) Math.round(type.maxSpeed * 12) + age * 4 + (type.electric ? 6 : 0);
    }

    public static void register() {
        Net.onServer(ORDER_PACKET, (server, player, buf) -> {
            String id = buf.readUtf(64);
            int era = buf.readVarInt();
            int color = buf.readVarInt();
            server.execute(() -> order(player, id, era, color));
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(Dealer::tick);
    }

    private static void order(ServerPlayer player, String id, int era, int color) {
        CarType type = null;
        for (CarType t : catalogue()) {
            if (t.id.equals(id)) {
                type = t;
            }
        }
        if (type == null || color < 0 || color >= Palette.NAMES.length) {
            return;
        }
        boolean ok = false;
        for (int e : eras(type)) {
            ok |= e == era;
        }
        if (!ok) {
            return;
        }
        int cost = price(type, era);
        if (!player.getAbilities().instabuild) {
            Inventory inv = player.getInventory();
            if (inv.countItem(Items.EMERALD) < cost) {
                player.sendSystemMessage(Component.literal("You need " + cost + " emeralds for that car (you have " + inv.countItem(Items.EMERALD) + ")")
                        .withStyle(ChatFormatting.RED));
                return;
            }
            int left = cost;
            for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
                ItemStack st = inv.getItem(i);
                if (st.is(Items.EMERALD)) {
                    int take = Math.min(left, st.getCount());
                    st.shrink(take);
                    left -= take;
                }
            }
        }
        int spec = CarSpec.withEra(CarSpec.DEFAULT, era);
        PENDING.add(new Pending(player.getUUID(), type, color, spec, now + DELIVERY_TICKS));
        player.sendSystemMessage(Component.literal("Order placed: " + type.year(era) + " ").append(Component.translatable("item.motorworks." + type.id))
                .append(Component.literal(" (" + Palette.NAMES[color] + "). It'll be delivered to you in a few seconds!")).withStyle(ChatFormatting.GREEN));
    }

    private static void tick(MinecraftServer server) {
        now++;
        for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
            Pending p = it.next();
            if (now < p.due) {
                continue;
            }
            it.remove();
            ServerPlayer player = server.getPlayerList().getPlayer(p.player);
            if (player == null) {
                continue;            // logged off: the car waits for nobody (emeralds were spent on delivery)
            }
            deliver(player, p);
        }
    }

    private static void deliver(ServerPlayer player, Pending p) {
        ServerLevel world = player.level();
        CarEntity car = p.type.entityType.create(world, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
        Component name = Component.literal(p.type.year(CarSpec.era(p.spec)) + " ").append(Component.translatable("item.motorworks." + p.type.id));
        if (car != null) {
            car.setColor(p.color);
            car.setSpec(p.spec);
            car.setOwner(player.getUUID());
            // try spots in front of the player, then around them
            Vec3 look = player.getLookAngle().multiply(1, 0, 1);
            if (look.lengthSqr() < 1e-4) {
                look = new Vec3(0, 0, 1);
            }
            look = look.normalize();
            for (int attempt = 0; attempt < 16; attempt++) {
                double ang = attempt * Math.PI / 8;
                double dist = 4.5 + (attempt / 8) * 2.5;
                Vec3 dir = new Vec3(look.x * Math.cos(ang) - look.z * Math.sin(ang), 0, look.x * Math.sin(ang) + look.z * Math.cos(ang));
                BlockPos col = BlockPos.containing(player.getX() + dir.x * dist, player.getY(), player.getZ() + dir.z * dist);
                for (int dy = 2; dy >= -3; dy--) {
                    BlockPos at = col.above(dy);
                    if (world.getBlockState(at.below()).isRedstoneConductor(world, at.below()) && world.getBlockState(at).getCollisionShape(world, at).isEmpty()) {
                        car.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, player.getYRot(), 0f);
                        if (world.noCollision(car, car.getBoundingBox())) {
                            world.addFreshEntity(car);
                            world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.2f);
                            world.sendParticles(ParticleTypes.HAPPY_VILLAGER, car.getX(), car.getY() + 1, car.getZ(), 24, 1.2, 0.6, 1.6, 0.1);
                            player.sendSystemMessage(Component.literal("Your ").append(name).append(Component.literal(" has been delivered!")).withStyle(ChatFormatting.GREEN));
                            return;
                        }
                    }
                }
            }
        }
        // nowhere to park it: hand over the keys instead
        ItemStack item = CarItem.create(p.type, p.color, p.spec);
        if (!player.getInventory().add(item)) {
            player.drop(item, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        player.sendSystemMessage(Component.literal("No room to park, so your ").append(name).append(Component.literal(" is in your inventory.")).withStyle(ChatFormatting.GREEN));
    }
}
