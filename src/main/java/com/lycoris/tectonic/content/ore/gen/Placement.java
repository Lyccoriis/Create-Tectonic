package com.lycoris.tectonic.content.ore.gen;

import com.lycoris.tectonic.content.ore.OreDefinition;
import net.minecraft.world.level.ChunkPos;

public record Placement(OreDefinition ore, long poolKey, boolean cluster, boolean mother,
                        float dist, float radius, int pool) {
    public static final Placement NONE = new Placement(null, 0L, false, false, -1f, 0f, 0);

    public boolean hasOre() {
        return ore != null;
    }

    public String oreType() {
        return ore == null ? "unknown" : ore.id().toString();
    }

    public ChunkPos motherPos() {
        return cluster ? new ChunkPos(poolKey) : null;
    }
}
