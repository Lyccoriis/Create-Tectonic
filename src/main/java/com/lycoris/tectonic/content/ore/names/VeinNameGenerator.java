package com.lycoris.tectonic.content.ore.names;

import com.lycoris.tectonic.content.ore.ClientOreTable;
import com.lycoris.tectonic.content.ore.OreDefinition;
import com.lycoris.tectonic.content.survey.sampling.RockSampleItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

public final class VeinNameGenerator {
    private static final List<String> FALLBACK_PREFIXES = Stream.of("lithic", "igneous", "metamorphic", "sedimentary", "plutonic")
            .map(word -> "vein.create_tectonic.prefix." + word).toList();
    private static final List<String> SUFFIXES = Stream.of("formation", "seam", "vein", "deposit", "intrusion", "lode", "pocket", "stratum")
            .map(word -> "vein.create_tectonic.suffix." + word).toList();

    private VeinNameGenerator() {}

    public static MutableComponent generate(String oreId, int chunkX, int chunkZ) {
        long seed = chunkX * 341873128712L ^ chunkZ * 132897987541L;
        Random random = new Random(seed);
        OreDefinition ore = ClientOreTable.get().get(oreId);
        List<String> prefixes = ore == null || ore.namePrefixes().isEmpty() ? FALLBACK_PREFIXES : ore.namePrefixes();
        String prefix = prefixes.get(random.nextInt(prefixes.size()));
        String suffix = SUFFIXES.get(random.nextInt(SUFFIXES.size()));
        return Component.translatable("vein.create_tectonic.name",
                Component.translatableWithFallback(prefix, prefix), Component.translatable(suffix));
    }

    public static MutableComponent ofSample(CompoundTag sample) {
        boolean mother = sample.contains("reserve_tier") && sample.contains("mother_chunk_x");
        return generate(RockSampleItem.oreOf(sample),
                sample.getInt(mother ? "mother_chunk_x" : "chunk_x"),
                sample.getInt(mother ? "mother_chunk_z" : "chunk_z"));
    }
}
