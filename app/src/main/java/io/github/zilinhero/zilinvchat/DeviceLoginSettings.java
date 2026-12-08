package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** Opt-in; native device state remains owned by WeChat. */
final class DeviceLoginSettings {
    static final String KEY = "compact_device_login_enabled";
    static boolean enabled(SharedPreferences p) {
        return p != null && p.getBoolean(KEY, false);
    }
    private DeviceLoginSettings() {}
}
