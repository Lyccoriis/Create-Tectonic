package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.book.ChunkFact;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;

final class HeatColors {
    private static final int[] STOPS = {0xFF000000, 0xFF1E005A, 0xFF6B008F, 0xFFC81E1E, 0xFFE87A14, 0xFFF0D020,
            0xFFFCF0A0, 0xFFFFFFFF};
    private static final float[] AT = {0, 0.15f, 0.3f, 0.45f, 0.6f, 0.75f, 0.9f, 1};

    private HeatColors() {}

    static int color(float value) {
        float ratio = Math.clamp(value, 0, 1);
        int next = 1;
        while (ratio > AT[next]) next++;
        return SquareTextures.mix(STOPS[next - 1], STOPS[next], (ratio - AT[next - 1]) / (AT[next] - AT[next - 1]));
    }

    static int sample(Long2ObjectMap<ChunkFact> facts, double chunkX, double chunkZ, float noise) {
        int x = Mth.floor(chunkX - 0.5);
        int z = Mth.floor(chunkZ - 0.5);
        ChunkFact northWest = facts.get(ChunkPos.asLong(x, z));
        ChunkFact northEast = facts.get(ChunkPos.asLong(x + 1, z));
        ChunkFact southWest = facts.get(ChunkPos.asLong(x, z + 1));
        ChunkFact southEast = facts.get(ChunkPos.asLong(x + 1, z + 1));
        if (northWest == null && northEast == null && southWest == null && southEast == null) return STOPS[0];
        double east = chunkX - 0.5 - x;
        double south = chunkZ - 0.5 - z;
        double value = Mth.lerp2(east, south, chance(northWest), chance(northEast), chance(southWest), chance(southEast));
        return color((float) value + grain(chunkX, chunkZ) * noise);
    }

    private static float chance(ChunkFact fact) {
        return fact == null ? 0 : fact.yieldChance();
    }

    private static float grain(double chunkX, double chunkZ) {
        long hash = Double.doubleToLongBits(chunkX * 1000) * 6364136223846793005L
                + Double.doubleToLongBits(chunkZ * 1000) * 1442695040888963407L;
        hash ^= hash >>> 33;
        hash *= 0xff51afd7ed558ccdL;
        hash ^= hash >>> 33;
        return (hash & 0xFFFF) / (float) 0xFFFF * 2 - 1;
    }
}
