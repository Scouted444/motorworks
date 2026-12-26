package com.motorworks.block;

import com.motorworks.CarEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** The middle of a lit showroom turntable, wide enough for a car. Turns whatever's parked on it; redstone stops it. */
public class TurntableBlock extends Block implements BlockEntityProvider {
    public static final BooleanProperty POWERED = Properties.POWERED;
    private static final VoxelShape SHAPE = Shapes.box(0, 0, 0, 16, 2, 16);
    public static final float SPEED = 0.8f;

    public TurntableBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(POWERED, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(POWERED, ctx.getWorld().isReceivingRedstonePower(ctx.getBlockPos()));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation from, boolean notify) {
        boolean p = world.isReceivingRedstonePower(pos);
        if (!world.isClient() && p != state.get(POWERED)) {
            world.setBlockState(pos, state.with(POWERED, p), Block.NOTIFY_LISTENERS);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return type == ModBlocks.TURNTABLE_ENTITY ? (BlockEntityTicker<T>) (BlockEntityTicker<Entity>) (w, p, s, be) -> be.tick(w, p, s) : null;
    }

    public static class Entity extends BlockEntity {
        public float angle, prevAngle;

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlocks.TURNTABLE_ENTITY, pos, state);
        }

        void tick(World world, BlockPos pos, BlockState state) {
            prevAngle = angle;
            if (state.get(POWERED)) {
                return;
            }
            angle += SPEED;
            if (angle >= 360f) {
                angle -= 360f;
                prevAngle -= 360f;
            }
            if (!world.isClient()) {
                CarEntity car = CarLiftBlock.carOver(world, pos, 0.5);
                if (car != null) {
                    car.turnWith(pos.getX() + 0.5, pos.getY() + 0.125, pos.getZ() + 0.5, SPEED);
                }
            }
        }
    }
}
