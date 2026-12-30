package com.lycoris.tectonic.content.ore;

import com.lycoris.tectonic.content.ore.gen.Placement;
import com.lycoris.tectonic.content.ore.gen.YieldCalculator;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

public enum Grade {
    BARREN, TRACE, POOR, FAIR, GOOD, MOTHER_LODE;

    private static final float POOR_FROM = 0.2f;
    private static final float FAIR_FROM = 0.4f;
    private static final float GOOD_FROM = 0.65f;

    public static Grade of(Placement placement) {
        if (!placement.cluster()) return BARREN;
        if (placement.mother()) return MOTHER_LODE;
        float chance = YieldCalculator.chance(placement);
        if (chance >= GOOD_FROM) return GOOD;
        if (chance >= FAIR_FROM) return FAIR;
        return chance >= POOR_FROM ? POOR : TRACE;
    }

    public static Grade byName(String name) {
        for (Grade grade : values()) {
            if (grade.name().equals(name)) return grade;
        }
        return BARREN;
    }

    public MutableComponent quality() {
        String key = switch (this) {
            case BARREN, TRACE -> "poor";
            case POOR -> "thin";
            case FAIR -> "fine";
            case GOOD, MOTHER_LODE -> "excellent";
        };
        return Component.translatable("create_tectonic.quality." + key);
    }

    public MutableComponent label() {
        return Component.translatable("create_tectonic.grade." + name().toLowerCase(Locale.ROOT));
    }
}
