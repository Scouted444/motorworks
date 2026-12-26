package com.motorworks.fuel;

import com.motorworks.Motorworks;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;

/** What right-clicking a tank or drum does with whatever is in your hand. */
public final class FuelUse {
    private FuelUse() {
    }

    /**
     * Server: pours what's held into the store, or draws from it into an empty bucket or gas can. Works with buckets and
     * tanks from other mods as long as what's in them is a fuel. Returns a message for the player, or null if the item
     * has nothing to do with fuel.
     */
    public static String hand(Level world, BlockPos pos, Player player, InteractionHand hand, FuelStore store) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.BUCKET)) {
            if (store.getFuel() < Fuel.PER_BUCKET) {
                return "Not enough fuel in there for a bucket (" + (int) Fuel.PER_BUCKET + " L)";
            }
            store.drain(Fuel.PER_BUCKET);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            player.getInventory().placeItemBackInInventory(new ItemStack(Motorworks.GASOLINE_BUCKET), net.minecraft.util.Prediction.SERVER_ONLY);
            world.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8f, 0.9f);
            return "";
        }
        if (held.getItem() instanceof GasCanItem) {
            double in = GasCanItem.fuel(held);
            if (in > 0.05 && !(player.isShiftKeyDown() && store.getFuel() > 0)) {      // pour it in (sneak to fill the can instead)
                double poured = store.fill(in);
                GasCanItem.setFuel(held, in - poured);
                world.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8f, 0.9f);
            } else {
                GasCanItem.setFuel(held, in + store.drain(GasCanItem.CAPACITY - in));
                world.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8f, 0.9f);
            }
            return "";
        }
        double each = Fuel.litres(held);
        if (each > 0) {                                         // the whole stack goes in (as much as fits)
            int n = (int) Math.min(held.getCount(), Math.floor(store.space() / each + 1e-6));
            if (n <= 0) {
                return "It's full";
            }
            net.minecraft.world.item.ItemStackTemplate left = held.getItem().getCraftingRemainder();
            ItemStack rest = left == null ? ItemStack.EMPTY : left.create();    // a gasoline bucket leaves a bucket
            store.fill(each * n);
            if (!player.getAbilities().instabuild) {
                held.shrink(n);
                if (!rest.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(rest.copyWithCount(n), net.minecraft.util.Prediction.SERVER_ONLY);
                }
            }
            world.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6f, 0.7f);
            return "";
        }
        // anything else that holds a fluid: other mods' fuel buckets, canisters and portable tanks
        Storage<FluidVariant> from = ContainerItemContext.forPlayerInteraction(player, hand).find(FluidStorage.ITEM);
        if (from != null) {
            long moved = StorageUtil.move(from, new FuelFluid(store), v -> Fuel.quality(v.getFluid()) > 0, Long.MAX_VALUE, null);
            if (moved > 0) {
                world.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8f, 0.9f);
                return "";
            }
        }
        return null;
    }
}
