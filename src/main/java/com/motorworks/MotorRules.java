package com.motorworks;

import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameRules;

/** Game rules for servers and worlds that want cars gentler, or simpler. */
public final class MotorRules {
    /** Server to client: whether cars may smash through breakable blocks here. */
    public static final Identifier RULES_PACKET = new Identifier(Motorworks.MOD_ID, "rules");

    /** Crashes wear cars down until they need repairing. */
    public static final GameRules.Key<GameRules.BooleanRule> CAR_DAMAGE = GameRuleRegistry.register("carDamage",
            GameRules.Category.PLAYER, GameRuleFactory.createBooleanRule(true));
    /** Cars burn fuel. */
    public static final GameRules.Key<GameRules.BooleanRule> CAR_FUEL = GameRuleRegistry.register("carsUseFuel",
            GameRules.Category.PLAYER, GameRuleFactory.createBooleanRule(true));
    /** Fast cars go through leaves, glass, cones and other things in the motorworks:smashable tag. */
    public static final GameRules.Key<GameRules.BooleanRule> CAR_SMASH = GameRuleRegistry.register("carsSmashBlocks",
            GameRules.Category.PLAYER, GameRuleFactory.createBooleanRule(true, (server, rule) -> tellEveryone(server)));

    private MotorRules() {
    }

    public static void init() {
    }

    public static void tell(ServerPlayerEntity player) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(player.getServer().getGameRules().getBoolean(CAR_SMASH));
        ServerPlayNetworking.send(player, RULES_PACKET, buf);
    }

    private static void tellEveryone(MinecraftServer server) {
        server.getPlayerManager().getPlayerList().forEach(MotorRules::tell);
    }
}
