package com.lycoris.tectonic.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class TClient {
    public final FullscreenMap fullscreenMap;

    TClient(ModConfigSpec.Builder builder) {
        fullscreenMap = new FullscreenMap(builder);
    }

    public static class FullscreenMap {
        public final ModConfigSpec.DoubleValue heatmapNoiseStrength;

        FullscreenMap(ModConfigSpec.Builder builder) {
            builder.push("fullscreen_map");
            heatmapNoiseStrength = builder
                    .comment("Strength of deterministic noise added to heatmap gradients (0.0 = none)")
                    .defineInRange("heatmap_noise_strength", 0.08, 0.0, 0.5);
            builder.pop();
        }
    }
}
