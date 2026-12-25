package com.motorworks.fuel;

import com.motorworks.Motorworks;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

/**
 * A tank or drum as other mods' pipes, pumps and buckets see it (Fabric's Transfer API, which Create, Modern
 * Industrialization, Tech Reborn, AE2 and practically every tech mod speak). Any fuel in the motorworks:fuel tags goes
 * in; gasoline comes out.
 */
public final class FuelFluid extends SnapshotParticipant<Double> implements SingleSlotStorage<FluidVariant> {
    /** Droplets in a litre: a bucket is 20 L. */
    public static final double PER_LITRE = FluidConstants.BUCKET / Fuel.PER_BUCKET;
    private final FuelStore store;

    public FuelFluid(FuelStore store) {
        this.store = store;
    }

    @Override
    public long insert(FluidVariant fluid, long max, TransactionContext tx) {
        double q = Fuel.quality(fluid.getFluid());
        if (q <= 0 || max <= 0) {
            return 0;
        }
        long fits = (long) Math.floor(store.space() / q * PER_LITRE + 1e-6), take = Math.min(max, fits);
        if (take <= 0) {
            return 0;
        }
        updateSnapshots(tx);
        store.setFuel(store.getFuel() + take / PER_LITRE * q);
        return take;
    }

    @Override
    public long extract(FluidVariant fluid, long max, TransactionContext tx) {
        if (!fluid.isOf(Motorworks.GASOLINE) || max <= 0) {
            return 0;
        }
        long give = Math.min(max, getAmount());
        if (give <= 0) {
            return 0;
        }
        updateSnapshots(tx);
        store.setFuel(store.getFuel() - give / PER_LITRE);
        return give;
    }

    @Override
    public boolean isResourceBlank() {
        return getAmount() <= 0;
    }

    @Override
    public FluidVariant getResource() {
        return isResourceBlank() ? FluidVariant.blank() : FluidVariant.of(Motorworks.GASOLINE);
    }

    @Override
    public long getAmount() {
        return (long) Math.floor(store.getFuel() * PER_LITRE + 1e-3);
    }

    @Override
    public long getCapacity() {
        return Math.round(store.fuelCapacity() * PER_LITRE);
    }

    @Override
    protected Double createSnapshot() {
        return store.getFuel();
    }

    @Override
    protected void readSnapshot(Double fuel) {
        store.setFuel(fuel);
    }
}
