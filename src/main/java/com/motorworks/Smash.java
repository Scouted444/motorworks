package com.motorworks;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;

/**
 * Server side of driving through breakable blocks. It counts as the driver breaking them, and is announced the same way,
 * so land-claim and protection mods (and spawn protection) stop it wherever they'd stop them by hand.
 */
public final class Smash {
    private Smash() {
    }

    static void blocks(ServerPlayer player, List<BlockPos> list) {
        ServerLevel world = player.level();
        boolean allowed = player.getVehicle() instanceof CarEntity car && car.getControllingPassenger() == player
                && MotorRules.on(world, MotorRules.CAR_SMASH);
        for (BlockPos pos : list) {
            BlockState state = world.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            if (!allowed || !(state.is(CarEntity.SMASHABLE) || state.is(CarEntity.FLIMSY)) || pos.distToCenterSqr(player.position()) > 12 * 12 || !mayBreak(world, player, pos, state)) {
                player.connection.send(new ClientboundBlockUpdatePacket(world, pos));     // no it didn't: put it back
                continue;
            }
            BlockEntity be = world.getBlockEntity(pos);
            world.destroyBlock(pos, true, player);
            PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(world, player, pos, state, be);
        }
    }

    /** Whether this player could break the block by hand here, asking the same questions the game (and claim mods) ask. */
    public static boolean mayBreak(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState state) {
        if (!world.mayInteract(player, pos) || player.isSpectator() || !player.mayBuild()) {
            return false;
        }
        BlockEntity be = world.getBlockEntity(pos);
        if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(world, player, pos, state, be)) {
            PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(world, player, pos, state, be);
            return false;
        }
        return true;
    }
}
