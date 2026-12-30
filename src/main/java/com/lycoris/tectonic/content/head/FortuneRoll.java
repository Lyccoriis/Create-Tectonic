package com.lycoris.tectonic.content.head;

import net.minecraft.util.RandomSource;

public sealed interface FortuneRoll {
    FortuneRoll NONE = new None();

    int roll(RandomSource random);

    record None() implements FortuneRoll {
        @Override
        public int roll(RandomSource random) {
            return 1;
        }
    }

    record Chances(double chance, int tries) implements FortuneRoll {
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
