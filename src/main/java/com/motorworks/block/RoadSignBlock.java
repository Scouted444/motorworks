package com.motorworks.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A road sign on a post. Right-click it with an empty hand to go through what it can say (sneak to go back). */
public class RoadSignBlock extends TallBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 1), SIGN = IntegerProperty.create("sign", 0, 15);
    public static final String[] NAMES = {"Stop", "Give way", "30 limit", "50 limit", "70 limit", "90 limit", "No entry", "Ahead only", "Parking", "No parking",
            "Roundabout", "Pedestrian crossing", "Bend to the left", "Bend to the right", "Speed bump", "Gas station"};
    private static final VoxelShape POST = Boxes.box(6.5, 0, 6.5, 9.5, 16, 9.5);
    private static final VoxelShape[] PLATE = Boxes.turns(Shapes.or(Boxes.box(6.5, 0, 6.5, 9.5, 13, 9.5), Boxes.box(1, 1, 6, 15, 16, 7.2)));

    public RoadSignBlock(Properties settings) {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(SIGN, 0));
    }

    @Override
    protected IntegerProperty part() {
        return PART;
    }

    @Override
    protected int parts() {
        return 2;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SIGN);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getItemInHand(hand).isEmpty() || !player.mayBuild()) {
            return InteractionResult.PASS;
        }
        if (!world.isClientSide()) {
            int next = Math.floorMod(state.getValue(SIGN) + (player.isShiftKeyDown() ? -1 : 1), NAMES.length);
            setAll(world, pos, state, s -> s.setValue(SIGN, next));
            world.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.8f, 1.2f);
            player.sendOverlayMessage(Component.literal(NAMES[next]));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return state.getValue(PART) == 1 ? PLATE[state.getValue(FACING).get2DDataValue()] : POST;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return POST;
    }
}
