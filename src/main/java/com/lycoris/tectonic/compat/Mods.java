package com.lycoris.tectonic.compat;

import net.neoforged.fml.loading.LoadingModList;

public enum Mods {
    SABLE("sable");

    private final boolean loaded;

    Mods(String id) {
        loaded = LoadingModList.get().getModFileById(id) != null;
    }

    public boolean isLoaded() {
        return loaded;
    }
}
