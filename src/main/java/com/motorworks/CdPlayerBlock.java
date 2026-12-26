package com.motorworks;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** CD Player: put a CD or music disc in to play it out loud; right-click again to take it out. */
public class CdPlayerBlock extends BaseEntityBlock {
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.core.Direction> FACING = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty PLAYING = net.minecraft.world.level.block.state.properties.BooleanProperty.create("playing");
    private static final net.minecraft.world.phys.shapes.VoxelShape NS = box(0.5, 0, 5, 15.5, 11.6, 11.5), EW = box(5, 0, 0.5, 11.5, 11.6, 15.5);

    public CdPlayerBlock(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(PLAYING, false));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING, PLAYING);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter world, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
        return state.getValue(FACING).getAxis() == net.minecraft.core.Direction.Axis.Z ? NS : EW;
    }

    @Override
    public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction side) {
        return state.getValue(PLAYING) ? 15 : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CdPlayerBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof CdPlayerBlockEntity player1)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (player1.slot().isEmpty()) {
            String slot = CdItem.toSlot(held);
            if (slot == null) {
                return InteractionResult.PASS;
            }
            if (!world.isClientSide()) {
                player1.setSlot(slot);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                player.sendOverlayMessage(Component.literal("Now playing: " + CdItem.slotTitle(slot)));
                world.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.4f, 1.6f);
            }
            return InteractionResult.SUCCESS;
        }
        if (!world.isClientSide()) {
            eject(world, pos, player1);
        }
        return InteractionResult.SUCCESS;
    }

    private static void eject(Level world, BlockPos pos, CdPlayerBlockEntity be) {
        ItemStack stack = CdItem.fromSlot(be.slot());
        be.setSlot("");
        if (!stack.isEmpty()) {
            ItemEntity item = new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, stack);
            item.setDefaultPickUpDelay();
            world.addFreshEntity(item);
        }
    }

    @Override
    public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        if (!world.getBlockState(pos).is(this) && world.getBlockEntity(pos) instanceof CdPlayerBlockEntity be && !world.isClientSide()) {
            eject(world, pos, be);
        }
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? createTickerHelper(type, Motorworks.CD_PLAYER_ENTITY, (w, p, s, be) -> CdPlayerBlockEntity.clientTick.accept(be)) : null;
    }
}
