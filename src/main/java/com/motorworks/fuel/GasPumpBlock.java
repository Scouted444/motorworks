package com.motorworks.fuel;

import com.motorworks.mc.Uses;
import net.minecraft.util.ItemActionResult;
import com.motorworks.CarEntity;
import com.motorworks.Motorworks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;


/**
 * A two-block-tall gas pump. Link it to Fuel Tanks with the Fuel Line Tool, park a car next to it and right-click the
 * pump to start filling up (right-click again to stop). It also fills Gas Cans.
 */
public class GasPumpBlock extends BlockWithEntity {
    @Override
    protected com.mojang.serialization.MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(s -> this);
    }

    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty UPPER = BooleanProperty.of("upper");
    /** The nozzle is out of its holster, filling a car (the lower half's model hides it). */
    public static final BooleanProperty FUELING = BooleanProperty.of("fueling");
    private static final VoxelShape LOWER_SHAPE = Block.createCuboidShape(1, 0, 1, 15, 16, 15);
    private static final VoxelShape UPPER_SHAPE = Block.createCuboidShape(1, 0, 1, 15, 15, 15);

    /** The tall pump with a glass fuel window, or the plain one without. */
    public final boolean windowed;

    public GasPumpBlock(Settings settings, boolean windowed) {
        super(settings);
        this.windowed = windowed;
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(UPPER, false).with(FUELING, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, UPPER, FUELING);
    }

    public static BlockPos lower(BlockPos pos, BlockState state) {
        return state.get(UPPER) ? pos.down() : pos;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(UPPER) ? UPPER_SHAPE : LOWER_SHAPE;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        if (!ctx.getWorld().isInBuildLimit(pos.up()) || !ctx.getWorld().getBlockState(pos.up()).canReplace(ctx)) {
            return null;
        }
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        world.setBlockState(pos.up(), state.with(UPPER, true), Block.NOTIFY_ALL);
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient && !player.getAbilities().creativeMode) {
            Block.dropStack(world, pos, new ItemStack(asItem()));
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock())) {
            BlockPos other = state.get(UPPER) ? pos.down() : pos.up();
            if (world.getBlockState(other).isOf(this) && world.getBlockState(other).get(UPPER) != state.get(UPPER)) {
                world.removeBlock(other, false);
            }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        return Uses.result(use(state, world, pos, player, hand, hit));
    }

    private ActionResult use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (held.isOf(Motorworks.FUEL_LINE_TOOL)) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        BlockPos base = lower(pos, state);
        if (!(world.getBlockEntity(base) instanceof GasPumpBlockEntity pump)) {
            return ActionResult.PASS;
        }
        if (pump.getTanks().isEmpty() && !pump.isNozzleOut()) {
            player.sendMessage(Text.literal("This pump isn't connected to a Fuel Tank yet: link them with a Fuel Line Tool"), true);
            return ActionResult.SUCCESS;
        }
        if (held.getItem() instanceof GasCanItem && !pump.isNozzleOut()) {                    // fill a gas can
            double got = pump.draw(GasCanItem.CAPACITY - GasCanItem.fuel(held));
            GasCanItem.setFuel(held, GasCanItem.fuel(held) + got);
            player.sendMessage(Text.literal(got > 0 ? "Gas can: " + Fuel.format(GasCanItem.fuel(held)) + " L" : "The tanks are empty"), true);
            world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL, SoundCategory.BLOCKS, 0.8f, 0.9f);
            return ActionResult.SUCCESS;
        }
        if (pump.isNozzleOut()) {
            if (pump.getHolder() != null && !pump.getHolder().equals(player.getUuid())) {
                player.sendMessage(Text.literal("Someone else is using this pump"), true);
                return ActionResult.SUCCESS;
            }
            if (pump.getCarId() >= 0) {
                player.sendMessage(Text.literal("Nozzle hung up: " + Fuel.format(pump.getPumped()) + " L pumped"), true);
            }
            pump.putBack();
            return ActionResult.SUCCESS;
        }
        player.sendMessage(Text.literal(pump.take(player, hand)), true);
        return ActionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        return world.getBlockEntity(lower(pos, state)) instanceof GasPumpBlockEntity p && p.isPumping() ? 15 : 0;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(UPPER) ? null : new GasPumpBlockEntity(pos, state);
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return validateTicker(type, Motorworks.GAS_PUMP_ENTITY, GasPumpBlockEntity::tick);
    }
}
