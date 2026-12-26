package com.motorworks.block;

import com.motorworks.CarEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A car park barrier: a post and a striped arm four blocks long. Opens by hand, by redstone, or when a car within eight
 * blocks honks; after a honk it comes down again by itself once the way is clear.
 */
public class BoomGateBlock extends TallBlock implements EntityBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 4);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN, POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape POST = Boxes.box(3.6, 0, 3.6, 12.4, 15.5, 12.4), POST_WALL = Boxes.box(3.6, 0, 3.6, 12.4, 24, 12.4);
    private static final VoxelShape[] ARM = Boxes.turns(Boxes.box(0, 11, 4, 16, 15, 6)), WALL = Boxes.turns(Boxes.box(0, 0, 4, 16, 24, 6));

    public BoomGateBlock(Properties settings) {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(POWERED, false));
    }

    @Override
    protected IntegerProperty part() {
        return PART;
    }

    @Override
    protected int parts() {
        return 5;
    }

    @Override
    protected Direction grows(BlockState state) {
        return state.getValue(FACING).getCounterClockWise();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN, POWERED);
    }

    private void swing(Level world, BlockPos pos, BlockState state, boolean open) {
        if (state.getValue(OPEN) != open) {
            setAll(world, pos, state, s -> s.setValue(OPEN, open));
            world.playSound(null, foot(pos, state), open ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.4f, 1.5f);
        }
    }

    /** A car honked nearby: up it goes, and down again in a while. */
    public static void honked(Level world, BlockPos at) {
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(at, 8, 3, 8)) {
            BlockState s = world.getBlockState(p);
            if (s.getBlock() instanceof BoomGateBlock gate && s.getValue(PART) == 0) {
                BlockPos q = p.immutable();
                gate.swing(world, q, s, true);
                world.scheduleTick(q, gate, 100);
            }
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (state.getValue(PART) != 0 || !state.getValue(OPEN) || state.getValue(POWERED)) {
            return;
        }
        AABB way = new AABB(pos).minmax(new AABB(pos.relative(grows(state), 4))).inflate(0.6, 1, 0.6);
        if (!world.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, way, e -> e instanceof CarEntity || e instanceof com.motorworks.TrailerEntity || e instanceof Player).isEmpty()) {
            world.scheduleTick(pos, this, 30);                 // not on somebody's roof
            return;
        }
        swing(world, pos, state, false);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!world.isClientSide()) {
            swing(world, pos, state, !state.getValue(OPEN));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation from, boolean notify) {
        if (world.isClientSide() || state.getValue(PART) != 0) {
            return;
        }
        boolean power = world.hasNeighborSignal(pos);
        if (power != state.getValue(POWERED)) {
            setAll(world, pos, state, s -> s.setValue(POWERED, power));
            swing(world, pos, world.getBlockState(pos), power);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return state.getValue(PART) == 0 ? POST : state.getValue(OPEN) ? Shapes.empty() : ARM[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return state.getValue(PART) == 0 ? POST_WALL : state.getValue(OPEN) ? Shapes.empty() : WALL[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new Entity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() && type == ModBlocks.GATE_ENTITY ? (BlockEntityTicker<T>) (BlockEntityTicker<Entity>) (w, p, s, be) -> be.swing(s) : null;
    }

    /** Only there to swing the arm smoothly on the client. */
    public static class Entity extends BlockEntity {
        public float raised = -1, prevRaised;

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlocks.GATE_ENTITY, pos, state);
        }

        void swing(BlockState s) {
            float want = s.getValue(OPEN) ? 1f : 0f;
            if (raised < 0) {
                raised = want;
            }
            prevRaised = raised;
            raised += Math.clamp(want - raised, -0.07f, 0.07f);
        }
    }
}
