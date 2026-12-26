package com.motorworks.block;

import net.minecraft.item.ItemStack;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A panel of a roll-up garage door. Panels beside and above each other are one door: open any of them by hand or by
 * redstone and the whole door rolls up, a row at a time.
 */
public class GarageDoorBlock extends FacingBlock {
    public static final BooleanProperty OPEN = Properties.OPEN, POWERED = Properties.POWERED, TOP = BooleanProperty.of("top");
    private static final int WIDEST = 9, TALLEST = 6;
    private static final VoxelShape[] SHUT = Shapes.turns(Shapes.box(0, 0, 7, 16, 16, 9)), ROLL = Shapes.turns(Shapes.box(0, 10.8, 7, 16, 16, 14));

    public GarageDoorBlock(Settings settings) {
        super(settings, Shapes.box(0, 0, 7, 16, 16, 9));
        setDefaultState(getDefaultState().with(OPEN, false).with(POWERED, false).with(TOP, true));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(OPEN, POWERED, TOP);
    }

    private boolean joins(BlockState a, BlockState b) {
        return b.isOf(this) && b.get(FACING).getAxis() == a.get(FACING).getAxis();
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState state = super.getPlacementState(ctx);
        World world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();
        for (Direction d : Direction.values()) {                // match the door it's being added to
            BlockState n = world.getBlockState(pos.offset(d));
            if (n.isOf(this) && d.getAxis() != n.get(FACING).getAxis()) {
                state = state.with(FACING, n.get(FACING)).with(OPEN, n.get(OPEN));
                break;
            }
        }
        return state.with(TOP, !joins(state, world.getBlockState(pos.up()))).with(POWERED, world.isReceivingRedstonePower(pos));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState getStateForNeighborUpdate(BlockState state, net.minecraft.world.WorldView world, net.minecraft.world.tick.ScheduledTickView ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, net.minecraft.util.math.random.Random random) {
        return direction == Direction.UP ? state.with(TOP, !joins(state, neighborState)) : state;
    }

    private Set<BlockPos> door(World world, BlockPos start, BlockState state) {
        Set<BlockPos> seen = new LinkedHashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(start);
        seen.add(start);
        Direction side = state.get(FACING).rotateYClockwise();
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            for (Direction d : new Direction[]{side, side.getOpposite(), Direction.UP, Direction.DOWN}) {
                BlockPos q = p.offset(d);
                if (Math.abs(q.getY() - start.getY()) < TALLEST && Math.abs(q.getX() - start.getX()) + Math.abs(q.getZ() - start.getZ()) < WIDEST
                        && !seen.contains(q) && joins(state, world.getBlockState(q))) {
                    seen.add(q);
                    todo.add(q);
                }
            }
        }
        return seen;
    }

    /** Rolls the whole door up or down. Returns false if it's already on the move or there already. */
    public boolean roll(World world, BlockPos pos, BlockState state, boolean open) {
        Set<BlockPos> door = door(world, pos, state);
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (BlockPos p : door) {
            if (world.getBlockTickScheduler().isQueued(p, this)) {
                return false;
            }
            low = Math.min(low, p.getY());
            high = Math.max(high, p.getY());
        }
        boolean any = false;
        for (BlockPos p : door) {
            if (world.getBlockState(p).get(OPEN) != open) {
                any = true;
                world.scheduleBlockTick(p, this, 1 + 5 * (open ? p.getY() - low : high - p.getY()));
            }
        }
        return any;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        world.setBlockState(pos, state.cycle(OPEN), Block.NOTIFY_LISTENERS);
        if (random.nextInt(3) == 0 || state.get(TOP)) {
            world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.BLOCKS, 0.35f, 0.6f + random.nextFloat() * 0.15f);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private ActionResult use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (player.getStackInHand(hand).isOf(asItem())) {
            return ActionResult.PASS;                           // building it
        }
        if (!world.isClient()) {
            roll(world, pos, state, !state.get(OPEN));
        }
        return ActionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation from, boolean notify) {
        if (world.isClient() || sourceBlock == this) {
            return;
        }
        boolean power = world.isReceivingRedstonePower(pos);
        if (power != state.get(POWERED)) {
            state = state.with(POWERED, power);
            world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
            if (!power) {
                for (BlockPos p : door(world, pos, state)) {
                    if (world.getBlockState(p).get(POWERED)) {
                        return;                                 // something else is still holding it open
                    }
                }
            }
            roll(world, pos, state, power);
        }
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        int f = state.get(FACING).getHorizontalQuarterTurns();
        return !state.get(OPEN) ? SHUT[f] : state.get(TOP) ? ROLL[f] : context.isHolding(asItem()) ? SHUT[f] : VoxelShapes.empty();
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        int f = state.get(FACING).getHorizontalQuarterTurns();
        return !state.get(OPEN) ? SHUT[f] : state.get(TOP) ? ROLL[f] : VoxelShapes.empty();
    }
}
