package com.lycoris.tectonic.content.survey.storage;

import com.lycoris.tectonic.foundation.ChunkKey;
import com.lycoris.tectonic.CreateTectonic;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SurveyColorStorage {
    private static final LevelResource SURVEY_COLOR_RESOURCE =
            new LevelResource("createtectonic/auger");

    private static final LevelResource LEGACY_SURVEY_COLOR_RESOURCE =
            new LevelResource("create_tectonic/survey_colors");

    private static final Map<ResourceKey<Level>, SurveyColorStorage> INSTANCES = new HashMap<>();

    private final Path                              baseDir;
    private final Map<Long, SurveyColorRegionFile> openFiles = new HashMap<>();

    private SurveyColorStorage(Path baseDir) {
        this.baseDir = baseDir;
    }

    public static synchronized SurveyColorStorage get(ServerLevel level) {
        SurveyColorStorage storage = INSTANCES.get(level.dimension());
        if (storage == null) {
            Path newDir    = level.getServer().getWorldPath(SURVEY_COLOR_RESOURCE);
            Path legacyDir = level.getServer().getWorldPath(LEGACY_SURVEY_COLOR_RESOURCE);

            if (Files.exists(legacyDir) && !Files.exists(newDir)) {
                try {
                    Files.createDirectories(newDir.getParent());
                    Files.move(legacyDir, newDir);
                    CreateTectonic.LOGGER.info(
                            "[Tectonic] Migrated survey colors: {} to {}", legacyDir, newDir);
                } catch (IOException e) {
                    CreateTectonic.LOGGER.warn(
                            "[Tectonic] Could not migrate survey colors from legacy path, " +
                            "starting fresh at new location", e);
                }
            }

            if (level.dimension() != Level.OVERWORLD) {
                ResourceLocation id = level.dimension().location();
                newDir = newDir.resolve(id.getNamespace()).resolve(id.getPath());
            }

            try {
                Files.createDirectories(newDir);
            } catch (IOException e) {
                CreateTectonic.LOGGER.error("Failed to create survey color directory", e);
            }
            storage = new SurveyColorStorage(newDir);
            INSTANCES.put(level.dimension(), storage);
        }
        return storage;
    }

    public static synchronized void closeAll() {
        for (SurveyColorStorage storage : INSTANCES.values()) {
            for (SurveyColorRegionFile file : storage.openFiles.values()) {
                try { file.close(); } catch (IOException e) {
                    CreateTectonic.LOGGER.error("Failed to close survey color region file", e);
                }
            }
        }
        INSTANCES.clear();
    }

    public synchronized void write(int chunkX, int chunkZ, byte[] colors) {
        try {
            SurveyColorRegionFile region = getOrOpen(regionX(chunkX), regionZ(chunkZ));
            region.write(localX(chunkX), localZ(chunkZ), colors);
        } catch (IOException e) {
            CreateTectonic.LOGGER.error(
                    "Failed to write survey colors for chunk [{}, {}]", chunkX, chunkZ, e);
        }
    }

    public synchronized byte[] read(int chunkX, int chunkZ) {
        try {
            int rx = regionX(chunkX);
            int rz = regionZ(chunkZ);
            long key = ChunkKey.pack(rx, rz);
            if (!openFiles.containsKey(key) && !regionFileExists(rx, rz)) return null;
            SurveyColorRegionFile region = getOrOpen(rx, rz);
            return region.read(localX(chunkX), localZ(chunkZ));
        } catch (IOException e) {
            CreateTectonic.LOGGER.error(
                    "Failed to read survey colors for chunk [{}, {}]", chunkX, chunkZ, e);
            return null;
        }
    }

    public synchronized List<SurveyColorEntry> readBatch(List<long[]> coords) {
        List<SurveyColorEntry> results = new ArrayList<>(coords.size());
        for (long[] coord : coords) {
            int    cx     = (int) coord[0];
            int    cz     = (int) coord[1];
            byte[] colors = read(cx, cz);
            if (colors != null) {
                results.add(new SurveyColorEntry(cx, cz, colors));
            }
        }
        return results;
    }

    private SurveyColorRegionFile getOrOpen(int rx, int rz) throws IOException {
        long key = ChunkKey.pack(rx, rz);
        SurveyColorRegionFile file = openFiles.get(key);
        if (file == null) {
            Path filePath = baseDir.resolve("r." + rx + "." + rz + ".tcs");
            file = new SurveyColorRegionFile(filePath);
            openFiles.put(key, file);
        }
        return file;
    }

    private boolean regionFileExists(int rx, int rz) {
        return Files.exists(baseDir.resolve("r." + rx + "." + rz + ".tcs"));
    }

    private static int regionX(int chunkX) {
        return Math.floorDiv(chunkX, SurveyColorRegionFile.REGION_SIZE);
    }

    private static int regionZ(int chunkZ) {
        return Math.floorDiv(chunkZ, SurveyColorRegionFile.REGION_SIZE);
    }

    private static int localX(int chunkX) {
        return Math.floorMod(chunkX, SurveyColorRegionFile.REGION_SIZE);
    }

    private static int localZ(int chunkZ) {
        return Math.floorMod(chunkZ, SurveyColorRegionFile.REGION_SIZE);
    }

    public record SurveyColorEntry(int chunkX, int chunkZ, byte[] colors) {}
}