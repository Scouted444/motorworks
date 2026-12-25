package team.reborn.energy.api;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.util.math.Direction;

public interface EnergyStorage {
    BlockApiLookup<EnergyStorage, Direction> SIDED = null;

    default boolean supportsInsertion() {
        return true;
    }

    long insert(long max, TransactionContext tx);

    default boolean supportsExtraction() {
        return true;
    }

    long extract(long max, TransactionContext tx);

    long getAmount();

    long getCapacity();
}
