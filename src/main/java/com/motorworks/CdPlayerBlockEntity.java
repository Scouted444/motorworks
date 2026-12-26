package com.motorworks;

import net.minecraft.storage.WriteView;
import net.minecraft.storage.ReadView;
import com.motorworks.mc.Saves;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;

import java.util.function.Consumer;

/** Holds the CD in a CD Player and syncs it to clients, which play it (see client.CarAudio). */
public class CdPlayerBlockEntity extends BlockEntity {
    /** Set by the client: keeps this player's sound running (or stopped) to match its slot. */
    public static Consumer<CdPlayerBlockEntity> clientTick = be -> {
    };
    private String slot = "";

    public CdPlayerBlockEntity(BlockPos pos, BlockState state) {
        super(Motorworks.CD_PLAYER_ENTITY, pos, state);
    }

    public String slot() {
        return slot;
    }

    public void setSlot(String slot) {
        this.slot = slot == null ? "" : slot;
        markDirty();
        if (world != null) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 3);
            BlockState s = world.getBlockState(pos);
            if (!world.isClient() && s.getBlock() instanceof CdPlayerBlock && s.get(CdPlayerBlock.PLAYING) == this.slot.isEmpty()) {
                world.setBlockState(pos, s.with(CdPlayerBlock.PLAYING, !this.slot.isEmpty()));
            }
        }
    }

    @Override
    protected void writeData(WriteView view) {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("Cd", slot);
        Saves.close(view, nbt);
    }

    @Override
    protected void readData(ReadView view) {
        NbtCompound nbt = Saves.open(view);
        slot = nbt.getString("Cd", "");
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup reg) {
        return createNbt(reg);
    }
}
