package com.motorworks.compat;

import com.motorworks.block.EvChargerBlock;
import com.motorworks.block.ModBlocks;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import team.reborn.energy.api.EnergyStorage;

/**
 * Lets energy mods power the EV Charger. Only loaded when Team Reborn's Energy API is there, which every Fabric energy
 * mod brings along (Tech Reborn, Modern Industrialization, Energized Power, Powah, Create Crafts and Additions...).
 */
public final class EnergyCompat {
    private EnergyCompat() {
    }

    public static void register() {
        EnergyStorage.SIDED.registerForBlocks((world, pos, state, be, side) ->
                world.getBlockEntity(ModBlocks.CHARGER.foot(pos, state)) instanceof EvChargerBlock.Entity e ? new Charger(e) : null, ModBlocks.CHARGER);
    }

    private static final class Charger extends SnapshotParticipant<Long> implements EnergyStorage {
        private final EvChargerBlock.Entity be;

        Charger(EvChargerBlock.Entity be) {
            this.be = be;
        }

        @Override
        public long insert(long max, TransactionContext tx) {
            long in = Math.max(0, Math.min(max, getCapacity() - be.energy));
            if (in > 0) {
                updateSnapshots(tx);
                be.energy += in;
            }
            return in;
        }

        @Override
        public boolean supportsExtraction() {
            return false;
        }

        @Override
        public long extract(long max, TransactionContext tx) {
            return 0;
        }

        @Override
        public long getAmount() {
            return be.energy;
        }

        @Override
        public long getCapacity() {
            return EvChargerBlock.Entity.ENERGY_CAPACITY;
        }

        @Override
        protected Long createSnapshot() {
            return be.energy;
        }

        @Override
        protected void readSnapshot(Long energy) {
            be.energy = energy;
        }

        @Override
        protected void onFinalCommit() {
            be.setChanged();
        }
    }
}
