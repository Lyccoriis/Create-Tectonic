package com.lycoris.tectonic.content.head;

import com.lycoris.tectonic.content.head.HeadStats.MechanicalStats;
import com.lycoris.tectonic.content.head.HeadStats.PneumaticStats;

import java.util.HashMap;
import java.util.Map;

public final class HeadStatTable {
    public static final double MECHANICAL_STRESS = 4;
    private static final double MECHANICAL_OBSIDIAN_STRESS = 6;
    private static final float[] PNEUMATIC_MAIN_SPEED = {1.25f, 1.50f, 1.75f, 2.00f};
    private static final float[] PNEUMATIC_SILK = {0.10f, 0.20f, 0.70f, 1.00f};
    private static final float[] PNEUMATIC_AIR_SAVE = {0.02f, 0.05f, 0.15f, 0.20f};
    private static final int[][] PNEUMATIC_AMETHYST = {{90, 10, 0, 0}, {50, 25, 25, 0}, {40, 20, 20, 20}, {25, 25, 25, 25}};
    private static final float PNEUMATIC_OBSIDIAN_SPEED = 0.85f;
    private static final int MECHANICAL_MAIN_FORTUNE_TRIES = 3;

    private static final Map<HeadSpec, HeadStats> ENTRIES = build();

    private HeadStatTable() {}

    public static HeadStats get(HeadSpec spec) {
        return ENTRIES.get(spec);
    }

    private static Map<HeadSpec, HeadStats> build() {
        Map<HeadSpec, HeadStats> map = new HashMap<>();

        put(map, main(HeadTier.IRON, 2.0, 250, 1.25, 0.0));
        put(map, main(HeadTier.BRASS, 1.5, 600, 1.50, 0.01));
        put(map, main(HeadTier.DIAMOND, 1.0, 1500, 1.75, 0.04));
        put(map, main(HeadTier.NETHERITE, 0.6, 4000, 2.00, 0.08));

        put(map, amethyst(HeadTier.IRON, 2.5, 1.10, 140, weighted(85, 15, 0, 0), 1.0, weighted(90, 10, 0, 0)));
        put(map, amethyst(HeadTier.BRASS, 1.9, 1.20, 350, weighted(70, 25, 5, 0), 1.0, weighted(50, 25, 25, 0)));
        put(map, amethyst(HeadTier.DIAMOND, 1.25, 1.30, 850, weighted(55, 35, 10, 0), 1.0, weighted(40, 20, 20, 20)));
        put(map, amethyst(HeadTier.NETHERITE, 0.9, 1.40, 2300, weighted(40, 40, 15, 5), 1.0, weighted(25, 25, 25, 25)));

        put(map, quartz(HeadTier.IRON, 2.5, 0.85, 0.05, 180, 1.0, 0.25));
        put(map, quartz(HeadTier.BRASS, 1.9, 0.75, 0.10, 450, 1.0, 0.50));
        put(map, quartz(HeadTier.DIAMOND, 1.25, 0.65, 0.15, 1100, 1.0, 0.75));
        put(map, quartz(HeadTier.NETHERITE, 0.9, 0.55, 0.20, 3000, 1.0, 1.00));

        put(map, obsidian(HeadTier.IRON, 2.5, 1.05, 1250, 1.0, 1.20));
        put(map, obsidian(HeadTier.BRASS, 1.9, 1.08, 3000, 1.0, 1.40));
        put(map, obsidian(HeadTier.DIAMOND, 1.25, 1.12, 7500, 1.0, 1.60));
        put(map, obsidian(HeadTier.NETHERITE, 0.9, 1.15, 20000, 1.0, 1.80));

        put(map, creative());
        return map;
    }

    private static void put(Map<HeadSpec, HeadStats> map, HeadStats stats) {
        map.put(stats.spec(), stats);
    }

