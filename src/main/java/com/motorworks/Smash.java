package com.motorworks;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/**
 * Server side of driving through breakable blocks. It counts as the driver breaking them, and is announced the same way,
 * so land-claim and protection mods (and spawn protection) stop it wherever they'd stop them by hand.
 */
public final class Smash {
    private Smash() {
    }

    static void blocks(ServerPlayerEntity player, List<BlockPos> list) {
        ServerWorld world = player.getServerWorld();
        boolean allowed = player.getVehicle() instanceof CarEntity car && car.getControllingPassenger() == player
                && world.getGameRules().getBoolean(MotorRules.CAR_SMASH);
        for (BlockPos pos : list) {
            BlockState state = world.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            if (!allowed || !(state.isIn(CarEntity.SMASHABLE) || state.isIn(CarEntity.FLIMSY)) || pos.getSquaredDistance(player.getPos()) > 12 * 12 || !mayBreak(world, player, pos, state)) {
                player.networkHandler.sendPacket(new BlockUpdateS2CPacket(world, pos));     // no it didn't: put it back
                continue;
            }
            BlockEntity be = world.getBlockEntity(pos);
            world.breakBlock(pos, true, player);
            PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(world, player, pos, state, be);
        }
    }

    /** Whether this player could break the block by hand here, asking the same questions the game (and claim mods) ask. */
    public static boolean mayBreak(ServerWorld world, ServerPlayerEntity player, BlockPos pos, BlockState state) {
        if (!world.canPlayerModifyAt(player, pos) || player.isSpectator() || !player.canModifyBlocks()) {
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
