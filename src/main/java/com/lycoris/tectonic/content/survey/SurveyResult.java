package com.lycoris.tectonic.content.survey;

import com.lycoris.tectonic.content.ore.Grade;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public record SurveyResult(ResourceKey<Level> dimension, ChunkPos chunk, String oreType,
                           boolean hasOre, int reserve, Grade grade, float yieldChance,
                           String biome, long gameTime) {
}