    private static HeadStats main(HeadTier tier, double efficiency, int durability,
                                  double mechanicalSpeed, double mechanicalFortune) {
        return new HeadStats(new HeadSpec(tier, HeadBranch.MAIN), durability, true, efficiency, 1.0,
                FortuneRoll.NONE, 0.0,
                new MechanicalStats(mechanicalSpeed, 1.0, 0.0,
                        new FortuneRoll.Chances(mechanicalFortune, MECHANICAL_MAIN_FORTUNE_TRIES), MECHANICAL_STRESS),
                pneumatic(tier, HeadBranch.MAIN));
    }

    private static HeadStats amethyst(HeadTier tier, double efficiency, double suCost, int durability,
                                      FortuneRoll fortune, double mechanicalSpeed, FortuneRoll mechanicalFortune) {
        return new HeadStats(new HeadSpec(tier, HeadBranch.AMETHYST), durability, true, efficiency, suCost,
                fortune, 0.0,
                new MechanicalStats(mechanicalSpeed, 1.0, 0.0, mechanicalFortune, MECHANICAL_STRESS),
                pneumatic(tier, HeadBranch.AMETHYST));
    }

    private static HeadStats quartz(HeadTier tier, double efficiency, double suCost, double volatileChance,
                                    int durability, double mechanicalSpeed, double mechanicalSilk) {
        return new HeadStats(new HeadSpec(tier, HeadBranch.QUARTZ), durability, true, efficiency, suCost,
                FortuneRoll.NONE, volatileChance,
                new MechanicalStats(mechanicalSpeed, 1.0, mechanicalSilk, FortuneRoll.NONE, MECHANICAL_STRESS),
                pneumatic(tier, HeadBranch.QUARTZ));
    }

    private static HeadStats obsidian(HeadTier tier, double efficiency, double suCost, int durability,
                                      double mechanicalSpeed, double mechanicalResistance) {
        return new HeadStats(new HeadSpec(tier, HeadBranch.OBSIDIAN), durability, true, efficiency, suCost,
                FortuneRoll.NONE, 0.0,
                new MechanicalStats(mechanicalSpeed, mechanicalResistance, 0.0, FortuneRoll.NONE,
                        MECHANICAL_OBSIDIAN_STRESS),
                pneumatic(tier, HeadBranch.OBSIDIAN));
    }

    private static HeadStats creative() {
        return new HeadStats(new HeadSpec(HeadTier.CREATIVE, HeadBranch.MAIN), Integer.MAX_VALUE, false,
                2.0, 1.0, FortuneRoll.NONE, 0.0,
                new MechanicalStats(1.0, 1.0, 0.0, FortuneRoll.NONE, MECHANICAL_STRESS),
                pneumatic(HeadTier.CREATIVE, HeadBranch.MAIN));
    }

    private static FortuneRoll weighted(int... weights) {
        return new FortuneRoll.Weighted(weights);
    }

    private static PneumaticStats pneumatic(HeadTier tier, HeadBranch branch) {
        int index = tier == HeadTier.CREATIVE ? HeadTier.IRON.ordinal() : tier.ordinal();
        float speed = switch (branch) {
            case MAIN -> PNEUMATIC_MAIN_SPEED[index];
            case OBSIDIAN -> PNEUMATIC_OBSIDIAN_SPEED;
            default -> 1.0f;
        };
        boolean quartz = branch == HeadBranch.QUARTZ;
        FortuneRoll fortune = branch == HeadBranch.AMETHYST
                ? new FortuneRoll.Weighted(PNEUMATIC_AMETHYST[index]) : FortuneRoll.NONE;
        int aoe = tier == HeadTier.NETHERITE ? 3 : 0;
        if (branch == HeadBranch.OBSIDIAN) aoe = tier == HeadTier.NETHERITE ? 5 : 3;
        return new PneumaticStats(speed, quartz ? PNEUMATIC_SILK[index] : 0f, quartz ? PNEUMATIC_AIR_SAVE[index] : 0f,
                aoe, fortune);
    }
}
