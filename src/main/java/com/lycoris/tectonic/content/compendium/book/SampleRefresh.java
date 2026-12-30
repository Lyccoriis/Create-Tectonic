package com.lycoris.tectonic.content.compendium.book;

import com.lycoris.tectonic.content.compendium.TectonicCompendiumItem;
import com.lycoris.tectonic.content.ore.Grade;
import com.lycoris.tectonic.content.ore.OreDeposits;
import com.lycoris.tectonic.content.ore.gen.Placement;
import com.lycoris.tectonic.content.ore.gen.YieldCalculator;
import com.lycoris.tectonic.content.ore.names.VeinNameGenerator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

final class SampleRefresh {
    private SampleRefresh() {}

    static void apply(MinecraftServer server, CompoundTag sample) {
        ResourceLocation dimension = ResourceLocation.tryParse(sample.getString("dimension"));
        ServerLevel level = dimension == null ? null : server.getLevel(BookTags.level(dimension));
        if (level == null) return;

        ChunkPos chunk = new ChunkPos(sample.getInt("chunk_x"), sample.getInt("chunk_z"));
        Placement placement = OreDeposits.placement(level, chunk);
        ChunkPos mother = placement.motherPos();
        String ore = placement.oreType();
        int reserve = Math.max(0, OreDeposits.reserve(level, placement));
        Grade grade = Grade.of(placement);
        boolean bookmark = sample.contains("reserve_tier");

        if (!ore.equals(sample.getString(sample.contains("ore_type") ? "ore_type" : "ore_type_prospected"))) {
            ChunkPos named = bookmark && mother != null ? mother : chunk;
            sample.putString("vein_name", VeinNameGenerator.generate(ore, named.x, named.z));
        }
        if (sample.contains("ore_type_prospected")) sample.putString("ore_type_prospected", ore);
        if (sample.contains("grade")) sample.putString("grade", grade.name());
        if (sample.contains("yield"))
            sample.putInt("yield", Math.round(YieldCalculator.chance(placement) * 100));
        if (sample.contains("ore_type")) {
            sample.putString("ore_type", ore);
            sample.putInt("reserve", reserve);
        }

        if (bookmark) {
            sample.putString("reserve_tier", TectonicCompendiumItem.calculateTier(reserve));
            putMother(sample, mother != null ? mother : chunk);
        } else if (sample.contains("ore_type") && grade == Grade.MOTHER_LODE) {
            putMother(sample, chunk);
        } else {
            sample.remove("mother_chunk_x");
            sample.remove("mother_chunk_z");
        }
    }

    private static void putMother(CompoundTag sample, ChunkPos mother) {
        sample.putInt("mother_chunk_x", mother.x);
        sample.putInt("mother_chunk_z", mother.z);
    }
}
