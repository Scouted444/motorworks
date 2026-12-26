package com.motorworks.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

/**
 * A real slope, one block high over two (or four) blocks. It rises the way you're facing when you place it; put the next
 * one straight after it and it carries on climbing where the last one stopped.
 */
public class RampBlock extends HorizontalFacingBlock {
    @Override
    protected com.mojang.serialization.MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return createCodec(s -> this);
    }

    public static final IntProperty HALVES = IntProperty.of("part", 0, 1), QUARTERS = IntProperty.of("part", 0, 3);
    /** Set while the constructor of the superclass asks for the properties. */
    private static IntProperty building;
    public final IntProperty part;
    private final int parts;
    private final VoxelShape[][] shapes;

    public static RampBlock of(Settings settings, IntProperty part) {
        building = part;
        return new RampBlock(settings, part);
    }

    private RampBlock(Settings settings, IntProperty part) {
        super(settings);
        this.part = part;
        this.parts = part == HALVES ? 2 : 4;
        this.shapes = new VoxelShape[parts][];
        int rise = 16 / parts;
        for (int p = 0; p < parts; p++) {
            VoxelShape s = VoxelShapes.empty();
            for (int i = 0; i < rise; i++) {                    // pixel-high treads: you glide up it
                double depth = 16.0 / rise;
                s = VoxelShapes.union(s, Shapes.box(0, 0, 16 - (i + 1) * depth, 16, p * rise + i + 0.5, 16 - i * depth));
            }
            shapes[p] = Shapes.turns(s);
        }
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(part, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, building);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction up = ctx.getHorizontalPlayerFacing();
        BlockState below = ctx.getWorld().getBlockState(ctx.getBlockPos().offset(up.getOpposite()));
        int p = below.isOf(this) && below.get(FACING) == up ? (below.get(part) + 1) % parts : 0;
        BlockState above = ctx.getWorld().getBlockState(ctx.getBlockPos().offset(up));
        if (p == 0 && above.isOf(this) && above.get(FACING) == up && above.get(part) > 0) {
            p = above.get(part) - 1;                            // building it downhill
        }
        return getDefaultState().with(FACING, up).with(part, p);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shapes[state.get(part)][state.get(FACING).getHorizontalQuarterTurns()];
    }

    @Override
    public boolean hasSidedTransparency(BlockState state) {
        return true;
    }
}
