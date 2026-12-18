package com.motorworks.mixin;

import com.motorworks.WalkIn;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Standing on an RV floor isn't flying: don't let a server kick you for it. */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerFlyingMixin {
    @Inject(method = "isEntityOnAir", at = @At("HEAD"), cancellable = true, require = 0)
    private void motorworks$standingInVehicle(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (WalkIn.standingOnAny(entity)) {
            cir.setReturnValue(false);
        }
    }
}
