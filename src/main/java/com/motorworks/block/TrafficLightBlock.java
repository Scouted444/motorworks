package com.motorworks.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Traffic lights that work a crossroads without any wiring: they all follow the world's clock, and the ones facing north
 * and south take turns with the ones facing east and west. A redstone signal at the foot makes one flash amber instead.
 */
public class TrafficLightBlock extends TallBlock {
    public static final IntProperty PART = IntProperty.of("part", 0, 2);
    /** 0 red, 1 green, 2 amber, 3 red and amber, 4 dark. */
    public static final IntProperty SIGNAL = IntProperty.of("signal", 0, 4);
    private static final VoxelShape POLE = Shapes.box(6, 0, 6, 10, 16, 10);
    private static final VoxelShape[] HEAD = Shapes.turns(Shapes.box(4, 0, 2, 12, 16, 10));
    /** Ticks: green, amber, all red, red and amber; then the other way's turn. */
    private static final int GREEN = 200, AMBER = 50, CLEAR = 30, READY = 20, HALF = GREEN + AMBER + CLEAR + READY;

    public TrafficLightBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(SIGNAL, 0));
    }

    @Override
    protected IntProperty part() {
        return PART;
    }

    @Override
    protected int parts() {
        return 3;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(SIGNAL);
    }

    /** {what it shows now, ticks until that changes}. */
    private static int[] now(World world, Direction facing) {
        int t = (int) Math.floorMod(world.getTime() + (facing.getAxis() == Direction.Axis.Z ? 0 : HALF), 2L * HALF);
        if (t < GREEN) {
            return new int[]{1, GREEN - t};
        }
        if (t < GREEN + AMBER) {
            return new int[]{2, GREEN + AMBER - t};
        }
        if (t < 2 * HALF - READY) {
            return new int[]{0, 2 * HALF - READY - t};
        }
        return new int[]{3, 2 * HALF - t};
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClient() && state.get(PART) == 2 && !oldState.isOf(this)) {
            world.scheduleBlockTick(pos, this, 1);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(PART) != 2) {
            return;
        }
        int show, wait;
        if (world.isReceivingRedstonePower(foot(pos, state))) {
            show = (world.getTime() / 12 & 1) == 0 ? 2 : 4;
            wait = 12 - (int) (world.getTime() % 12);
        } else {
            int[] n = now(world, state.get(FACING));
            show = n[0];
            wait = n[1];
        }
        if (show != state.get(SIGNAL)) {
            world.setBlockState(pos, state.with(SIGNAL, show), Block.NOTIFY_LISTENERS);
        }
        world.scheduleBlockTick(pos, this, Math.max(1, wait));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation from, boolean notify) {
        if (world instanceof ServerWorld sw && state.get(PART) == 0 && sw.getBlockState(pos.up(2)).isOf(this)) {
            BlockState head = sw.getBlockState(pos.up(2));
            boolean flashing = world.isReceivingRedstonePower(pos);
            int want = flashing ? 2 : now(world, state.get(FACING))[0];
            if (head.get(PART) == 2 && head.get(SIGNAL) != want) {
                sw.setBlockState(pos.up(2), head.with(SIGNAL, want), Block.NOTIFY_LISTENERS);
            }
            // (its next scheduled tick is at most one phase away; bring it forward)
            sw.getBlockTickScheduler().clearNextTicks(new net.minecraft.util.math.BlockBox(pos.up(2)));
            sw.scheduleBlockTick(pos.up(2), this, 12);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(PART) == 2 ? HEAD[state.get(FACING).getHorizontalQuarterTurns()] : POLE;
    }
}
