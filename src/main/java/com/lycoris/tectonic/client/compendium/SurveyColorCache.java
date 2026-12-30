package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.foundation.ChunkKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SurveyColorCache {
    private static final int MAX_ENTRIES = 65_536;
    private static final Map<ResourceLocation, Map<Long, byte[]>> CACHE = new ConcurrentHashMap<>();
    private static int size;
    private static int version;

    private SurveyColorCache() {}

    static int version() {
        return version;
    }

    public static void receive(ResourceLocation dimension, ListTag entries) {
        if (entries.isEmpty()) return;
        if (size > MAX_ENTRIES) {
            CACHE.clear();
            size = 0;
        }
        Map<Long, byte[]> colors = CACHE.computeIfAbsent(dimension, d -> new ConcurrentHashMap<>());
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            long packed = ChunkKey.pack(entry.getInt("x"), entry.getInt("z"));
            if (colors.put(packed, entry.getByteArray("colors")) == null) size++;
        }
        version++;
    }

    public static byte[] get(ResourceLocation dimension, int chunkX, int chunkZ) {
        Map<Long, byte[]> colors = CACHE.get(dimension);
        return colors == null ? null : colors.get(ChunkKey.pack(chunkX, chunkZ));
    }

    public static void clear() {
        CACHE.clear();
        size = 0;
    }
}
