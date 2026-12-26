package com.motorworks.fuel;

import com.motorworks.mc.Data;
import com.motorworks.Motorworks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Connects Gas Pumps to Fuel Tanks. Click a tank, then a pump (or the other way round) to lay a fuel line; do it again
 * to remove that line. Sneak-click a pump to remove all of its lines. The lines aren't blocks: you only see them, as
 * glowing lines between the pumps and tanks, while you hold this tool.
 */
public class FuelLineToolItem extends Item {
    public FuelLineToolItem(Properties settings) {
        super(settings);
    }

    /** The tank or pump clicked first (null if none), as {pos, isTank}. */
    public static Object[] selection(ItemStack stack) {
        CompoundTag nbt = Data.of(stack);
        if (nbt == null || !nbt.contains("FromPos")) {
            return null;
        }
        return new Object[]{BlockPos.of(nbt.getLongOr("FromPos", 0L)), nbt.getBooleanOr("FromTank", false)};
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level world = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = world.getBlockState(pos);
        Player player = ctx.getPlayer();
        ItemStack stack = ctx.getItemInHand();
        boolean tank = state.is(Motorworks.FUEL_TANK_BLOCK), pump = state.getBlock() instanceof GasPumpBlock;
        if (!tank && !pump) {
            if (selection(stack) != null) {
                clear(stack);
                message(player, "Selection cleared");
            }
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockPos here = tank ? FuelTankBlock.master(pos, state) : GasPumpBlock.lower(pos, state);
        if (pump && player != null && player.isShiftKeyDown() && world.getBlockEntity(here) instanceof GasPumpBlockEntity p) {
            p.clearLinks();
            clear(stack);
            message(player, "All fuel lines removed from this pump");
            return InteractionResult.SUCCESS;
        }
        Object[] from = selection(stack);
        if (from == null || (Boolean) from[1] == tank) {
            Data.putLong(stack, "FromPos", here.asLong());
            Data.putBoolean(stack, "FromTank", tank);
            message(player, tank ? "Fuel tank selected: now click a gas pump" : "Gas pump selected: now click a fuel tank");
            world.playSound(null, here, com.motorworks.mc.Sounds.CHAIN_PLACE, SoundSource.PLAYERS, 0.6f, 1.4f);
            return InteractionResult.SUCCESS;
        }
        BlockPos tankPos = tank ? here : (BlockPos) from[0];
        BlockPos pumpPos = pump ? here : (BlockPos) from[0];
        clear(stack);
        if (world.getBlockEntity(pumpPos) instanceof GasPumpBlockEntity p && world.getBlockEntity(tankPos) instanceof FuelTankBlockEntity) {
            message(player, p.toggleLink(tankPos));
            world.playSound(null, here, com.motorworks.mc.Sounds.CHAIN_PLACE, SoundSource.PLAYERS, 0.8f, 1.0f);
        } else {
            message(player, "That pump or tank isn't there any more");
        }
        return InteractionResult.SUCCESS;
    }

    private static void clear(ItemStack stack) {
        Data.remove(stack, "FromPos");
    }

    private static void message(Player player, String text) {
        if (player != null) {
            player.sendOverlayMessage(Component.literal(text));
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return selection(stack) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        tooltip.accept(Component.literal("Click a fuel tank, then a gas pump, to connect them").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Again to disconnect; sneak-click a pump to clear it").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.literal("Shows every fuel line while held").withStyle(ChatFormatting.DARK_GRAY));
    }
}
