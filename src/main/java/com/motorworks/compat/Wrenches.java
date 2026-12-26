package com.motorworks.compat;

import com.motorworks.mc.Ids;
import com.motorworks.Motorworks;
import com.motorworks.block.TallBlock;
import com.motorworks.fuel.FuelTankBlock;
import com.motorworks.fuel.GasPumpBlock;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Any mod's wrench turns our blocks round, and (sneaking) takes them down in one go. */
public final class Wrenches {
    private static final TagKey<Item> WRENCHES = TagKey.of(RegistryKeys.ITEM, Ids.of("motorworks", "wrenches"));

    private Wrenches() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            ItemStack held = player.getStackInHand(hand);
            if (held.isEmpty() || !held.isIn(WRENCHES) || player.isSpectator() || !player.canModifyBlocks()) {
                return ActionResult.PASS;
            }
            BlockPos pos = hit.getBlockPos();
            BlockState state = world.getBlockState(pos);
            Block block = state.getBlock();
            if (!Registries.BLOCK.getId(block).getNamespace().equals(Motorworks.MOD_ID)) {
                return ActionResult.PASS;
            }
            boolean apart = player.isSneaking();
            boolean fixed = block instanceof TallBlock || block instanceof GasPumpBlock || block instanceof FuelTankBlock;
            boolean turns = !fixed && (state.contains(Properties.HORIZONTAL_FACING) || state.contains(Properties.HORIZONTAL_AXIS));
            if (!apart && !turns) {
                return ActionResult.PASS;
            }
            if (world instanceof ServerWorld sw && player instanceof ServerPlayerEntity sp) {
                if (!com.motorworks.Smash.mayBreak(sw, sp, pos, state)) {
                    return ActionResult.FAIL;
                }
                if (apart) {
                    sp.interactionManager.tryBreakBlock(pos);
                } else {
                    world.setBlockState(pos, state.rotate(BlockRotation.CLOCKWISE_90));
                }
                world.playSound(null, pos, com.motorworks.ModSounds.RATCHET, net.minecraft.sound.SoundCategory.BLOCKS, 0.5f, 1.2f);
            }
            return ActionResult.success(world.isClient);
        });
    }
}
