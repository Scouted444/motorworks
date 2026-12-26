package com.motorworks.block;

import net.minecraft.item.tooltip.TooltipType;
import com.motorworks.mc.Data;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.List;

/** Paints lines, arrows and crossings on asphalt, pointing the way you're looking. */
public class RoadPaintRollerItem extends Item {
    public RoadPaintRollerItem(Settings settings) {
        super(settings);
    }

    private static int marking(ItemStack stack) {
        return !Data.has(stack, "Marking") ? 1 : Math.floorMod(Data.of(stack).getInt("Marking", 0), AsphaltBlock.NAMES.length);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        int n = AsphaltBlock.NAMES.length - 1, next = Math.floorMod(marking(stack) - 1 + (user.isSneaking() ? -1 : 1), n) + 1;
        Data.putInt(stack, "Marking", next);
        if (!world.isClient()) {
            user.sendMessage(Text.literal("Painting: " + AsphaltBlock.NAMES[next]), true);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext ctx) {
        World world = ctx.getWorld();
        BlockState state = world.getBlockState(ctx.getBlockPos());
        PlayerEntity player = ctx.getPlayer();
        if (!(state.getBlock() instanceof AsphaltBlock) || player == null || !player.canModifyBlocks()) {
            return ActionResult.PASS;
        }
        if (player.isSneaking()) {                                  // copy what's there
            if (state.get(AsphaltBlock.MARKING) > 0) {
                Data.putInt(ctx.getStack(), "Marking", state.get(AsphaltBlock.MARKING));
                if (!world.isClient()) {
                    player.sendMessage(Text.literal("Copied: " + AsphaltBlock.NAMES[state.get(AsphaltBlock.MARKING)]), true);
                }
            }
            return ActionResult.SUCCESS;
        }
        int m = marking(ctx.getStack());
        Direction way = ctx.getHorizontalPlayerFacing();
        boolean same = state.get(AsphaltBlock.MARKING) == m && state.get(AsphaltBlock.FACING) == way;    // the same again scrubs it off
        if (!world.isClient()) {
            world.setBlockState(ctx.getBlockPos(), same ? state.getBlock().getDefaultState() : state.with(AsphaltBlock.MARKING, m).with(AsphaltBlock.FACING, way), Block.NOTIFY_LISTENERS);
            world.playSound(null, ctx.getBlockPos(), SoundEvents.ITEM_DYE_USE, SoundCategory.BLOCKS, 0.8f, same ? 0.7f : 1.1f);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent shown, java.util.function.Consumer<Text> tooltip, TooltipType tip) {
        tooltip.accept(Text.literal(AsphaltBlock.NAMES[marking(stack)]).formatted(Formatting.GOLD));
        tooltip.accept(Text.literal("Right-click asphalt to paint it, and again to clean it").formatted(Formatting.GRAY));
        tooltip.accept(Text.literal("Right-click the air for the next marking (sneak: previous)").formatted(Formatting.GRAY));
        tooltip.accept(Text.literal("Sneak + right-click asphalt to copy its marking").formatted(Formatting.GRAY));
    }
}
