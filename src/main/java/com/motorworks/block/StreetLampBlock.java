package com.motorworks.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** A four-block street lamp. It comes on at dusk (or in a storm, or anywhere without a sky), or with redstone at its foot. */
public class StreetLampBlock extends TallBlock {
    public static final IntProperty PART = IntProperty.of("part", 0, 3);
    public static final BooleanProperty LIT = Properties.LIT;
    private static final VoxelShape POLE = Shapes.box(6, 0, 6, 10, 16, 10);
    private static final VoxelShape[] HEAD = Shapes.turns(VoxelShapes.union(Shapes.box(6, 0, 6, 10, 11, 10), Shapes.box(5, 9, 0, 11, 13, 9)));

    public StreetLampBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(LIT, false));
    }

    @Override
    protected IntProperty part() {
        return PART;
    }

    @Override
    protected int parts() {
        return 4;
    }

    @Override
    protected Direction facingFor(Direction player) {
        return player;                                          // the arm reaches out over the road you're looking at
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(LIT);
    }

    private boolean wantsLight(World world, BlockPos foot) {
        return world.isNight() || !world.getDimension().hasSkyLight() || world.isThundering() || world.isReceivingRedstonePower(foot);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClient() && state.get(PART) == 3 && !oldState.isOf(this)) {
            world.scheduleBlockTick(pos, this, 2);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(PART) == 3) {
            boolean lit = wantsLight(world, foot(pos, state));
            if (lit != state.get(LIT)) {
                world.setBlockState(pos, state.with(LIT, lit), Block.NOTIFY_LISTENERS);
            }
            world.scheduleBlockTick(pos, this, 60 + random.nextInt(40));     // each in its own time, like the real thing
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation from, boolean notify) {
        if (!world.isClient() && state.get(PART) == 0) {
            world.scheduleBlockTick(pos.up(3), this, 2);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(PART) == 3 ? HEAD[state.get(FACING).getHorizontalQuarterTurns()] : POLE;
    }
}
