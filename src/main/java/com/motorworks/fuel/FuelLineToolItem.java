package com.motorworks.fuel;

import net.minecraft.item.tooltip.TooltipType;
import com.motorworks.mc.Data;
import com.motorworks.Motorworks;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * Connects Gas Pumps to Fuel Tanks. Click a tank, then a pump (or the other way round) to lay a fuel line; do it again
 * to remove that line. Sneak-click a pump to remove all of its lines. The lines aren't blocks: you only see them, as
 * glowing lines between the pumps and tanks, while you hold this tool.
 */
public class FuelLineToolItem extends Item {
    public FuelLineToolItem(Settings settings) {
        super(settings);
    }

    /** The tank or pump clicked first (null if none), as {pos, isTank}. */
    public static Object[] selection(ItemStack stack) {
        NbtCompound nbt = Data.of(stack);
        if (nbt == null || !nbt.contains("FromPos")) {
            return null;
        }
        return new Object[]{BlockPos.fromLong(nbt.getLong("FromPos", 0L)), nbt.getBoolean("FromTank", false)};
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext ctx) {
        World world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();
        BlockState state = world.getBlockState(pos);
        PlayerEntity player = ctx.getPlayer();
        ItemStack stack = ctx.getStack();
        boolean tank = state.isOf(Motorworks.FUEL_TANK_BLOCK), pump = state.getBlock() instanceof GasPumpBlock;
        if (!tank && !pump) {
            if (selection(stack) != null) {
                clear(stack);
                message(player, "Selection cleared");
            }
            return ActionResult.PASS;
        }
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        BlockPos here = tank ? FuelTankBlock.master(pos, state) : GasPumpBlock.lower(pos, state);
        if (pump && player != null && player.isSneaking() && world.getBlockEntity(here) instanceof GasPumpBlockEntity p) {
            p.clearLinks();
            clear(stack);
            message(player, "All fuel lines removed from this pump");
            return ActionResult.SUCCESS;
        }
        Object[] from = selection(stack);
        if (from == null || (Boolean) from[1] == tank) {
            Data.putLong(stack, "FromPos", here.asLong());
            Data.putBoolean(stack, "FromTank", tank);
            message(player, tank ? "Fuel tank selected: now click a gas pump" : "Gas pump selected: now click a fuel tank");
            world.playSound(null, here, SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.PLAYERS, 0.6f, 1.4f);
            return ActionResult.SUCCESS;
        }
        BlockPos tankPos = tank ? here : (BlockPos) from[0];
        BlockPos pumpPos = pump ? here : (BlockPos) from[0];
        clear(stack);
        if (world.getBlockEntity(pumpPos) instanceof GasPumpBlockEntity p && world.getBlockEntity(tankPos) instanceof FuelTankBlockEntity) {
            message(player, p.toggleLink(tankPos));
            world.playSound(null, here, SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.PLAYERS, 0.8f, 1.0f);
        } else {
            message(player, "That pump or tank isn't there any more");
        }
        return ActionResult.SUCCESS;
    }

    private static void clear(ItemStack stack) {
        Data.remove(stack, "FromPos");
    }

    private static void message(PlayerEntity player, String text) {
        if (player != null) {
            player.sendMessage(Text.literal(text), true);
        }
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return selection(stack) != null;
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent shown, java.util.function.Consumer<Text> tooltip, TooltipType tip) {
        tooltip.accept(Text.literal("Click a fuel tank, then a gas pump, to connect them").formatted(Formatting.GRAY));
        tooltip.accept(Text.literal("Again to disconnect; sneak-click a pump to clear it").formatted(Formatting.DARK_GRAY));
        tooltip.accept(Text.literal("Shows every fuel line while held").formatted(Formatting.DARK_GRAY));
    }
}
