package com.motorworks.fuel;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A steel access hatch, like the ones over a gas station's underground tanks. Open it by hand to climb down to the
 * tank room. Holding Fuel or a Block of Fuel, right-click it to pour straight into a Fuel Tank below it.
 */
public class FuelHatchBlock extends TrapDoorBlock {
    public FuelHatchBlock(Properties settings) {
        super(BlockSetType.IRON, settings);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean fuel = Fuel.litres(held) > 0 || held.getItem() instanceof GasCanItem
                || net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.ITEM.find(held, net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.withConstant(held)) != null
                && !held.is(net.minecraft.world.item.Items.BUCKET);
        if (fuel) {
            if (world.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            FuelTankBlockEntity tank = tankBelow(world, pos);
            String said = tank == null ? "There's no Fuel Tank under this hatch" : FuelUse.hand(world, pos, player, hand, tank);
            if (said == null) {
                return InteractionResult.SUCCESS;
            }
            player.sendOverlayMessage(Component.literal(!said.isEmpty() ? said : "Tank below: " + Fuel.format(tank.getFuel()) + " / " + (int) FuelTankBlockEntity.CAPACITY + " L"));
            return InteractionResult.SUCCESS;
        }
        // open and close by hand (an iron trapdoor would need redstone)
        state = state.cycle(OPEN);
        world.setBlock(pos, state, 2);
        if (state.getValue(WATERLOGGED)) {
            world.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
        }
        playSound(player, world, pos, state.getValue(OPEN));
        world.gameEvent(player, state.getValue(OPEN) ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        return InteractionResult.SUCCESS;
    }

    /** The first Fuel Tank straight below the hatch (through up to 8 blocks of air, ladders or a room). */
    private static FuelTankBlockEntity tankBelow(Level world, BlockPos pos) {
        for (int dy = 1; dy <= 9; dy++) {
            BlockPos p = pos.below(dy);
            BlockState s = world.getBlockState(p);
            if (s.getBlock() instanceof FuelTankBlock) {
                return world.getBlockEntity(FuelTankBlock.master(p, s)) instanceof FuelTankBlockEntity t ? t : null;
            }
        }
        return null;
    }
}
