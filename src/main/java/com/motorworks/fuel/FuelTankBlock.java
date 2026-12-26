package com.motorworks.fuel;

import com.motorworks.mc.Uses;
import net.minecraft.util.ItemActionResult;
import com.motorworks.mc.Data;
import com.motorworks.Motorworks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.InventoryProvider;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

/**
 * A big 2x2x2 fuel tank. It's eight blocks: part 0 (the bottom north-west corner) holds the fuel and draws the whole
 * tank; the others are solid but invisible. Breaking any part takes the whole tank down and gives the item back with
 * its fuel still inside.
 */
public class FuelTankBlock extends BlockWithEntity implements InventoryProvider {
    @Override
    protected com.mojang.serialization.MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(s -> this);
    }

    /** Which of the 8 blocks this is: x + 2z + 4y offset from part 0. */
    public static final IntProperty PART = IntProperty.of("part", 0, 7);

    public FuelTankBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(PART, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    public static BlockPos master(BlockPos pos, BlockState state) {
        int p = state.get(PART);
        return pos.add(-(p & 1), -((p >> 2) & 1), -((p >> 1) & 1));
    }

    private static BlockPos part(BlockPos master, int p) {
        return master.add(p & 1, (p >> 2) & 1, (p >> 1) & 1);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        World world = ctx.getWorld();
        // try the four ways the 2x2 footprint can sit around the clicked block, starting towards where you're looking
        int fx = ctx.getPlayerLookDirection().getOffsetX() >= 0 ? 1 : -1, fz = ctx.getPlayerLookDirection().getOffsetZ() >= 0 ? 1 : -1;
        int[][] tries = {{fx, fz}, {-fx, fz}, {fx, -fz}, {-fx, -fz}};
        for (int[] t : tries) {
            BlockPos min = new BlockPos(Math.min(pos.getX(), pos.getX() + t[0]), pos.getY(), Math.min(pos.getZ(), pos.getZ() + t[1]));
            boolean free = true;
            for (int p = 0; p < 8 && free; p++) {
                BlockPos q = part(min, p);
                free = q.equals(pos) || world.getBlockState(q).canReplace(ctx);
            }
            if (free && world.isInBuildLimit(min.up())) {
                int idx = (pos.getX() - min.getX()) + 2 * (pos.getZ() - min.getZ());
                return getDefaultState().with(PART, idx);
            }
        }
        return null;                                    // no room for a 2x2x2 tank here
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        BlockPos min = master(pos, state);
        for (int p = 0; p < 8; p++) {
            BlockPos q = part(min, p);
            if (!q.equals(pos)) {
                world.setBlockState(q, getDefaultState().with(PART, p), Block.NOTIFY_ALL);
            }
        }
        if (!world.isClient && Data.of(stack) != null && world.getBlockEntity(min) instanceof FuelTankBlockEntity be) {
            be.setFuel(Data.of(stack).getDouble("Fuel"));
        }
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient && !player.getAbilities().creativeMode) {
            ItemStack drop = new ItemStack(Motorworks.FUEL_TANK);
            if (world.getBlockEntity(master(pos, state)) instanceof FuelTankBlockEntity be && be.getFuel() > 0) {
                Data.putDouble(drop, "Fuel", be.getFuel());
            }
            Block.dropStack(world, pos, drop);
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock())) {
            BlockPos min = master(pos, state);
            for (int p = 0; p < 8; p++) {
                BlockPos q = part(min, p);
                if (!q.equals(pos) && world.getBlockState(q).isOf(this) && master(q, world.getBlockState(q)).equals(min)) {
                    world.removeBlock(q, false);
                }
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
            return ActionResult.PASS;                   // the tool handles linking
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        if (!(world.getBlockEntity(master(pos, state)) instanceof FuelTankBlockEntity tank)) {
            return ActionResult.PASS;
        }
        String said = FuelUse.hand(world, pos, player, hand, tank);
        if (said != null && !said.isEmpty()) {
            player.sendMessage(Text.literal(said), true);
            return ActionResult.SUCCESS;
        }
        player.sendMessage(Text.literal("Fuel tank: " + Fuel.format(tank.getFuel()) + " / " + (int) FuelTankBlockEntity.CAPACITY
                + " L   (fill it with Fuel, Blocks of Fuel or Gasoline)"), true);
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
        return world.getBlockEntity(master(pos, state)) instanceof FuelTankBlockEntity be ? be.comparator() : 0;
    }

    @Override
    public SidedInventory getInventory(BlockState state, WorldAccess world, BlockPos pos) {
        return world.getBlockEntity(master(pos, state)) instanceof FuelTankBlockEntity be ? be : null;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(PART) == 0 ? new FuelTankBlockEntity(pos, state) : null;
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.INVISIBLE;                   // the whole tank is drawn by part 0's renderer
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : validateTicker(type, Motorworks.FUEL_TANK_ENTITY, FuelTankBlockEntity::tick);
    }
}
