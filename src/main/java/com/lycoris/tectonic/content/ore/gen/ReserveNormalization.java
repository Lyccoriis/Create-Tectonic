package com.lycoris.tectonic.content.ore.gen;

import com.lycoris.tectonic.content.ore.ClientOreTable;
import com.lycoris.tectonic.content.ore.OreDefinition;

public final class ReserveNormalization {
    private ReserveNormalization() {}

    private static final int FALLBACK_MIN = 0;
    private static final int FALLBACK_MAX = 500;

    public static float normalize(String oreType, int reserve) {
        int minReserve = FALLBACK_MIN;
        int maxReserve = FALLBACK_MAX;

        if (oreType != null) {
            OreDefinition entry = ClientOreTable.get().byItem(oreType);
            if (entry != null) {
                minReserve = entry.minReserve();
                maxReserve = entry.maxReserve();
            }
        }

        if (maxReserve <= minReserve) {
            return reserve > minReserve ? 1.0f : 0.0f;
        }

        float ratio = (reserve - minReserve) / (float) (maxReserve - minReserve);
        return Math.max(0.0f, Math.min(1.0f, ratio));
    }
}