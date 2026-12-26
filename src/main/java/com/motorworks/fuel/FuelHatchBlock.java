package com.motorworks.fuel;

import com.motorworks.mc.Uses;
import net.minecraft.util.ItemActionResult;
import net.minecraft.block.BlockSetType;
import net.minecraft.block.BlockState;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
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
        super(BlockSetType.IRON, settings);
    }

    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        return Uses.result(use(state, world, pos, player, hand, hit));
    }

    private ActionResult use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        boolean fuel = Fuel.litres(held) > 0 || held.getItem() instanceof GasCanItem
                || net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.ITEM.find(held, net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.withConstant(held)) != null
                && !held.isOf(net.minecraft.item.Items.BUCKET);
        if (fuel) {
            if (world.isClient) {
                return ActionResult.SUCCESS;
            }
            FuelTankBlockEntity tank = tankBelow(world, pos);
            String said = tank == null ? "There's no Fuel Tank under this hatch" : FuelUse.hand(world, pos, player, hand, tank);
            if (said == null) {
                return ActionResult.SUCCESS;
            }
            player.sendMessage(Text.literal(!said.isEmpty() ? said : "Tank below: " + Fuel.format(tank.getFuel()) + " / " + (int) FuelTankBlockEntity.CAPACITY + " L"), true);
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
