package com.motorworks.block;

import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A panel of a roll-up garage door. Panels beside and above each other are one door: open any of them by hand or by
 * redstone and the whole door rolls up, a row at a time.
 */
public class GarageDoorBlock extends FacingBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN, POWERED = BlockStateProperties.POWERED, TOP = BooleanProperty.create("top");
    private static final int WIDEST = 9, TALLEST = 6;
    private static final VoxelShape[] SHUT = Boxes.turns(Boxes.box(0, 0, 7, 16, 16, 9)), ROLL = Boxes.turns(Boxes.box(0, 10.8, 7, 16, 16, 14));

    public GarageDoorBlock(Properties settings) {
        super(settings, Boxes.box(0, 0, 7, 16, 16, 9));
        registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(POWERED, false).setValue(TOP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN, POWERED, TOP);
    }

    private boolean joins(BlockState a, BlockState b) {
        return b.is(this) && b.getValue(FACING).getAxis() == a.getValue(FACING).getAxis();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState state = super.getStateForPlacement(ctx);
        Level world = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        for (Direction d : Direction.values()) {                // match the door it's being added to
            BlockState n = world.getBlockState(pos.relative(d));
            if (n.is(this) && d.getAxis() != n.getValue(FACING).getAxis()) {
                state = state.setValue(FACING, n.getValue(FACING)).setValue(OPEN, n.getValue(OPEN));
                break;
            }
        }
        return state.setValue(TOP, !joins(state, world.getBlockState(pos.above()))).setValue(POWERED, world.hasNeighborSignal(pos));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader world, net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, net.minecraft.util.RandomSource random) {
        return direction == Direction.UP ? state.setValue(TOP, !joins(state, neighborState)) : state;
    }

    private Set<BlockPos> door(Level world, BlockPos start, BlockState state) {
        Set<BlockPos> seen = new LinkedHashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(start);
        seen.add(start);
        Direction side = state.getValue(FACING).getClockWise();
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            for (Direction d : new Direction[]{side, side.getOpposite(), Direction.UP, Direction.DOWN}) {
                BlockPos q = p.relative(d);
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
    public boolean roll(Level world, BlockPos pos, BlockState state, boolean open) {
        Set<BlockPos> door = door(world, pos, state);
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (BlockPos p : door) {
            if (world.getBlockTicks().hasScheduledTick(p, this)) {
                return false;
            }
            low = Math.min(low, p.getY());
            high = Math.max(high, p.getY());
        }
        boolean any = false;
        for (BlockPos p : door) {
            if (world.getBlockState(p).getValue(OPEN) != open) {
                any = true;
                world.scheduleTick(p, this, 1 + 5 * (open ? p.getY() - low : high - p.getY()));
            }
        }
        return any;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        world.setBlock(pos, state.cycle(OPEN), Block.UPDATE_CLIENTS);
        if (random.nextInt(3) == 0 || state.getValue(TOP)) {
            world.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.35f, 0.6f + random.nextFloat() * 0.15f);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.getItemInHand(hand).is(asItem())) {
            return InteractionResult.PASS;                           // building it
        }
        if (!world.isClientSide()) {
            roll(world, pos, state, !state.getValue(OPEN));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation from, boolean notify) {
        if (world.isClientSide() || sourceBlock == this) {
            return;
        }
        boolean power = world.hasNeighborSignal(pos);
        if (power != state.getValue(POWERED)) {
            state = state.setValue(POWERED, power);
            world.setBlock(pos, state, Block.UPDATE_CLIENTS);
            if (!power) {
                for (BlockPos p : door(world, pos, state)) {
                    if (world.getBlockState(p).getValue(POWERED)) {
                        return;                                 // something else is still holding it open
                    }
                }
            }
            roll(world, pos, state, power);
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        int f = state.getValue(FACING).get2DDataValue();
        return !state.getValue(OPEN) ? SHUT[f] : state.getValue(TOP) ? ROLL[f] : context.isHoldingItem(asItem()) ? SHUT[f] : Shapes.empty();
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        int f = state.getValue(FACING).get2DDataValue();
        return !state.getValue(OPEN) ? SHUT[f] : state.getValue(TOP) ? ROLL[f] : Shapes.empty();
    }
}
