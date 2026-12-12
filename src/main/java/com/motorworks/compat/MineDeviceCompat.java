package com.motorworks.compat;

import com.sammy.minedevice.catstore.CatStoreCatalog;

/**
 * MineDevice (phone mod) support, server and client: lists the Motorworks app in the phone's CatStore so it can be
 * installed. Only called when MineDevice is loaded. The app itself is {@code MotorworksPhoneApp} (client).
 */
public final class MineDeviceCompat {
    public static final String APP_ID = "motorworks";

    private MineDeviceCompat() {
    }

    public static void registerCatalog() {
        CatStoreCatalog.register(new CatStoreCatalog.Entry(APP_ID, "Motorworks", "1.0", 1840,
                CatStoreCatalog.Category.LIFESTYLE, 0xFF2E7DFF));
    }
}
