package com.motorworks;

import com.motorworks.mc.Uses;
import net.minecraft.util.ItemActionResult;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** CD Player: put a CD or music disc in to play it out loud; right-click again to take it out. */
public class CdPlayerBlock extends BlockWithEntity {
    @Override
    protected com.mojang.serialization.MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(s -> this);
    }

    public static final net.minecraft.state.property.DirectionProperty FACING = net.minecraft.state.property.Properties.HORIZONTAL_FACING;
    public static final net.minecraft.state.property.BooleanProperty PLAYING = net.minecraft.state.property.BooleanProperty.of("playing");
    private static final net.minecraft.util.shape.VoxelShape NS = createCuboidShape(0.5, 0, 5, 15.5, 11.6, 11.5), EW = createCuboidShape(5, 0, 0.5, 11.5, 11.6, 15.5);

    public CdPlayerBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, net.minecraft.util.math.Direction.NORTH).with(PLAYING, false));
    }

    @Override
    protected void appendProperties(net.minecraft.state.StateManager.Builder<net.minecraft.block.Block, BlockState> builder) {
        builder.add(FACING, PLAYING);
    }

    @Override
    public BlockState getPlacementState(net.minecraft.item.ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public net.minecraft.util.shape.VoxelShape getOutlineShape(BlockState state, net.minecraft.world.BlockView world, BlockPos pos, net.minecraft.block.ShapeContext context) {
        return state.get(FACING).getAxis() == net.minecraft.util.math.Direction.Axis.Z ? NS : EW;
    }

    @Override
    public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    public boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    @Override
    public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        return state.get(PLAYING) ? 15 : 0;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CdPlayerBlockEntity(pos, state);
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        return Uses.result(use(state, world, pos, player, hand, hit));
    }

    private ActionResult use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof CdPlayerBlockEntity player1)) {
            return ActionResult.PASS;
        }
        ItemStack held = player.getStackInHand(hand);
        if (player1.slot().isEmpty()) {
            String slot = CdItem.toSlot(held);
            if (slot == null) {
                return ActionResult.PASS;
            }
            if (!world.isClient) {
                player1.setSlot(slot);
                if (!player.getAbilities().creativeMode) {
                    held.decrement(1);
                }
                player.sendMessage(Text.literal("Now playing: " + CdItem.slotTitle(slot)), true);
                world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 0.4f, 1.6f);
            }
            return ActionResult.success(world.isClient);
        }
        if (!world.isClient) {
            eject(world, pos, player1);
        }
        return ActionResult.success(world.isClient);
    }

    private static void eject(World world, BlockPos pos, CdPlayerBlockEntity be) {
        ItemStack stack = CdItem.fromSlot(be.slot());
        be.setSlot("");
        if (!stack.isEmpty()) {
            ItemEntity item = new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, stack);
            item.setToDefaultPickupDelay();
            world.spawnEntity(item);
        }
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof CdPlayerBlockEntity be && !world.isClient) {
            eject(world, pos, be);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? validateTicker(type, Motorworks.CD_PLAYER_ENTITY, (w, p, s, be) -> CdPlayerBlockEntity.clientTick.accept(be)) : null;
    }
}
