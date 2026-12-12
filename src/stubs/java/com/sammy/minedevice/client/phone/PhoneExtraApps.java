package com.sammy.minedevice.client.phone;

/** Stub (MineDevice). */
final class PhoneExtraApps {
    static void register(AppDef def) {
    }

    record AppDef(String id, String labelKey, PhoneAppIcons.AppIcon icon, View view) {
    }

    interface View {
        void onOpen(PhoneScreen screen);

        void render(PhoneScreen screen, PhoneCanvas canvas);

        default int backgroundColor(PhoneScreen screen) {
            return 0;
        }

        default boolean back(PhoneScreen screen) {
            return false;
        }
    }
}
