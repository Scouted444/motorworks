package com.motorworks.block;

import net.minecraft.item.ItemStack;
import com.motorworks.mc.Uses;
import net.minecraft.util.ItemActionResult;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** A road sign on a post. Right-click it with an empty hand to go through what it can say (sneak to go back). */
public class RoadSignBlock extends TallBlock {
    public static final IntProperty PART = IntProperty.of("part", 0, 1), SIGN = IntProperty.of("sign", 0, 15);
    public static final String[] NAMES = {"Stop", "Give way", "30 limit", "50 limit", "70 limit", "90 limit", "No entry", "Ahead only", "Parking", "No parking",
            "Roundabout", "Pedestrian crossing", "Bend to the left", "Bend to the right", "Speed bump", "Gas station"};
    private static final VoxelShape POST = Shapes.box(6.5, 0, 6.5, 9.5, 16, 9.5);
    private static final VoxelShape[] PLATE = Shapes.turns(VoxelShapes.union(Shapes.box(6.5, 0, 6.5, 9.5, 13, 9.5), Shapes.box(1, 1, 6, 15, 16, 7.2)));

    public RoadSignBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(SIGN, 0));
    }

    @Override
    protected IntProperty part() {
        return PART;
    }

    @Override
    protected int parts() {
        return 2;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(SIGN);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        return Uses.result(use(state, world, pos, player, hand, hit));
    }

    private ActionResult use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!player.getStackInHand(hand).isEmpty() || !player.canModifyBlocks()) {
            return ActionResult.PASS;
        }
        if (!world.isClient) {
            int next = Math.floorMod(state.get(SIGN) + (player.isSneaking() ? -1 : 1), NAMES.length);
            setAll(world, pos, state, s -> s.with(SIGN, next));
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_ROTATE_ITEM, SoundCategory.BLOCKS, 0.8f, 1.2f);
            player.sendMessage(Text.literal(NAMES[next]), true);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(PART) == 1 ? PLATE[state.get(FACING).getHorizontal()] : POST;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return POST;
    }
}
