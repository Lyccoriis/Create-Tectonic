package com.lycoris.tectonic.content.head;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;

import java.util.Arrays;

public sealed interface FortuneRoll {
    FortuneRoll NONE = new None();

    Codec<FortuneRoll> CODEC = Codec.either(Weighted.MAP_CODEC.codec(), Chances.MAP_CODEC.codec())
            .xmap(Either::unwrap, roll -> roll instanceof Chances chances ? Either.right(chances)
                    : Either.left(roll instanceof Weighted weighted ? weighted : new Weighted(1)));

    int roll(RandomSource random);

    record None() implements FortuneRoll {
        @Override
        public int roll(RandomSource random) {
            return 1;
        }
    }

    record Chances(double chance, int tries) implements FortuneRoll {
        static final MapCodec<Chances> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.doubleRange(0, 1).fieldOf("chance").forGetter(Chances::chance),
                Codec.intRange(0, 64).fieldOf("tries").forGetter(Chances::tries)
        ).apply(instance, Chances::new));

        @Override
        public int roll(RandomSource random) {
            int units = 1;
            for (int i = 0; i < tries; i++) {
                if (random.nextFloat() < chance) units++;
            }
            return units;
        }
    }

    record Weighted(int... weights) implements FortuneRoll {
        static final MapCodec<Weighted> MAP_CODEC = ExtraCodecs.NON_NEGATIVE_INT.sizeLimitedListOf(64)
                .fieldOf("weights")
                .xmap(list -> new Weighted(list.stream().mapToInt(Integer::intValue).toArray()),
                        weighted -> Arrays.stream(weighted.weights).boxed().toList());

        @Override
        public int roll(RandomSource random) {
            int total = 0;
            for (int weight : weights) total += weight;
            if (total <= 0) return 1;
            int roll = random.nextInt(total);
            int current = 0;
            for (int i = 0; i < weights.length; i++) {
                current += weights[i];
                if (roll < current) return i + 1;
            }
            return 1;
        }
    }
}
