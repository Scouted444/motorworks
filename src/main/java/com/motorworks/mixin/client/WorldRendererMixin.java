package com.motorworks.mixin.client;

import com.motorworks.client.Headlights;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Headlight beams brighten the blocks they fall on. */
@Mixin(LightCoordsUtil.class)
public abstract class WorldRendererMixin {
    @Inject(method = "getLightCoords(Lnet/minecraft/util/LightCoordsUtil$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("RETURN"), cancellable = true)
    private static void motorworks$headlights(LightCoordsUtil.BrightnessGetter getter, BlockAndLightGetter world, BlockState state, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (Headlights.any() && !state.isSolidRender()) {
            int was = cir.getReturnValueI(), now = Headlights.mix(was, pos);
            if (now != was) {
                cir.setReturnValue(now);
            }
        }
    }
}
