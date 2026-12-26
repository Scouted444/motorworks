package com.motorworks.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Asphalt, plain or painted. The Road Paint Roller chooses the marking and which way it points. */
public class AsphaltBlock extends HorizontalDirectionalBlock {
    /** 0 = no paint; the rest in the order of NAMES. */
    public static final IntegerProperty MARKING = IntegerProperty.create("marking", 0, 15);
    public static final String[] NAMES = {"Bare asphalt", "White line", "White dash", "Yellow line", "Yellow dash", "Double yellow line", "Edge line", "Corner",
            "T-junction", "Zebra crossing", "Stop line", "Arrow ahead", "Arrow left", "Arrow right", "Keep clear", "Cross"};

    public AsphaltBlock(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(MARKING, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MARKING);
    }
}
