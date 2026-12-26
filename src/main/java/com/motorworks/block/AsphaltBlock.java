package com.motorworks.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.Direction;

/** Asphalt, plain or painted. The Road Paint Roller chooses the marking and which way it points. */
public class AsphaltBlock extends HorizontalFacingBlock {
    @Override
    protected com.mojang.serialization.MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return createCodec(s -> this);
    }

    /** 0 = no paint; the rest in the order of NAMES. */
    public static final IntProperty MARKING = IntProperty.of("marking", 0, 15);
    public static final String[] NAMES = {"Bare asphalt", "White line", "White dash", "Yellow line", "Yellow dash", "Double yellow line", "Edge line", "Corner",
            "T-junction", "Zebra crossing", "Stop line", "Arrow ahead", "Arrow left", "Arrow right", "Keep clear", "Cross"};

    public AsphaltBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(MARKING, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, MARKING);
    }
}
