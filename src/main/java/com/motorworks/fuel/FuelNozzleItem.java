package com.motorworks.fuel;

import net.minecraft.item.tooltip.TooltipType;
import com.motorworks.mc.Data;
import com.motorworks.Motorworks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * A gas pump's nozzle while someone is carrying it on its hose. It belongs to one pump; if the pump no longer thinks
 * you're holding it (you put it in a car, wandered too far, or the pump was broken) it disappears from your inventory.
 */
public class FuelNozzleItem extends Item {
    public FuelNozzleItem(Settings settings) {
        super(settings);
    }

    public static ItemStack create(BlockPos pump) {
        ItemStack stack = new ItemStack(Motorworks.FUEL_NOZZLE);
        Data.putLong(stack, "Pump", pump.asLong());
        return stack;
    }

    public static BlockPos pump(ItemStack stack) {
        NbtCompound nbt = Data.of(stack);
        return nbt != null && nbt.contains("Pump") ? BlockPos.fromLong(nbt.getLong("Pump", 0L)) : null;
    }

    public static boolean belongsTo(ItemStack stack, BlockPos pump) {
        return stack.isOf(Motorworks.FUEL_NOZZLE) && pump.equals(pump(stack));
    }

    /** The pump this nozzle hangs from, if it's still there and still lent to this player. */
    public static GasPumpBlockEntity pumpFor(World world, ItemStack stack, PlayerEntity player) {
        BlockPos p = pump(stack);
        if (p != null && world.isChunkLoaded(p) && world.getBlockEntity(p) instanceof GasPumpBlockEntity be
                && player.getUuid().equals(be.getHolder())) {
            return be;
        }
        return null;
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.world.ServerWorld world, Entity entity, net.minecraft.entity.EquipmentSlot slot) {
        if (world.isClient() || !(entity instanceof PlayerEntity player)) {
            return;
        }
        GasPumpBlockEntity pump = pumpFor(world, stack, player);
        if (pump == null) {
            stack.setCount(0);
        } else if (player.getMainHandStack() != stack && player.getOffHandStack() != stack) {
            pump.putBack();                  // you stopped holding it: it springs back onto the pump
            stack.setCount(0);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent shown, java.util.function.Consumer<Text> tooltip, TooltipType tip) {
        tooltip.accept(Text.literal("Right-click a car to fill it up").formatted(Formatting.GRAY));
        tooltip.accept(Text.literal("Right-click the pump to hang it back up").formatted(Formatting.DARK_GRAY));
    }
}
