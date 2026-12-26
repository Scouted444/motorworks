package com.motorworks.fuel;

import com.motorworks.mc.Data;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import com.motorworks.Motorworks;

/**
 * A big 2x2x2 fuel tank. It's eight blocks: part 0 (the bottom north-west corner) holds the fuel and draws the whole
 * tank; the others are solid but invisible. Breaking any part takes the whole tank down and gives the item back with
 * its fuel still inside.
 */
public class FuelTankBlock extends BaseEntityBlock implements WorldlyContainerHolder {
    /** Which of the 8 blocks this is: x + 2z + 4y offset from part 0. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 7);

    public FuelTankBlock(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    public static BlockPos master(BlockPos pos, BlockState state) {
        int p = state.getValue(PART);
        return pos.offset(-(p & 1), -((p >> 2) & 1), -((p >> 1) & 1));
    }

    private static BlockPos part(BlockPos master, int p) {
        return master.offset(p & 1, (p >> 2) & 1, (p >> 1) & 1);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        Level world = ctx.getLevel();
        // try the four ways the 2x2 footprint can sit around the clicked block, starting towards where you're looking
        int fx = ctx.getNearestLookingDirection().getStepX() >= 0 ? 1 : -1, fz = ctx.getNearestLookingDirection().getStepZ() >= 0 ? 1 : -1;
        int[][] tries = {{fx, fz}, {-fx, fz}, {fx, -fz}, {-fx, -fz}};
        for (int[] t : tries) {
            BlockPos min = new BlockPos(Math.min(pos.getX(), pos.getX() + t[0]), pos.getY(), Math.min(pos.getZ(), pos.getZ() + t[1]));
            boolean free = true;
            for (int p = 0; p < 8 && free; p++) {
                BlockPos q = part(min, p);
                free = q.equals(pos) || world.getBlockState(q).canBeReplaced(ctx);
            }
            if (free && world.isInWorldBounds(min.above())) {
                int idx = (pos.getX() - min.getX()) + 2 * (pos.getZ() - min.getZ());
                return defaultBlockState().setValue(PART, idx);
            }
        }
        return null;                                    // no room for a 2x2x2 tank here
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        BlockPos min = master(pos, state);
        for (int p = 0; p < 8; p++) {
            BlockPos q = part(min, p);
            if (!q.equals(pos)) {
                world.setBlock(q, defaultBlockState().setValue(PART, p), Block.UPDATE_ALL);
            }
        }
        if (!world.isClientSide() && Data.of(stack) != null && world.getBlockEntity(min) instanceof FuelTankBlockEntity be) {
            be.setFuel(Data.of(stack).getDoubleOr("Fuel", 0.0));
        }
    }

    @Override
    public BlockState playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        if (!world.isClientSide() && !player.getAbilities().instabuild) {
            ItemStack drop = new ItemStack(Motorworks.FUEL_TANK);
            if (world.getBlockEntity(master(pos, state)) instanceof FuelTankBlockEntity be && be.getFuel() > 0) {
                Data.putDouble(drop, "Fuel", be.getFuel());
            }
            Block.popResource(world, pos, drop);
        }
        return super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        if (!world.getBlockState(pos).is(this)) {
            BlockPos min = master(pos, state);
            for (int p = 0; p < 8; p++) {
                BlockPos q = part(min, p);
                if (!q.equals(pos) && world.getBlockState(q).is(this) && master(q, world.getBlockState(q)).equals(min)) {
                    world.removeBlock(q, false);
                }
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
            return InteractionResult.PASS;                   // the tool handles linking
        }
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(world.getBlockEntity(master(pos, state)) instanceof FuelTankBlockEntity tank)) {
            return InteractionResult.PASS;
        }
        String said = FuelUse.hand(world, pos, player, hand, tank);
        if (said != null && !said.isEmpty()) {
            player.sendOverlayMessage(Component.literal(said));
            return InteractionResult.SUCCESS;
        }
        player.sendOverlayMessage(Component.literal("Fuel tank: " + Fuel.format(tank.getFuel()) + " / " + (int) FuelTankBlockEntity.CAPACITY
                + " L   (fill it with Fuel, Blocks of Fuel or Gasoline)"));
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
        return world.getBlockEntity(master(pos, state)) instanceof FuelTankBlockEntity be ? be.comparator() : 0;
    }

    @Override
    public WorldlyContainer getContainer(BlockState state, LevelAccessor world, BlockPos pos) {
        return world.getBlockEntity(master(pos, state)) instanceof FuelTankBlockEntity be ? be : null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new FuelTankBlockEntity(pos, state) : null;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;                   // the whole tank is drawn by part 0's renderer
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, Motorworks.FUEL_TANK_ENTITY, FuelTankBlockEntity::tick);
    }
}
