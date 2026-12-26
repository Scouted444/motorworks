package com.motorworks.block;

import net.minecraft.storage.WriteView;
import net.minecraft.storage.ReadView;
import com.motorworks.mc.Saves;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryWrapper;
import com.motorworks.CarEntity;
import com.motorworks.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.List;

/**
 * A scissor lift set in the garage floor. Park over it, get out and right-click it (or give it a redstone signal): it
 * raises the car to working height and puts its mechanics right while it's up there.
 */
public class CarLiftBlock extends Block implements BlockEntityProvider {
    public static final BooleanProperty RAISED = BooleanProperty.of("raised");
    private static final VoxelShape SHAPE = Shapes.box(1, 0, 1, 15, 2.6, 15);
    /** How high it lifts, blocks; and condition mended per tick. */
    public static final double HEIGHT = 1.7, STEP = 0.035;
    private static final float MEND = 0.12f;

    public CarLiftBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(RAISED, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(RAISED);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    static CarEntity carOver(World world, BlockPos pos, double up) {
        List<CarEntity> cars = world.getEntitiesByClass(CarEntity.class, new Box(pos).expand(1.4, 0.3, 1.4).stretch(0, up + 0.5, 0),
                c -> !c.hasPassengers() && !c.hasVehicle() && !c.getCarType().isBoat() && Math.abs(c.getX() - pos.getX() - 0.5) < 1.3 && Math.abs(c.getZ() - pos.getZ() - 0.5) < 1.3);
        return cars.isEmpty() ? null : cars.get(0);
    }

    private void set(World world, BlockPos pos, BlockState state, boolean up, PlayerEntity who) {
        if (up == state.get(RAISED)) {
            return;
        }
        if (up && carOver(world, pos, 0) == null) {
            if (who != null) {
                who.sendMessage(Text.literal("Park a car over the lift and get out first"), true);
            }
            return;
        }
        world.setBlockState(pos, state.with(RAISED, up), Block.NOTIFY_ALL);
        world.playSound(null, pos, up ? SoundEvents.BLOCK_PISTON_EXTEND : SoundEvents.BLOCK_PISTON_CONTRACT, SoundCategory.BLOCKS, 0.6f, 0.6f);
    }

    /** For clicking the lifted car (or its platform) as well as the lift itself. */
    public static boolean toggleUnder(CarEntity car, PlayerEntity player) {
        World world = car.getEntityWorld();
        for (BlockPos p : BlockPos.iterate(BlockPos.ofFloored(car.getX() - 1.3, car.getY() - 2.2, car.getZ() - 1.3), BlockPos.ofFloored(car.getX() + 1.3, car.getY(), car.getZ() + 1.3))) {
            BlockState s = world.getBlockState(p);
            if (s.getBlock() instanceof CarLiftBlock lift && s.get(RAISED)) {
                if (!world.isClient()) {
                    lift.set(world, p.toImmutable(), s, false, player);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private ActionResult use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!world.isClient()) {
            set(world, pos, state, !state.get(RAISED), player);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation from, boolean notify) {
        if (!world.isClient() && world.getBlockEntity(pos) instanceof Entity be) {
            boolean power = world.isReceivingRedstonePower(pos);
            if (power != be.powered) {
                be.powered = power;
                set(world, pos, state, power, null);
            }
        }
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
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

        void tick(World world, BlockPos pos, BlockState state) {
            prevLift = lift;
            lift = MathHelper.clamp(lift + (state.get(RAISED) ? STEP : -STEP), 0, HEIGHT);
            if (world.isClient()) {
                return;
            }
            if (lift <= 0) {
                return;
            }
            CarEntity car = carOver(world, pos, lift);
            if (car == null) {
                if (state.get(RAISED)) {                            // it's been picked up or driven off: come down
                    world.setBlockState(pos, state.with(RAISED, false), Block.NOTIFY_ALL);
                }
                return;
            }
            if (Math.abs(MathHelper.wrapDegrees(car.getYaw() - yaw)) > 1) {
                yaw = car.getYaw();
                sync();
            }
            car.hoistAt(pos.getX() + 0.5, pos.getY() + Math.max(0.1625, lift), pos.getZ() + 0.5);
            if (state.get(RAISED) && lift >= HEIGHT - 0.01 && car.getCondition() < 100f) {
                mending = true;
                car.setCondition(car.getCondition() + MEND);
                if (world.getTime() % 24 == 0) {
                    world.playSound(null, pos, ModSounds.RATCHET, SoundCategory.BLOCKS, 0.5f, 0.9f + world.random.nextFloat() * 0.3f);
                    Vec3d c = car.getEntityPos();
                    ((ServerWorld) world).spawnParticles(ParticleTypes.CRIT, c.x, c.y + 0.3, c.z, 5, 0.6, 0.1, 0.6, 0.1);
                }
                if (car.getCondition() >= 100f) {
                    mending = false;
                    world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 0.7f, 1.4f);
                }
            }
        }

        public boolean isMending() {
            return mending;
        }

        @Override
        protected void writeData(WriteView view) {
            NbtCompound nbt = new NbtCompound();
            super.writeData(view);
            nbt.putDouble("Lift", lift);
            nbt.putFloat("Yaw", yaw);
            nbt.putBoolean("Powered", powered);
            Saves.close(view, nbt);
        }

        @Override
        protected void readData(ReadView view) {
            NbtCompound nbt = Saves.open(view);
            super.readData(view);
            if (world == null || !world.isClient() || lift == 0) {
                lift = nbt.getDouble("Lift", 0.0);
            }
            yaw = nbt.getFloat("Yaw", 0f);
            powered = nbt.getBoolean("Powered", false);
        }
    }
}
