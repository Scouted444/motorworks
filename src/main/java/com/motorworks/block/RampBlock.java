package com.motorworks.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A real slope, one block high over two (or four) blocks. It rises the way you're facing when you place it; put the next
 * one straight after it and it carries on climbing where the last one stopped.
 */
public class RampBlock extends HorizontalDirectionalBlock {
    public static final IntegerProperty HALVES = IntegerProperty.create("part", 0, 1), QUARTERS = IntegerProperty.create("part", 0, 3);
    /** Set while the constructor of the superclass asks for the properties. */
    private static IntegerProperty building;
    public final IntegerProperty part;
    private final int parts;
    private final VoxelShape[][] shapes;

    public static RampBlock of(Properties settings, IntegerProperty part) {
        building = part;
        return new RampBlock(settings, part);
    }

    private RampBlock(Properties settings, IntegerProperty part) {
        super(settings);
        this.part = part;
        this.parts = part == HALVES ? 2 : 4;
        this.shapes = new VoxelShape[parts][];
        int rise = 16 / parts;
        for (int p = 0; p < parts; p++) {
            VoxelShape s = Shapes.empty();
            for (int i = 0; i < rise; i++) {                    // pixel-high treads: you glide up it
                double depth = 16.0 / rise;
                s = Shapes.or(s, Boxes.box(0, 0, 16 - (i + 1) * depth, 16, p * rise + i + 0.5, 16 - i * depth));
            }
            shapes[p] = Boxes.turns(s);
        }
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(part, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, building);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction up = ctx.getHorizontalDirection();
        BlockState below = ctx.getLevel().getBlockState(ctx.getClickedPos().relative(up.getOpposite()));
        int p = below.is(this) && below.getValue(FACING) == up ? (below.getValue(part) + 1) % parts : 0;
        BlockState above = ctx.getLevel().getBlockState(ctx.getClickedPos().relative(up));
        if (p == 0 && above.is(this) && above.getValue(FACING) == up && above.getValue(part) > 0) {
            p = above.getValue(part) - 1;                            // building it downhill
        }
        return defaultBlockState().setValue(FACING, up).setValue(part, p);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(part)][state.getValue(FACING).get2DDataValue()];
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }
}
