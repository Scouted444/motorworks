package com.motorworks.mixin.devices;

import com.motorworks.client.GitWebRevival;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Devices Mod GitWeb: sends each address to the archive that still has its pages. */
@Pseudo
@Mixin(targets = "com.ultreon.devices.util.SiteRegistration", remap = false)
public abstract class SiteRegistrationMixin {
    @Inject(method = "getURL", at = @At("RETURN"), cancellable = true, remap = false)
    private static void motorworks$route(String website, CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(GitWebRevival.route(website, cir.getReturnValue()));
    }
}
