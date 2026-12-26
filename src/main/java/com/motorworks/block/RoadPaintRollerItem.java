package com.motorworks.block;

import com.motorworks.mc.Data;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Paints lines, arrows and crossings on asphalt, pointing the way you're looking. */
public class RoadPaintRollerItem extends Item {
    public RoadPaintRollerItem(Properties settings) {
        super(settings);
    }

    private static int marking(ItemStack stack) {
        return !Data.has(stack, "Marking") ? 1 : Math.floorMod(Data.of(stack).getIntOr("Marking", 0), AsphaltBlock.NAMES.length);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        int n = AsphaltBlock.NAMES.length - 1, next = Math.floorMod(marking(stack) - 1 + (user.isShiftKeyDown() ? -1 : 1), n) + 1;
        Data.putInt(stack, "Marking", next);
        if (!world.isClientSide()) {
            user.sendOverlayMessage(Component.literal("Painting: " + AsphaltBlock.NAMES[next]));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level world = ctx.getLevel();
        BlockState state = world.getBlockState(ctx.getClickedPos());
        Player player = ctx.getPlayer();
        if (!(state.getBlock() instanceof AsphaltBlock) || player == null || !player.mayBuild()) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {                                  // copy what's there
            if (state.getValue(AsphaltBlock.MARKING) > 0) {
                Data.putInt(ctx.getItemInHand(), "Marking", state.getValue(AsphaltBlock.MARKING));
                if (!world.isClientSide()) {
                    player.sendOverlayMessage(Component.literal("Copied: " + AsphaltBlock.NAMES[state.getValue(AsphaltBlock.MARKING)]));
                }
            }
            return InteractionResult.SUCCESS;
        }
        int m = marking(ctx.getItemInHand());
        Direction way = ctx.getHorizontalDirection();
        boolean same = state.getValue(AsphaltBlock.MARKING) == m && state.getValue(AsphaltBlock.FACING) == way;    // the same again scrubs it off
        if (!world.isClientSide()) {
            world.setBlock(ctx.getClickedPos(), same ? state.getBlock().defaultBlockState() : state.setValue(AsphaltBlock.MARKING, m).setValue(AsphaltBlock.FACING, way), Block.UPDATE_CLIENTS);
            world.playSound(null, ctx.getClickedPos(), SoundEvents.DYE_USE, SoundSource.BLOCKS, 0.8f, same ? 0.7f : 1.1f);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        tooltip.accept(Component.literal(AsphaltBlock.NAMES[marking(stack)]).withStyle(ChatFormatting.GOLD));
        tooltip.accept(Component.literal("Right-click asphalt to paint it, and again to clean it").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Right-click the air for the next marking (sneak: previous)").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Sneak + right-click asphalt to copy its marking").withStyle(ChatFormatting.GRAY));
    }
}
