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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A four-block street lamp. It comes on at dusk (or in a storm, or anywhere without a sky), or with redstone at its foot. */
public class StreetLampBlock extends TallBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape POLE = Boxes.box(6, 0, 6, 10, 16, 10);
    private static final VoxelShape[] HEAD = Boxes.turns(Shapes.or(Boxes.box(6, 0, 6, 10, 11, 10), Boxes.box(5, 9, 0, 11, 13, 9)));

    public StreetLampBlock(Properties settings) {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected IntegerProperty part() {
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
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    private boolean wantsLight(Level world, BlockPos foot) {
        return world.isDarkOutside() || !world.dimensionType().hasSkyLight() || world.isThundering() || world.hasNeighborSignal(foot);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClientSide() && state.getValue(PART) == 3 && !oldState.is(this)) {
            world.scheduleTick(pos, this, 2);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (state.getValue(PART) == 3) {
            boolean lit = wantsLight(world, foot(pos, state));
            if (lit != state.getValue(LIT)) {
                world.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
            }
            world.scheduleTick(pos, this, 60 + random.nextInt(40));     // each in its own time, like the real thing
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation from, boolean notify) {
        if (!world.isClientSide() && state.getValue(PART) == 0) {
            world.scheduleTick(pos.above(3), this, 2);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return state.getValue(PART) == 3 ? HEAD[state.getValue(FACING).get2DDataValue()] : POLE;
    }
}
