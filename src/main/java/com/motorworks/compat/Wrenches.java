package com.motorworks.compat;

import com.motorworks.mc.Ids;
import com.motorworks.Motorworks;
import com.motorworks.block.TallBlock;
import com.motorworks.fuel.FuelTankBlock;
import com.motorworks.fuel.GasPumpBlock;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Any mod's wrench turns our blocks round, and (sneaking) takes them down in one go. */
public final class Wrenches {
    private static final TagKey<Item> WRENCHES = TagKey.create(Registries.ITEM, Ids.of("motorworks", "wrenches"));

    private Wrenches() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            ItemStack held = player.getItemInHand(hand);
            if (held.isEmpty() || !held.is(WRENCHES) || player.isSpectator() || !player.mayBuild()) {
                return InteractionResult.PASS;
            }
            BlockPos pos = hit.getBlockPos();
            BlockState state = world.getBlockState(pos);
            Block block = state.getBlock();
            if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Motorworks.MOD_ID)) {
                return InteractionResult.PASS;
            }
            boolean apart = player.isShiftKeyDown();
            boolean fixed = block instanceof TallBlock || block instanceof GasPumpBlock || block instanceof FuelTankBlock;
            boolean turns = !fixed && (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) || state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS));
            if (!apart && !turns) {
                return InteractionResult.PASS;
            }
            if (world instanceof ServerLevel sw && player instanceof ServerPlayer sp) {
                if (!com.motorworks.Smash.mayBreak(sw, sp, pos, state)) {
                    return InteractionResult.FAIL;
                }
                if (apart) {
                    sp.gameMode.destroyBlock(pos);
                } else {
                    world.setBlockAndUpdate(pos, state.rotate(Rotation.CLOCKWISE_90));
                }
                world.playSound(null, pos, com.motorworks.ModSounds.RATCHET, net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 1.2f);
            }
            return InteractionResult.SUCCESS;
        });
    }
}
