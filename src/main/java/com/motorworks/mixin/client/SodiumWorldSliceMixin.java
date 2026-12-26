package com.motorworks.mixin.client;

import com.motorworks.client.Headlights;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import net.minecraft.world.LightType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The same for Sodium's chunk builder, when that mod is installed (method_8314 is getLightLevel). */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice", remap = false)
public abstract class SodiumWorldSliceMixin {
    @Inject(method = {"method_8314", "getLightLevel"}, at = @At("RETURN"), cancellable = true, remap = false, require = 0, expect = 0)
    private void motorworks$headlights(LightType type, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (type == LightType.BLOCK && Headlights.any()) {
            int was = cir.getReturnValueI(), now = Headlights.level(was, (BlockRenderView) this, pos);
            if (now != was) {
                cir.setReturnValue(now);
            }
        }
    }
}
