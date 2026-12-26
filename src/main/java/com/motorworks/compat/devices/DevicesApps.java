package com.motorworks.compat.devices;

import com.motorworks.mc.Ids;
import com.ultreon.devices.api.ApplicationManager;
import com.ultreon.devices.fabric.FabricApplicationRegistration;
import net.minecraft.util.Identifier;

/**
 * Devices Mod (laptop) support: adds the Motorworks Dealer and CD Burner apps to every laptop. Fabric Loader only
 * calls this when the Devices Mod asks for its "devices:application_registration" entrypoints.
 */
public class DevicesApps implements FabricApplicationRegistration {
    @Override
    public void registerApplications() {
        ApplicationManager.registerApplication(Ids.of("motorworks", "dealer"), () -> DealerApp::new, true);
        ApplicationManager.registerApplication(Ids.of("motorworks", "cd_burner"), () -> BurnerApp::new, true);
    }
}
