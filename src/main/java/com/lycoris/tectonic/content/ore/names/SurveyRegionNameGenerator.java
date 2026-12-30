package com.lycoris.tectonic.content.ore.names;

import java.util.List;
import java.util.Random;

public class SurveyRegionNameGenerator {
    public static String generate(String dominantOreType, String dominantBiomeId,
                                  int centerChunkX, int centerChunkZ) {
        long seed = centerChunkX * 341873128712L ^ centerChunkZ * 132897987541L;
        Random random = new Random(seed);

        List<String> prefixes = OreNamesLoader.getPrefixes(dominantOreType);
        List<String> suffixes = OreNamesLoader.getRegionSuffixes(dominantOreType, dominantBiomeId);

        String prefix = prefixes.get(random.nextInt(prefixes.size()));
        String suffix = suffixes.get(random.nextInt(suffixes.size()));

        return prefix + " " + suffix;
    }
}