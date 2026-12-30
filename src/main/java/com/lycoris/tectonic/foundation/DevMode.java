package com.lycoris.tectonic.foundation;

import com.lycoris.tectonic.config.TConfigs;

public class DevMode {
    public static boolean isEnabled() {
        try {
            return TConfigs.server().debug.get();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    public static void setEnabled(boolean value) {
        TConfigs.server().debug.set(value);
        TConfigs.server().debug.save();
    }
}
