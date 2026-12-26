package com.motorworks.block;

import net.minecraft.storage.WriteView;
import net.minecraft.storage.ReadView;
import com.motorworks.mc.Saves;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryWrapper;
import com.motorworks.CarEntity;
import com.motorworks.fuel.Fuel;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * A charger for the electric cars. Right-click it to plug in the nearest one (and again to unplug it). On its own it
 * trickles; feed it energy from a tech mod (Tech Reborn's energy API) and it charges four times as fast.
 */
public class EvChargerBlock extends TallBlock implements BlockEntityProvider {
    public static final IntProperty PART = IntProperty.of("part", 0, 1);
    public static final BooleanProperty CHARGING = BooleanProperty.of("charging");
    private static final VoxelShape[] LOWER = Shapes.turns(Shapes.box(2.6, 0, 3.6, 13.4, 16, 12.4)), UPPER = Shapes.turns(Shapes.box(3, 0, 4, 13, 13.8, 12));

    public EvChargerBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(CHARGING, false));
    }

    @Override
    protected IntProperty part() {
        return PART;
    }

    @Override
    protected int parts() {
        return 2;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(CHARGING);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return (state.get(PART) == 0 ? LOWER : UPPER)[state.get(FACING).getHorizontalQuarterTurns()];
    }

    @Override
    @SuppressWarnings("deprecation")
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        return use(state, world, pos, player, hand, hit);
    }

    private ActionResult use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!world.isClient() && world.getBlockEntity(foot(pos, state)) instanceof Entity be) {
            player.sendMessage(Text.literal(be.toggle(player)), true);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(PART) == 0 ? new Entity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return !world.isClient() && type == ModBlocks.CHARGER_ENTITY ? (BlockEntityTicker<T>) (BlockEntityTicker<Entity>) (w, p, s, be) -> be.tick((ServerWorld) w, p, s) : null;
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

        String toggle(PlayerEntity player) {
            if (car != null) {
                unplug();
                return "Unplugged";
            }
            Vec3d at = Vec3d.ofCenter(pos);
            CarEntity best = null;
            for (CarEntity c : world.getEntitiesByClass(CarEntity.class, new Box(pos).expand(REACH), c -> c.isElectric() && !c.isRemoved())) {
                if (best == null || c.squaredDistanceTo(at) < best.squaredDistanceTo(at)) {
                    best = c;
                }
            }
            if (best == null) {
                return "Park an electric car next to it first";
            }
            if (best.getFuel() >= best.fuelCapacity() - 0.05) {
                return "Its battery is already full";
            }
            car = best.getUuid();
            carId = best.getId();
            best.setFuelDoorOpen(true);
            world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 0.6f, 1.6f);
            show(true);
            sync();
            return energy >= ENERGY_PER_UNIT ? "Fast charging" : "Charging";
        }

        private void unplug() {
            if (car != null && world instanceof ServerWorld sw && sw.getEntity(car) instanceof CarEntity c) {
                c.setFuelDoorOpen(false);
            }
            car = null;
            carId = -1;
            show(false);
            world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.BLOCKS, 0.6f, 1.6f);
            sync();
        }

        private void show(boolean on) {
            BlockState s = getCachedState();
            if (s.getBlock() instanceof EvChargerBlock b) {
                b.setAll(world, pos, s, st -> st.with(CHARGING, on));
            }
        }

        void tick(ServerWorld world, BlockPos pos, BlockState state) {
            if (car == null) {
                return;
            }
            if (!(world.getEntity(car) instanceof CarEntity c) || c.squaredDistanceTo(Vec3d.ofCenter(pos)) > (REACH + 1.5) * (REACH + 1.5)) {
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
                markDirty();
            }
            c.setFuel(c.getFuel() + Math.min(want, rate));
            if (want <= rate) {
                world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.BLOCKS, 0.7f, 1.5f);
                for (net.minecraft.entity.Entity p : c.getPassengerList()) {
                    if (p instanceof PlayerEntity pl) {
                        pl.sendMessage(Text.literal("Fully charged (" + Fuel.format(c.getFuel()) + ")"), true);
                    }
                }
                unplug();
            }
        }

        @Override
        protected void writeData(WriteView view) {
            NbtCompound nbt = new NbtCompound();
            super.writeData(view);
            nbt.putLong("Energy", energy);
            if (car != null) {
                nbt.put("Car", net.minecraft.util.Uuids.INT_STREAM_CODEC, car);
                nbt.putInt("CarId", carId);
            }
            Saves.close(view, nbt);
        }

        @Override
        protected void readData(ReadView view) {
            NbtCompound nbt = Saves.open(view);
            super.readData(view);
            energy = nbt.getLong("Energy", 0L);
            car = nbt.get("Car", net.minecraft.util.Uuids.INT_STREAM_CODEC).orElse(null);
            carId = nbt.contains("CarId") ? nbt.getInt("CarId", 0) : -1;
        }
    }
}
