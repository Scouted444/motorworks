package com.motorworks.fuel;

import com.motorworks.CarEntity;
import com.motorworks.Motorworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;


/**
 * A two-block-tall gas pump. Link it to Fuel Tanks with the Fuel Line Tool, park a car next to it and right-click the
 * pump to start filling up (right-click again to stop). It also fills Gas Cans.
 */
public class GasPumpBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty UPPER = BooleanProperty.create("upper");
    /** The nozzle is out of its holster, filling a car (the lower half's model hides it). */
    public static final BooleanProperty FUELING = BooleanProperty.create("fueling");
    private static final VoxelShape LOWER_SHAPE = Block.box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape UPPER_SHAPE = Block.box(1, 0, 1, 15, 15, 15);

    /** The tall pump with a glass fuel window, or the plain one without. */
    public final boolean windowed;

    public GasPumpBlock(Properties settings, boolean windowed) {
        super(settings);
        this.windowed = windowed;
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(UPPER, false).setValue(FUELING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UPPER, FUELING);
    }

    public static BlockPos lower(BlockPos pos, BlockState state) {
        return state.getValue(UPPER) ? pos.below() : pos;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return state.getValue(UPPER) ? UPPER_SHAPE : LOWER_SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        if (!ctx.getLevel().isInWorldBounds(pos.above()) || !ctx.getLevel().getBlockState(pos.above()).canBeReplaced(ctx)) {
            return null;
        }
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        world.setBlock(pos.above(), state.setValue(UPPER, true), Block.UPDATE_ALL);
    }

    @Override
    public BlockState playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        if (!world.isClientSide() && !player.getAbilities().instabuild) {
            Block.popResource(world, pos, new ItemStack(asItem()));
        }
        return super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        if (!world.getBlockState(pos).is(this)) {
            BlockPos other = state.getValue(UPPER) ? pos.below() : pos.above();
            if (world.getBlockState(other).is(this) && world.getBlockState(other).getValue(UPPER) != state.getValue(UPPER)) {
                world.removeBlock(other, false);
            }
        }
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Motorworks.FUEL_LINE_TOOL)) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockPos base = lower(pos, state);
        if (!(world.getBlockEntity(base) instanceof GasPumpBlockEntity pump)) {
            return InteractionResult.PASS;
        }
        if (pump.getTanks().isEmpty() && !pump.isNozzleOut()) {
            player.sendOverlayMessage(Component.literal("This pump isn't connected to a Fuel Tank yet: link them with a Fuel Line Tool"));
            return InteractionResult.SUCCESS;
        }
        if (held.getItem() instanceof GasCanItem && !pump.isNozzleOut()) {                    // fill a gas can
            double got = pump.draw(GasCanItem.CAPACITY - GasCanItem.fuel(held));
            GasCanItem.setFuel(held, GasCanItem.fuel(held) + got);
            player.sendOverlayMessage(Component.literal(got > 0 ? "Gas can: " + Fuel.format(GasCanItem.fuel(held)) + " L" : "The tanks are empty"));
            world.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8f, 0.9f);
            return InteractionResult.SUCCESS;
        }
        if (pump.isNozzleOut()) {
            if (pump.getHolder() != null && !pump.getHolder().equals(player.getUUID())) {
                player.sendOverlayMessage(Component.literal("Someone else is using this pump"));
                return InteractionResult.SUCCESS;
            }
            if (pump.getCarId() >= 0) {
                player.sendOverlayMessage(Component.literal("Nozzle hung up: " + Fuel.format(pump.getPumped()) + " L pumped"));
            }
            pump.putBack();
            return InteractionResult.SUCCESS;
        }
        player.sendOverlayMessage(Component.literal(pump.take(player, hand)));
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction side) {
        return world.getBlockEntity(lower(pos, state)) instanceof GasPumpBlockEntity p && p.isPumping() ? 15 : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(UPPER) ? null : new GasPumpBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Motorworks.GAS_PUMP_ENTITY, GasPumpBlockEntity::tick);
    }
}
