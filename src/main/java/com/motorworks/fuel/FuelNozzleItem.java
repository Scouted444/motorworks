package com.motorworks.fuel;

import com.motorworks.mc.Data;
import com.motorworks.Motorworks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A gas pump's nozzle while someone is carrying it on its hose. It belongs to one pump; if the pump no longer thinks
 * you're holding it (you put it in a car, wandered too far, or the pump was broken) it disappears from your inventory.
 */
public class FuelNozzleItem extends Item {
    public FuelNozzleItem(Properties settings) {
        super(settings);
    }

    public static ItemStack create(BlockPos pump) {
        ItemStack stack = new ItemStack(Motorworks.FUEL_NOZZLE);
        Data.putLong(stack, "Pump", pump.asLong());
        return stack;
    }

    public static BlockPos pump(ItemStack stack) {
        CompoundTag nbt = Data.of(stack);
        return nbt != null && nbt.contains("Pump") ? BlockPos.of(nbt.getLongOr("Pump", 0L)) : null;
    }

    public static boolean belongsTo(ItemStack stack, BlockPos pump) {
        return stack.is(Motorworks.FUEL_NOZZLE) && pump.equals(pump(stack));
    }

    /** The pump this nozzle hangs from, if it's still there and still lent to this player. */
    public static GasPumpBlockEntity pumpFor(Level world, ItemStack stack, Player player) {
        BlockPos p = pump(stack);
        if (p != null && world.hasChunkAt(p) && world.getBlockEntity(p) instanceof GasPumpBlockEntity be
                && player.getUUID().equals(be.getHolder())) {
            return be;
        }
        return null;
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel world, Entity entity, net.minecraft.world.entity.EquipmentSlot slot) {
        if (world.isClientSide() || !(entity instanceof Player player)) {
            return;
        }
        GasPumpBlockEntity pump = pumpFor(world, stack, player);
        if (pump == null) {
            stack.setCount(0);
        } else if (player.getMainHandItem() != stack && player.getOffhandItem() != stack) {
            pump.putBack();                  // you stopped holding it: it springs back onto the pump
            stack.setCount(0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        tooltip.accept(Component.literal("Right-click a car to fill it up").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Right-click the pump to hang it back up").withStyle(ChatFormatting.DARK_GRAY));
    }
}
