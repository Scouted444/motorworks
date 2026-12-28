package com.motorworks.mixin.client;

import com.motorworks.client.Undergrowth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientWorldMixin {
    @Inject(method = "setServerVerifiedBlockState", at = @At("HEAD"))
    private void motorworks$serverBlock(BlockPos pos, BlockState state, int flags, CallbackInfo ci) {
        Undergrowth.serverSaid(pos);
    }
}
