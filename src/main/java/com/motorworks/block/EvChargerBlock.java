package com.motorworks.block;

import com.motorworks.mc.Saves;
import com.motorworks.CarEntity;
import com.motorworks.fuel.Fuel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A charger for the electric cars. Right-click it to plug in the nearest one (and again to unplug it). On its own it
 * trickles; feed it energy from a tech mod (Tech Reborn's energy API) and it charges four times as fast.
 */
public class EvChargerBlock extends TallBlock implements EntityBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 1);
    public static final BooleanProperty CHARGING = BooleanProperty.create("charging");
    private static final VoxelShape[] LOWER = Boxes.turns(Boxes.box(2.6, 0, 3.6, 13.4, 16, 12.4)), UPPER = Boxes.turns(Boxes.box(3, 0, 4, 13, 13.8, 12));

    public EvChargerBlock(Properties settings) {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(CHARGING, false));
    }

    @Override
    protected IntegerProperty part() {
        return PART;
    }

    @Override
    protected int parts() {
        return 2;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CHARGING);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return (state.getValue(PART) == 0 ? LOWER : UPPER)[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    @SuppressWarnings("deprecation")
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(foot(pos, state)) instanceof Entity be) {
            player.sendOverlayMessage(Component.literal(be.toggle(player)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new Entity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return !world.isClientSide() && type == ModBlocks.CHARGER_ENTITY ? (BlockEntityTicker<T>) (BlockEntityTicker<Entity>) (w, p, s, be) -> be.tick((ServerLevel) w, p, s) : null;
    }

    public static class Entity extends SyncedBlockEntity {
        /** Energy it can hold, and what a unit of charge ("litre") costs. */
        public static final long ENERGY_CAPACITY = 20000, ENERGY_PER_UNIT = 400;
        private static final double SLOW = 0.06, FAST = 0.25, REACH = 5.0;
        public long energy;
        private UUID car;
        private int carId = -1;

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlocks.CHARGER_ENTITY, pos, state);
        }

        /** The entity id of the plugged-in car, or -1. */
        public int getCarId() {
            return carId;
        }

        String toggle(Player player) {
            if (car != null) {
                unplug();
                return "Unplugged";
            }
            Vec3 at = Vec3.atCenterOf(worldPosition);
            CarEntity best = null;
            for (CarEntity c : level.getEntitiesOfClass(CarEntity.class, new AABB(worldPosition).inflate(REACH), c -> c.isElectric() && !c.isRemoved())) {
                if (best == null || c.distanceToSqr(at) < best.distanceToSqr(at)) {
                    best = c;
                }
            }
            if (best == null) {
                return "Park an electric car next to it first";
            }
            if (best.getFuel() >= best.fuelCapacity() - 0.05) {
                return "Its battery is already full";
            }
            car = best.getUUID();
            carId = best.getId();
            best.setFuelDoorOpen(true);
            level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6f, 1.6f);
            show(true);
            sync();
            return energy >= ENERGY_PER_UNIT ? "Fast charging" : "Charging";
        }

        private void unplug() {
            if (car != null && level instanceof ServerLevel sw && sw.getEntity(car) instanceof CarEntity c) {
                c.setFuelDoorOpen(false);
            }
            car = null;
            carId = -1;
            show(false);
            level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6f, 1.6f);
            sync();
        }

        private void show(boolean on) {
            BlockState s = getBlockState();
            if (s.getBlock() instanceof EvChargerBlock b) {
                b.setAll(level, worldPosition, s, st -> st.setValue(CHARGING, on));
            }
        }

        void tick(ServerLevel world, BlockPos pos, BlockState state) {
            if (car == null) {
                return;
            }
            if (!(world.getEntity(car) instanceof CarEntity c) || c.distanceToSqr(Vec3.atCenterOf(pos)) > (REACH + 1.5) * (REACH + 1.5)) {
                unplug();                                           // it drove off: the plug pulls out
                return;
            }
            if (carId != c.getId()) {
                carId = c.getId();
                sync();
            }
            double want = c.fuelCapacity() - c.getFuel(), rate = SLOW;
            long cost = Math.round(FAST * ENERGY_PER_UNIT);
            if (energy >= cost) {
                energy -= cost;
                rate = FAST;
                setChanged();
            }
            c.setFuel(c.getFuel() + Math.min(want, rate));
            if (want <= rate) {
                world.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.7f, 1.5f);
                for (net.minecraft.world.entity.Entity p : c.getPassengers()) {
                    if (p instanceof Player pl) {
                        pl.sendOverlayMessage(Component.literal("Fully charged (" + Fuel.format(c.getFuel()) + ")"));
                    }
                }
                unplug();
            }
        }

        @Override
        protected void saveAdditional(ValueOutput view) {
            CompoundTag nbt = new CompoundTag();
            super.saveAdditional(view);
            nbt.putLong("Energy", energy);
            if (car != null) {
                nbt.store("Car", net.minecraft.core.UUIDUtil.CODEC, car);
                nbt.putInt("CarId", carId);
            }
            Saves.close(view, nbt);
        }

        @Override
        protected void loadAdditional(ValueInput view) {
            CompoundTag nbt = Saves.open(view);
            super.loadAdditional(view);
            energy = nbt.getLongOr("Energy", 0L);
            car = nbt.read("Car", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
            carId = nbt.contains("CarId") ? nbt.getIntOr("CarId", 0) : -1;
        }
    }
}
