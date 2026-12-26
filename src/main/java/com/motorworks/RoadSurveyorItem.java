package com.motorworks;

import net.minecraft.item.tooltip.TooltipType;
import com.motorworks.mc.Data;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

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

    public RoadSurveyorItem(Settings settings) {
        super(settings);
    }

    /** The point the current road continues from (client reads it to highlight it), or 0. */
    public static int current(ItemStack stack) {
        NbtCompound nbt = Data.of(stack);
        return nbt != null ? nbt.getInt("Current") : 0;
    }

    private static void setCurrent(ItemStack stack, int id) {
        Data.putInt(stack, "Current", id);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (!(context.getWorld() instanceof ServerWorld world) || context.getPlayer() == null) {
            return ActionResult.SUCCESS;
        }
        PlayerEntity player = context.getPlayer();
        ItemStack stack = context.getStack();
        RoadNetwork net = RoadNetwork.get(world);
        BlockPos pos = context.getBlockPos().up();       // the point sits on top of the clicked block
        int near = net.nearest(pos, SNAP);

        if (player.isSneaking()) {
            if (near != 0) {
                net.remove(near);
                if (current(stack) == near) {
                    setCurrent(stack, 0);
                }
                player.sendMessage(Text.literal("Road point removed").formatted(Formatting.YELLOW), true);
                world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_REMOVE_ITEM, SoundCategory.PLAYERS, 0.8f, 1.0f);
                net.syncAll(world);
            } else {
                setCurrent(stack, 0);
                player.sendMessage(Text.literal("Road finished"), true);
            }
            return ActionResult.CONSUME;
        }

        int id = near != 0 ? near : net.add(pos);
        int from = current(stack);
        if (from != 0 && from != id && net.nodes.containsKey(from)) {
            net.link(from, id);
        }
        setCurrent(stack, id);
        player.sendMessage(Text.literal((near != 0 ? "Joined road point" : "Road point placed")
                + " \u00b7 " + net.nodes.size() + " points, " + net.edges.size() + " links").formatted(Formatting.GREEN), true);
        world.playSound(null, pos, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.PLAYERS, 0.6f, 1.2f);
        net.syncAll(world);
        return ActionResult.CONSUME;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (player.isSneaking()) {
            if (!world.isClient) {
                setCurrent(stack, 0);
                player.sendMessage(Text.literal("Road finished"), true);
            }
            return TypedActionResult.success(stack, world.isClient);
        }
        return TypedActionResult.pass(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType tip) {
        tooltip.add(Text.literal("Right-click along a road to map it for car navigation").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Click near a point to join roads at a junction").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Sneak + right-click a point to delete it, or the air to finish").formatted(Formatting.DARK_GRAY));
    }
}
