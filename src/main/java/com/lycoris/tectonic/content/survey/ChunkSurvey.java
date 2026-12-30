package com.lycoris.tectonic.content.survey;

import com.lycoris.tectonic.content.ore.Grade;
import com.lycoris.tectonic.content.ore.OreDeposits;
import com.lycoris.tectonic.content.ore.gen.Placement;
import com.lycoris.tectonic.content.ore.gen.YieldCalculator;
import com.lycoris.tectonic.content.ore.names.VeinNameGenerator;
import com.lycoris.tectonic.content.survey.storage.ChunkMapColorSampler;
import com.lycoris.tectonic.content.survey.storage.SurveyChunkDataStorage;
import com.lycoris.tectonic.content.survey.storage.SurveyColorStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

public final class ChunkSurvey {
    private ChunkSurvey() {}

    public static SurveyResult look(ServerLevel level, ChunkPos chunkPos) {
        BlockPos centerBlock = new BlockPos(
                chunkPos.getMiddleBlockX(), 64, chunkPos.getMiddleBlockZ());
        String biomeId = level.getBiome(centerBlock)
                .unwrapKey()
                .map(k -> k.location().toString())
                .orElse("unknown");
        Placement placement = OreDeposits.placement(level, chunkPos);
        return new SurveyResult(level.dimension(), chunkPos,
                placement.oreType(),
                placement.hasOre(),
                OreDeposits.reserve(level, placement),
                Grade.of(placement),
                YieldCalculator.chance(placement),
                biomeId, level.getGameTime());
    }

    public static SurveyResult survey(ServerLevel level, ChunkPos chunkPos) {
        SurveyResult result = look(level, chunkPos);
        String veinName = VeinNameGenerator.generate(result.oreType(), chunkPos.x, chunkPos.z);

        SurveyColorStorage colors = SurveyColorStorage.get(level);
        if (level.getChunkSource().getChunkNow(chunkPos.x, chunkPos.z) != null
                && colors.read(chunkPos.x, chunkPos.z) == null) {
            colors.write(chunkPos.x, chunkPos.z, ChunkMapColorSampler.sample(level, chunkPos));
        }

        SurveyChunkDataStorage.get(level).write(
                chunkPos.x, chunkPos.z, result.biome(), result.dimension().location().toString(),
                veinName, result.gameTime());
        return result;
    }
}
