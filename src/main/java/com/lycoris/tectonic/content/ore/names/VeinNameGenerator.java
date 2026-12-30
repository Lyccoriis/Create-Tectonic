package com.lycoris.tectonic.content.ore.names;

import java.util.List;
import java.util.Random;

public class VeinNameGenerator {
    public static String generate(String oreTypeId, int chunkX, int chunkZ) {
        long seed = chunkX * 341873128712L ^ chunkZ * 132897987541L;
        Random random = new Random(seed);

        List<String> prefixes = OreNamesLoader.getPrefixes(oreTypeId);
        List<String> suffixes = OreNamesLoader.getVeinSuffixes(oreTypeId);

        String prefix = prefixes.get(random.nextInt(prefixes.size()));
        String suffix = suffixes.get(random.nextInt(suffixes.size()));

        return prefix + " " + suffix;
    }
}