package com.lycoris.tectonic.content.ore.gen;

import com.lycoris.tectonic.config.TConfigs;

import net.minecraft.util.RandomSource;

public final class YieldCalculator {
    private YieldCalculator() {}

    public static float chance(Placement placement) {
        if (!placement.hasOre()) return 0f;
        float floor = TConfigs.server().oreGen.yieldMinimum.get().floatValue();
        if (!placement.cluster()) return floor;
        if (placement.mother()) return 1f;
        float normalized = Math.min(1f, placement.dist() / placement.radius());
        double falloff = TConfigs.server().oreGen.yieldFalloffExponent.get();
        return Math.max(floor, (float) Math.pow(1.0 - normalized, falloff));
    }

    public static YieldOutcome roll(Placement placement, RandomSource random) {
        if (random.nextFloat() < chance(placement)) return YieldOutcome.ORE;
        float roll = random.nextFloat();
        float emptyChance = TConfigs.server().oreGen.missEmptyChance.get().floatValue();
        float junkChance = TConfigs.server().oreGen.missJunkChance.get().floatValue();
        if (roll < emptyChance) return YieldOutcome.EMPTY;
        if (roll < emptyChance + junkChance) return YieldOutcome.JUNK;
        return YieldOutcome.RARE_FIND;
    }

    public enum YieldOutcome { ORE, EMPTY, JUNK, RARE_FIND }
}
