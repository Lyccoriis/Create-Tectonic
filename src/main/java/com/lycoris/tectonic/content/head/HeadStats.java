package com.lycoris.tectonic.content.head;

import com.lycoris.tectonic.config.TConfigs;

public record HeadStats(
        HeadSpec spec,
        int durability,
        boolean wears,
        double cycleMultiplier,
        double stressMultiplier,
        FortuneRoll fortune,
        double extraReserveChance,
        MechanicalStats mechanical,
        PneumaticStats pneumatic) {
    public record MechanicalStats(double speedMultiplier, double resistanceMultiplier,
                                  double silkChance, FortuneRoll fortune, double stressImpact) {
    }

    public record PneumaticStats(float speedMultiplier, float silkChance, float airSaveChance,
                                 int aoeSize, FortuneRoll fortune) {
    }

    public int maxDurability() {
        if (!TConfigs.serverLoaded()) return durability;
        double scaled = durability * TConfigs.server().drills.headDurabilityMultiplier.get();
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, Math.round(scaled)));
    }

    public HeadTier tier() {
        return spec.tier();
    }
}
