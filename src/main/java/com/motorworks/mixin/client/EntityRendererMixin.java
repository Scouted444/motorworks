package com.motorworks.mixin.client;

import com.motorworks.client.Headlights;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mobs, players and other cars light up in the beams too. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "getBlockLightLevel", at = @At("RETURN"), cancellable = true)
    private void motorworks$headlights(Entity entity, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (Headlights.any()) {
            int mine = (int) Headlights.lightAt(pos.getX(), pos.getY(), pos.getZ());
            if (mine > cir.getReturnValueI()) {
                cir.setReturnValue(Math.min(15, mine));
            }
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void motorworks$whose(Entity entity, EntityRenderState state, float delta, CallbackInfo ci) {
        ((com.motorworks.client.RiderState) state).motorworks$set(entity, delta);
    }
}
