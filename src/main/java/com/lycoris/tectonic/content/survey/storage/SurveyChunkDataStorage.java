package com.lycoris.tectonic.content.survey.storage;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SurveyChunkDataStorage extends SavedData {
    private static final String NAME = "tectonic_survey_chunks";

    public static final Factory<SurveyChunkDataStorage> FACTORY = new Factory<>(
            SurveyChunkDataStorage::new,
            SurveyChunkDataStorage::load,
            null
    );

    public static String getName() { return NAME; }

    private final Map<Long, ChunkSurveyEntry> entries = new HashMap<>();

    public record ChunkSurveyEntry(String biome, String dimension, String veinName, long timestamp) {}

    public void write(int cx, int cz, String biome, String dimension, String veinName, long timestamp) {
        long key = ChunkPos.asLong(cx, cz);
        entries.put(key, new ChunkSurveyEntry(biome, dimension, veinName, timestamp));
        setDirty();
    }

    public ChunkSurveyEntry read(int cx, int cz) {
        return entries.get(ChunkPos.asLong(cx, cz));
    }

    public Map<Long, ChunkSurveyEntry> readBatch(List<long[]> coords) {
        Map<Long, ChunkSurveyEntry> result = new HashMap<>();
        for (long[] coord : coords) {
            long key = ChunkPos.asLong((int) coord[0], (int) coord[1]);
            ChunkSurveyEntry entry = entries.get(key);
            if (entry != null) {
                result.put(key, entry);
            }
        }
        return result;
    }

    public boolean hasSurvey(int cx, int cz) {
        return entries.containsKey(ChunkPos.asLong(cx, cz));
    }

    public static SurveyChunkDataStorage load(CompoundTag tag, HolderLookup.Provider provider) {
        SurveyChunkDataStorage storage = new SurveyChunkDataStorage();

        CompoundTag data = tag.getCompound("surveys");
        for (String key : data.getAllKeys()) {
            long packed = Long.parseLong(key);
            CompoundTag entry = data.getCompound(key);
            storage.entries.put(packed, new ChunkSurveyEntry(
                    entry.getString("biome"),
                    entry.getString("dimension"),
                    entry.getString("vein_name"),
                    entry.getLong("timestamp")
            ));
        }

        return storage;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag data = new CompoundTag();
        entries.forEach((key, entry) -> {
            CompoundTag entryTag = new CompoundTag();
            entryTag.putString("biome", entry.biome);
            entryTag.putString("dimension", entry.dimension);
            entryTag.putString("vein_name", entry.veinName);
            entryTag.putLong("timestamp", entry.timestamp);
            data.put(String.valueOf(key), entryTag);
        });
        tag.put("surveys", data);
        return tag;
    }

    public static SurveyChunkDataStorage get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }
}
