package com.motorworks.block;

import com.motorworks.mc.Saves;
import com.motorworks.CarEntity;
import com.motorworks.ModSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A scissor lift set in the garage floor. Park over it, get out and right-click it (or give it a redstone signal): it
 * raises the car to working height and puts its mechanics right while it's up there.
 */
public class CarLiftBlock extends Block implements EntityBlock {
    public static final BooleanProperty RAISED = BooleanProperty.create("raised");
    private static final VoxelShape SHAPE = Boxes.box(1, 0, 1, 15, 2.6, 15);
    /** How high it lifts, blocks; and condition mended per tick. */
    public static final double HEIGHT = 1.7, STEP = 0.035;
    private static final float MEND = 0.12f;

    public CarLiftBlock(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(RAISED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RAISED);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    static CarEntity carOver(Level world, BlockPos pos, double up) {
        List<CarEntity> cars = world.getEntitiesOfClass(CarEntity.class, new AABB(pos).inflate(1.4, 0.3, 1.4).expandTowards(0, up + 0.5, 0),
                c -> !c.isVehicle() && !c.isPassenger() && !c.getCarType().isBoat() && Math.abs(c.getX() - pos.getX() - 0.5) < 1.3 && Math.abs(c.getZ() - pos.getZ() - 0.5) < 1.3);
        return cars.isEmpty() ? null : cars.get(0);
    }

    private void set(Level world, BlockPos pos, BlockState state, boolean up, Player who) {
        if (up == state.getValue(RAISED)) {
            return;
        }
        if (up && carOver(world, pos, 0) == null) {
            if (who != null) {
                who.sendOverlayMessage(Component.literal("Park a car over the lift and get out first"));
            }
            return;
        }
        world.setBlock(pos, state.setValue(RAISED, up), Block.UPDATE_ALL);
        world.playSound(null, pos, up ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.6f, 0.6f);
    }

    /** For clicking the lifted car (or its platform) as well as the lift itself. */
    public static boolean toggleUnder(CarEntity car, Player player) {
        Level world = car.level();
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(car.getX() - 1.3, car.getY() - 2.2, car.getZ() - 1.3), BlockPos.containing(car.getX() + 1.3, car.getY(), car.getZ() + 1.3))) {
            BlockState s = world.getBlockState(p);
            if (s.getBlock() instanceof CarLiftBlock lift && s.getValue(RAISED)) {
                if (!world.isClientSide()) {
                    lift.set(world, p.immutable(), s, false, player);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!world.isClientSide()) {
            set(world, pos, state, !state.getValue(RAISED), player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation from, boolean notify) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof Entity be) {
            boolean power = world.hasNeighborSignal(pos);
            if (power != be.powered) {
                be.powered = power;
                set(world, pos, state, power, null);
            }
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return type == ModBlocks.LIFT_ENTITY ? (BlockEntityTicker<T>) (BlockEntityTicker<Entity>) (w, p, s, be) -> be.tick(w, p, s) : null;
    }

    public static class Entity extends SyncedBlockEntity {
        /** How far up the platform is, blocks. Both sides work it out from the block state. */
        public double lift, prevLift;
        /** Which way the car is pointing, for lining the platform up with it. */
        public float yaw;
        boolean powered;
        private boolean mending;

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlocks.LIFT_ENTITY, pos, state);
        }

        void tick(Level world, BlockPos pos, BlockState state) {
            prevLift = lift;
            lift = Math.clamp(lift + (state.getValue(RAISED) ? STEP : -STEP), 0, HEIGHT);
            if (world.isClientSide()) {
                return;
            }
            if (lift <= 0) {
                return;
            }
            CarEntity car = carOver(world, pos, lift);
            if (car == null) {
                if (state.getValue(RAISED)) {                            // it's been picked up or driven off: come down
                    world.setBlock(pos, state.setValue(RAISED, false), Block.UPDATE_ALL);
                }
                return;
            }
            if (Math.abs(Mth.wrapDegrees(car.getYRot() - yaw)) > 1) {
                yaw = car.getYRot();
                sync();
            }
            car.hoistAt(pos.getX() + 0.5, pos.getY() + Math.max(0.1625, lift), pos.getZ() + 0.5);
            if (state.getValue(RAISED) && lift >= HEIGHT - 0.01 && car.getCondition() < 100f) {
                mending = true;
                car.setCondition(car.getCondition() + MEND);
                if (world.getGameTime() % 24 == 0) {
                    world.playSound(null, pos, ModSounds.RATCHET, SoundSource.BLOCKS, 0.5f, 0.9f + world.getRandom().nextFloat() * 0.3f);
                    Vec3 c = car.position();
                    ((ServerLevel) world).sendParticles(ParticleTypes.CRIT, c.x, c.y + 0.3, c.z, 5, 0.6, 0.1, 0.6, 0.1);
                }
                if (car.getCondition() >= 100f) {
                    mending = false;
                    world.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.7f, 1.4f);
                }
            }
        }

        public boolean isMending() {
            return mending;
        }

        @Override
        protected void saveAdditional(ValueOutput view) {
            CompoundTag nbt = new CompoundTag();
            super.saveAdditional(view);
            nbt.putDouble("Lift", lift);
            nbt.putFloat("Yaw", yaw);
            nbt.putBoolean("Powered", powered);
            Saves.close(view, nbt);
        }

        @Override
        protected void loadAdditional(ValueInput view) {
            CompoundTag nbt = Saves.open(view);
            super.loadAdditional(view);
            if (level == null || !level.isClientSide() || lift == 0) {
                lift = nbt.getDoubleOr("Lift", 0.0);
            }
            yaw = nbt.getFloatOr("Yaw", 0f);
            powered = nbt.getBooleanOr("Powered", false);
        }
    }
}
