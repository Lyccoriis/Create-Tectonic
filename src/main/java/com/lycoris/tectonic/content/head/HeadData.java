package com.lycoris.tectonic.content.head;

import com.lycoris.tectonic.content.head.HeadStats.MechanicalStats;
import com.lycoris.tectonic.content.head.HeadStats.PneumaticStats;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

public record HeadData(Optional<Integer> durability, Optional<Double> efficiency, Optional<Double> stressMultiplier,
                       Optional<Double> extraReserveChance, Optional<FortuneRoll> fortune,
                       Optional<Mechanical> mechanical, Optional<Pneumatic> pneumatic) {
    private static final Codec<Double> MULTIPLIER = Codec.doubleRange(0.01, 1000);
    private static final Codec<Double> CHANCE = Codec.doubleRange(0, 1);
    private static final Codec<Float> SPEED = Codec.floatRange(0.01f, 1000);
    private static final Codec<Float> SMALL_CHANCE = Codec.floatRange(0, 1);

    public static final Codec<HeadData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("durability").forGetter(HeadData::durability),
            MULTIPLIER.optionalFieldOf("efficiency").forGetter(HeadData::efficiency),
            MULTIPLIER.optionalFieldOf("stress_multiplier").forGetter(HeadData::stressMultiplier),
            CHANCE.optionalFieldOf("extra_reserve_chance").forGetter(HeadData::extraReserveChance),
            FortuneRoll.CODEC.optionalFieldOf("fortune").forGetter(HeadData::fortune),
            Mechanical.CODEC.optionalFieldOf("mechanical").forGetter(HeadData::mechanical),
            Pneumatic.CODEC.optionalFieldOf("pneumatic").forGetter(HeadData::pneumatic)
    ).apply(instance, HeadData::new));

    public HeadStats apply(HeadStats base) {
        return new HeadStats(base.spec(), durability.orElse(base.durability()), base.wears(),
                efficiency.orElse(base.cycleMultiplier()), stressMultiplier.orElse(base.stressMultiplier()),
                fortune.orElse(base.fortune()), extraReserveChance.orElse(base.extraReserveChance()),
                mechanical.map(data -> data.apply(base.mechanical())).orElse(base.mechanical()),
                pneumatic.map(data -> data.apply(base.pneumatic())).orElse(base.pneumatic()));
    }

    public record Mechanical(Optional<Double> speed, Optional<Double> resistance, Optional<Double> silkChance,
                             Optional<FortuneRoll> fortune, Optional<Double> stress) {
        public static final Codec<Mechanical> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                MULTIPLIER.optionalFieldOf("speed").forGetter(Mechanical::speed),
                MULTIPLIER.optionalFieldOf("resistance").forGetter(Mechanical::resistance),
                CHANCE.optionalFieldOf("silk_chance").forGetter(Mechanical::silkChance),
                FortuneRoll.CODEC.optionalFieldOf("fortune").forGetter(Mechanical::fortune),
                Codec.doubleRange(0, 1024).optionalFieldOf("stress").forGetter(Mechanical::stress)
        ).apply(instance, Mechanical::new));

        private MechanicalStats apply(MechanicalStats base) {
            return new MechanicalStats(speed.orElse(base.speedMultiplier()),
                    resistance.orElse(base.resistanceMultiplier()), silkChance.orElse(base.silkChance()),
                    fortune.orElse(base.fortune()), stress.orElse(base.stressImpact()));
        }
    }

    public record Pneumatic(Optional<Float> speed, Optional<Float> silkChance, Optional<Float> airSaveChance,
                            Optional<Integer> aoeSize, Optional<FortuneRoll> fortune) {
        public static final Codec<Pneumatic> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                SPEED.optionalFieldOf("speed").forGetter(Pneumatic::speed),
                SMALL_CHANCE.optionalFieldOf("silk_chance").forGetter(Pneumatic::silkChance),
                SMALL_CHANCE.optionalFieldOf("air_save_chance").forGetter(Pneumatic::airSaveChance),
                Codec.intRange(0, 15).optionalFieldOf("aoe_size").forGetter(Pneumatic::aoeSize),
                FortuneRoll.CODEC.optionalFieldOf("fortune").forGetter(Pneumatic::fortune)
        ).apply(instance, Pneumatic::new));

        private PneumaticStats apply(PneumaticStats base) {
            return new PneumaticStats(speed.orElse(base.speedMultiplier()), silkChance.orElse(base.silkChance()),
                    airSaveChance.orElse(base.airSaveChance()), aoeSize.orElse(base.aoeSize()),
                    fortune.orElse(base.fortune()));
        }
    }
}
