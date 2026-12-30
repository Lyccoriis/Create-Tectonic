package com.lycoris.tectonic.content.survey.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

public final class ChunkMapColorSampler {
    private ChunkMapColorSampler() {}

    public static byte[] sample(ServerLevel level, ChunkPos chunkPos) {
        if (level.getChunk(chunkPos.x, chunkPos.z, ChunkStatus.FULL, false) == null) {
            return new byte[256];
        }

        byte[] colors = new byte[256];
        int baseX = chunkPos.getMinBlockX();
        int baseZ = chunkPos.getMinBlockZ();

        int[] heights = new int[16 * 17];

        for (int lz = -1; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
                int worldX = baseX + lx;
                int worldZ = baseZ + lz;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, worldX, worldZ) - 1;
                heights[(lz + 1) * 16 + lx] = Math.max(y, level.getMinBuildHeight());
            }
        }

        for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
                int worldX = baseX + lx;
                int worldZ = baseZ + lz;

                int y = heights[(lz + 1) * 16 + lx];
                if (y < level.getMinBuildHeight()) {
                    colors[lz * 16 + lx] = 0;
                    continue;
                }

                BlockPos blockPos = new BlockPos(worldX, y, worldZ);
                BlockState state  = level.getBlockState(blockPos);
                MapColor mapColor = state.getMapColor(level, blockPos);

                if (mapColor == MapColor.NONE) {
                    colors[lz * 16 + lx] = 0;
                    continue;
                }

                int yAbove = heights[lz * 16 + lx];
                int shade;
                if (y > yAbove) {
                    shade = 2;
                } else if (y < yAbove) {
                    shade = 0;
                } else {
                    shade = 1;
                }

                colors[lz * 16 + lx] = (byte)(mapColor.id * 4 + shade);
            }
        }

        return colors;
    }
}