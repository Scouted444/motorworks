package com.motorworks.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Traffic lights that work a crossroads without any wiring: they all follow the world's clock, and the ones facing north
 * and south take turns with the ones facing east and west. A redstone signal at the foot makes one flash amber instead.
 */
public class TrafficLightBlock extends TallBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    /** 0 red, 1 green, 2 amber, 3 red and amber, 4 dark. */
    public static final IntegerProperty SIGNAL = IntegerProperty.create("signal", 0, 4);
    private static final VoxelShape POLE = Boxes.box(6, 0, 6, 10, 16, 10);
    private static final VoxelShape[] HEAD = Boxes.turns(Boxes.box(4, 0, 2, 12, 16, 10));
    /** Ticks: green, amber, all red, red and amber; then the other way's turn. */
    private static final int GREEN = 200, AMBER = 50, CLEAR = 30, READY = 20, HALF = GREEN + AMBER + CLEAR + READY;

    public TrafficLightBlock(Properties settings) {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(SIGNAL, 0));
    }

    @Override
    protected IntegerProperty part() {
        return PART;
    }

    @Override
    protected int parts() {
        return 3;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SIGNAL);
    }

    /** {what it shows now, ticks until that changes}. */
    private static int[] now(Level world, Direction facing) {
        int t = (int) Math.floorMod(world.getGameTime() + (facing.getAxis() == Direction.Axis.Z ? 0 : HALF), 2L * HALF);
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
    public void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClientSide() && state.getValue(PART) == 2 && !oldState.is(this)) {
            world.scheduleTick(pos, this, 1);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (state.getValue(PART) != 2) {
            return;
        }
        int show, wait;
        if (world.hasNeighborSignal(foot(pos, state))) {
            show = (world.getGameTime() / 12 & 1) == 0 ? 2 : 4;
            wait = 12 - (int) (world.getGameTime() % 12);
        } else {
            int[] n = now(world, state.getValue(FACING));
            show = n[0];
            wait = n[1];
        }
        if (show != state.getValue(SIGNAL)) {
            world.setBlock(pos, state.setValue(SIGNAL, show), Block.UPDATE_CLIENTS);
        }
        world.scheduleTick(pos, this, Math.max(1, wait));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation from, boolean notify) {
        if (world instanceof ServerLevel sw && state.getValue(PART) == 0 && sw.getBlockState(pos.above(2)).is(this)) {
            BlockState head = sw.getBlockState(pos.above(2));
            boolean flashing = world.hasNeighborSignal(pos);
            int want = flashing ? 2 : now(world, state.getValue(FACING))[0];
            if (head.getValue(PART) == 2 && head.getValue(SIGNAL) != want) {
                sw.setBlock(pos.above(2), head.setValue(SIGNAL, want), Block.UPDATE_CLIENTS);
            }
            // (its next scheduled tick is at most one phase away; bring it forward)
            sw.getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(pos.above(2)));
            sw.scheduleTick(pos.above(2), this, 12);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return state.getValue(PART) == 2 ? HEAD[state.getValue(FACING).get2DDataValue()] : POLE;
    }
}
