package com.motorworks.block;

import net.minecraft.item.ItemStack;
import com.motorworks.mc.Uses;
import net.minecraft.util.ItemActionResult;
import com.motorworks.CarEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * A car park barrier: a post and a striped arm four blocks long. Opens by hand, by redstone, or when a car within eight
 * blocks honks; after a honk it comes down again by itself once the way is clear.
 */
public class BoomGateBlock extends TallBlock implements BlockEntityProvider {
    public static final IntProperty PART = IntProperty.of("part", 0, 4);
    public static final BooleanProperty OPEN = Properties.OPEN, POWERED = Properties.POWERED;
    private static final VoxelShape POST = Shapes.box(3.6, 0, 3.6, 12.4, 15.5, 12.4), POST_WALL = Shapes.box(3.6, 0, 3.6, 12.4, 24, 12.4);
    private static final VoxelShape[] ARM = Shapes.turns(Shapes.box(0, 11, 4, 16, 15, 6)), WALL = Shapes.turns(Shapes.box(0, 0, 4, 16, 24, 6));

    public BoomGateBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(OPEN, false).with(POWERED, false));
    }

    @Override
    protected IntProperty part() {
        return PART;
    }

    @Override
    protected int parts() {
        return 5;
    }

    @Override
    protected Direction grows(BlockState state) {
        return state.get(FACING).rotateYCounterclockwise();
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(OPEN, POWERED);
    }

    private void swing(World world, BlockPos pos, BlockState state, boolean open) {
        if (state.get(OPEN) != open) {
            setAll(world, pos, state, s -> s.with(OPEN, open));
            world.playSound(null, foot(pos, state), open ? SoundEvents.BLOCK_PISTON_EXTEND : SoundEvents.BLOCK_PISTON_CONTRACT, SoundCategory.BLOCKS, 0.4f, 1.5f);
        }
    }

    /** A car honked nearby: up it goes, and down again in a while. */
    public static void honked(World world, BlockPos at) {
        for (BlockPos p : BlockPos.iterateOutwards(at, 8, 3, 8)) {
            BlockState s = world.getBlockState(p);
            if (s.getBlock() instanceof BoomGateBlock gate && s.get(PART) == 0) {
                BlockPos q = p.toImmutable();
                gate.swing(world, q, s, true);
                world.scheduleBlockTick(q, gate, 100);
            }
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(PART) != 0 || !state.get(OPEN) || state.get(POWERED)) {
            return;
        }
        Box way = new Box(pos).union(new Box(pos.offset(grows(state), 4))).expand(0.6, 1, 0.6);
        if (!world.getEntitiesByClass(net.minecraft.entity.Entity.class, way, e -> e instanceof CarEntity || e instanceof com.motorworks.TrailerEntity || e instanceof PlayerEntity).isEmpty()) {
            world.scheduleBlockTick(pos, this, 30);                 // not on somebody's roof
            return;
        }
        swing(world, pos, state, false);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        return Uses.result(use(state, world, pos, player, hand, hit));
    }

    private ActionResult use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!world.isClient) {
            swing(world, pos, state, !state.get(OPEN));
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        if (world.isClient || state.get(PART) != 0) {
            return;
        }
        boolean power = world.isReceivingRedstonePower(pos);
        if (power != state.get(POWERED)) {
            setAll(world, pos, state, s -> s.with(POWERED, power));
            swing(world, pos, world.getBlockState(pos), power);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(PART) == 0 ? POST : state.get(OPEN) ? VoxelShapes.empty() : ARM[state.get(FACING).getHorizontal()];
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(PART) == 0 ? POST_WALL : state.get(OPEN) ? VoxelShapes.empty() : WALL[state.get(FACING).getHorizontal()];
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(PART) == 0 ? new Entity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient && type == ModBlocks.GATE_ENTITY ? (BlockEntityTicker<T>) (BlockEntityTicker<Entity>) (w, p, s, be) -> be.swing(s) : null;
    }

    /** Only there to swing the arm smoothly on the client. */
    public static class Entity extends BlockEntity {
        public float raised = -1, prevRaised;

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlocks.GATE_ENTITY, pos, state);
        }

        void swing(BlockState s) {
            float want = s.get(OPEN) ? 1f : 0f;
            if (raised < 0) {
                raised = want;
            }
            prevRaised = raised;
            raised += MathHelper.clamp(want - raised, -0.07f, 0.07f);
        }
    }
}
