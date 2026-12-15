package com.motorworks.fuel;

import net.minecraft.block.BlockSetType;
import net.minecraft.block.BlockState;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

/**
 * A steel access hatch, like the ones over a gas station's underground tanks. Open it by hand to climb down to the
 * tank room. Holding Fuel or a Block of Fuel, right-click it to pour straight into a Fuel Tank below it.
 */
public class FuelHatchBlock extends TrapdoorBlock {
    public FuelHatchBlock(Settings settings) {
        super(settings, BlockSetType.IRON);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        double each = Fuel.litres(held);
        if (each > 0 || held.getItem() instanceof GasCanItem) {
            if (world.isClient) {
                return ActionResult.SUCCESS;
            }
            FuelTankBlockEntity tank = tankBelow(world, pos);
            if (tank == null) {
                player.sendMessage(Text.literal("There's no Fuel Tank under this hatch"), true);
                return ActionResult.SUCCESS;
            }
            if (held.getItem() instanceof GasCanItem) {
                double poured = tank.fill(GasCanItem.fuel(held));
                GasCanItem.setFuel(held, GasCanItem.fuel(held) - poured);
            } else {
                int n = (int) Math.min(held.getCount(), Math.floor(tank.space() / each));
                if (n <= 0) {
                    player.sendMessage(Text.literal("The tank below is full"), true);
                    return ActionResult.SUCCESS;
                }
                tank.fill(each * n);
                if (!player.getAbilities().creativeMode) {
                    net.minecraft.item.Item rest = held.getItem().getRecipeRemainder();   // a gasoline bucket leaves a bucket
                    held.decrement(n);
                    if (rest != null) {
                        player.getInventory().offerOrDrop(new ItemStack(rest, n));
                    }
                }
            }
            world.playSound(null, pos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 0.8f, 0.8f);
            player.sendMessage(Text.literal("Tank below: " + Fuel.format(tank.getFuel()) + " / " + (int) FuelTankBlockEntity.CAPACITY + " L"), true);
            return ActionResult.SUCCESS;
        }
        // open and close by hand (an iron trapdoor would need redstone)
        state = state.cycle(OPEN);
        world.setBlockState(pos, state, 2);
        if (state.get(WATERLOGGED)) {
            world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        }
        playToggleSound(player, world, pos, state.get(OPEN));
        world.emitGameEvent(player, state.get(OPEN) ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        return ActionResult.success(world.isClient);
    }

    /** The first Fuel Tank straight below the hatch (through up to 8 blocks of air, ladders or a room). */
    private static FuelTankBlockEntity tankBelow(World world, BlockPos pos) {
        for (int dy = 1; dy <= 9; dy++) {
            BlockPos p = pos.down(dy);
            BlockState s = world.getBlockState(p);
            if (s.getBlock() instanceof FuelTankBlock) {
                return world.getBlockEntity(FuelTankBlock.master(p, s)) instanceof FuelTankBlockEntity t ? t : null;
            }
        }
        return null;
    }
}
