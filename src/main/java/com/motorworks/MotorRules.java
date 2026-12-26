package com.motorworks;

import com.motorworks.mc.Ids;
import com.motorworks.mc.Net;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleEvents;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minecraft.world.rule.GameRule;
import net.minecraft.world.rule.GameRuleCategory;

/** Game rules for servers and worlds that want cars gentler, or simpler. */
public final class MotorRules {
    /** Server to client: whether cars may smash through breakable blocks here. */
    public static final Identifier RULES_PACKET = Ids.of("rules");

    /** Crashes wear cars down until they need repairing. */
    public static final GameRule<Boolean> CAR_DAMAGE = rule("car_damage");
    /** Cars burn fuel. */
    public static final GameRule<Boolean> CAR_FUEL = rule("cars_use_fuel");
    /** Fast cars go through leaves, glass, cones and other things in the motorworks:smashable tag. */
    public static final GameRule<Boolean> CAR_SMASH = rule("cars_smash_blocks");

    private MotorRules() {
    }

    private static GameRule<Boolean> rule(String id) {
        return GameRuleBuilder.forBoolean(true).category(GameRuleCategory.PLAYER).buildAndRegister(Ids.of(id));
    }

    public static void init() {
        GameRuleEvents.changeCallback(CAR_SMASH).register((value, server) -> tellEveryone(server));
    }

    public static boolean on(World world, GameRule<Boolean> rule) {
        MinecraftServer server = world.getServer();
        return server == null || server.getOverworld().getGameRules().getValue(rule);
    }

    public static void tell(ServerPlayerEntity player) {
        PacketByteBuf buf = Net.buf();
        buf.writeBoolean(on(player.getEntityWorld(), CAR_SMASH));
        Net.toClient(player, RULES_PACKET, buf);
    }

    private static void tellEveryone(MinecraftServer server) {
        server.getPlayerManager().getPlayerList().forEach(MotorRules::tell);
    }
}
