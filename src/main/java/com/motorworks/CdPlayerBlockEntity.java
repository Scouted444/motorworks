package com.motorworks;

import com.motorworks.mc.Saves;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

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
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            BlockState s = level.getBlockState(worldPosition);
            if (!level.isClientSide() && s.getBlock() instanceof CdPlayerBlock && s.getValue(CdPlayerBlock.PLAYING) == this.slot.isEmpty()) {
                level.setBlockAndUpdate(worldPosition, s.setValue(CdPlayerBlock.PLAYING, !this.slot.isEmpty()));
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        CompoundTag nbt = new CompoundTag();
        nbt.putString("Cd", slot);
        Saves.close(view, nbt);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        CompoundTag nbt = Saves.open(view);
        slot = nbt.getStringOr("Cd", "");
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider reg) {
        return saveWithoutMetadata(reg);
    }
}
