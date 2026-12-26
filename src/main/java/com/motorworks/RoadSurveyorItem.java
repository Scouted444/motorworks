package com.motorworks;

import com.motorworks.mc.Data;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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

/**
 * Road Surveyor: marks roads for car navigation.
 *
 * Right-click the road surface to drop a point; each new point links to the previous one, so you walk along a road
 * clicking every so often. Clicking near an existing point (3 blocks) joins onto it, which is how roads meet at
 * junctions. Sneak + right-click a point to delete it; sneak + right-click the air to finish the current road.
 * While you hold it, the road map is drawn in the world.
 */
public class RoadSurveyorItem extends Item {
    private static final double SNAP = 3.0;

    public RoadSurveyorItem(Properties settings) {
        super(settings);
    }

    /** The point the current road continues from (client reads it to highlight it), or 0. */
    public static int current(ItemStack stack) {
        CompoundTag nbt = Data.of(stack);
        return nbt != null ? nbt.getIntOr("Current", 0) : 0;
    }

    private static void setCurrent(ItemStack stack, int id) {
        Data.putInt(stack, "Current", id);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel world) || context.getPlayer() == null) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        RoadNetwork net = RoadNetwork.get(world);
        BlockPos pos = context.getClickedPos().above();       // the point sits on top of the clicked block
        int near = net.nearest(pos, SNAP);

        if (player.isShiftKeyDown()) {
            if (near != 0) {
                net.remove(near);
                if (current(stack) == near) {
                    setCurrent(stack, 0);
                }
                player.sendOverlayMessage(Component.literal("Road point removed").withStyle(ChatFormatting.YELLOW));
                world.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.PLAYERS, 0.8f, 1.0f);
                net.syncAll(world);
            } else {
                setCurrent(stack, 0);
                player.sendOverlayMessage(Component.literal("Road finished"));
            }
            return InteractionResult.CONSUME;
        }

        int id = near != 0 ? near : net.add(pos);
        int from = current(stack);
        if (from != 0 && from != id && net.nodes.containsKey(from)) {
            net.link(from, id);
        }
        setCurrent(stack, id);
        player.sendOverlayMessage(Component.literal((near != 0 ? "Joined road point" : "Road point placed")
                + " \u00b7 " + net.nodes.size() + " points, " + net.edges.size() + " links").withStyle(ChatFormatting.GREEN));
        world.playSound(null, pos, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.6f, 1.2f);
        net.syncAll(world);
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!world.isClientSide()) {
                setCurrent(stack, 0);
                player.sendOverlayMessage(Component.literal("Road finished"));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        tooltip.accept(Component.literal("Right-click along a road to map it for car navigation").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Click near a point to join roads at a junction").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Sneak + right-click a point to delete it, or the air to finish").withStyle(ChatFormatting.DARK_GRAY));
    }
}
