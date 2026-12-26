package com.motorworks.block;

import com.motorworks.CarEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The middle of a lit showroom turntable, wide enough for a car. Turns whatever's parked on it; redstone stops it. */
public class TurntableBlock extends Block implements EntityBlock {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape SHAPE = Boxes.box(0, 0, 0, 16, 2, 16);
    public static final float SPEED = 0.8f;

    public TurntableBlock(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(POWERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation from, boolean notify) {
        boolean p = world.hasNeighborSignal(pos);
        if (!world.isClientSide() && p != state.getValue(POWERED)) {
            world.setBlock(pos, state.setValue(POWERED, p), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return type == ModBlocks.TURNTABLE_ENTITY ? (BlockEntityTicker<T>) (BlockEntityTicker<Entity>) (w, p, s, be) -> be.tick(w, p, s) : null;
    }

    public static class Entity extends BlockEntity {
        public float angle, prevAngle;

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlocks.TURNTABLE_ENTITY, pos, state);
        }

        void tick(Level world, BlockPos pos, BlockState state) {
            prevAngle = angle;
            if (state.getValue(POWERED)) {
                return;
            }
            angle += SPEED;
            if (angle >= 360f) {
                angle -= 360f;
                prevAngle -= 360f;
            }
            if (!world.isClientSide()) {
                CarEntity car = CarLiftBlock.carOver(world, pos, 0.5);
                if (car != null) {
                    car.turnWith(pos.getX() + 0.5, pos.getY() + 0.125, pos.getZ() + 0.5, SPEED);
                }
            }
        }
    }
}
