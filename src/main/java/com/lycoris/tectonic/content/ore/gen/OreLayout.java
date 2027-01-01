package com.lycoris.tectonic.content.ore.gen;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.config.TServer;
import com.lycoris.tectonic.content.ore.OreDefinition;
import com.lycoris.tectonic.content.ore.OreTable;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.createmod.catnip.data.WorldAttached;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.apache.commons.lang3.math.NumberUtils;

import java.util.Comparator;
import java.util.List;

public final class OreLayout {
    public static final int CELL = 4;
    private static final int CELL_CACHE = 8192;
    private static final int CHUNK_CACHE = 16384;
    private static final long SALT_PRESENCE = 1;
    private static final long SALT_JITTER = 2;
    private static final long SALT_POOL = 3;
    private static final long SALT_EDGE = 4;
    private static final long SALT_NOISE = 5;
    private static final long SALT_MOTHER_ORE = 6;
    private static final long SALT_BACKGROUND_ORE = 7;
    private static final long SALT_BACKGROUND_PRESENCE = 8;
    private static final WorldAttached<OreLayout> BY_LEVEL =
            new WorldAttached<>(level -> new OreLayout((ServerLevel) level));

    private final ServerLevel level;
    private final Long2ObjectLinkedOpenHashMap<Cell> cells = new Long2ObjectLinkedOpenHashMap<>();
    private final Long2ObjectLinkedOpenHashMap<Placement> chunks = new Long2ObjectLinkedOpenHashMap<>();
    private Settings settings;
    private int checkedTick;
    private List<OreDefinition> table = List.of();
    private long[] salts = new long[0];
    private long seed;
    private SimplexNoise noise;
    private float reach;
    private double presence;

    private record Cell(long key, OreDefinition ore, BiomeEffect effect, float baseRadius,
                        int pool, int edgeX, int edgeZ) {}

    private record Pick(OreDefinition ore, BiomeEffect effect) {}

    private record Settings(OreTable table, double threshold, double amplitude, double scale,
                            double rarity, double size, double reserve, double dominance,
                            int chunkMinOre, double backgroundChance, long salt, List<String> density) {
        static Settings read() {
            TServer.OreGen config = TConfigs.server().oreGen;
            return new Settings(OreTable.server(), config.motherThreshold.get(),
                    config.boundaryNoiseAmplitude.get(), config.boundaryNoiseScale.get(),
                    config.biomeRarityIntensity.get(), config.biomeSizeIntensity.get(),
                    config.biomeReserveIntensity.get(), config.biomeDominanceIntensity.get(),
                    config.chunkMinOre.get(), config.backgroundOreChance.get(),
                    config.layoutSalt.get(), List.copyOf(config.dimensionDensity.get()));
        }
    }

    private OreLayout(ServerLevel level) {
        this.level = level;
    }

    public static OreLayout of(ServerLevel level) {
        OreLayout layout = BY_LEVEL.get(level);
        layout.refresh();
        return layout;
    }

    public static void invalidate(ServerLevel level) {
        BY_LEVEL.get(level).settings = null;
    }

    public Placement at(ChunkPos pos) {
        long key = pos.toLong();
        Placement cached = chunks.getAndMoveToFirst(key);
        if (cached != null) return cached;
        Placement placement = compute(pos.x, pos.z);
        chunks.putAndMoveToFirst(key, placement);
        if (chunks.size() > CHUNK_CACHE) chunks.removeLast();
        return placement;
    }

    public Placement motherOf(int gx, int gz) {
        if (table.isEmpty()) return Placement.NONE;
        long cellKey = ChunkPos.asLong(gx, gz);
        if (unit(hash(seed, cellKey, SALT_PRESENCE)) >= presence) return Placement.NONE;
        long jitter = hash(seed, cellKey, SALT_JITTER);
        int mx = gx * CELL + Math.floorMod(jitter, CELL);
        int mz = gz * CELL + Math.floorMod(jitter >>> 32, CELL);
        Cell cell = cell(cellKey, mx, mz);
        if (cell.ore == null) return Placement.NONE;
        return new Placement(cell.ore, cell.key, true, true, 0f, radiusAt(cell, mx, mz), cell.pool);
    }

    private void refresh() {
        int tick = level.getServer().getTickCount();
        if (settings != null && checkedTick == tick && settings.table == OreTable.server()) return;
        checkedTick = tick;
        Settings now = Settings.read();
        if (now.equals(settings)) return;
        settings = now;
        ResourceLocation dimension = level.dimension().location();
        presence = Math.min(1.0, now.threshold * 16 * density(now.density, dimension));
        table = now.table.forDimension(dimension);
        seed = mix(level.getSeed() ^ mix(dimension.toString().hashCode()) ^ now.salt);
        noise = new SimplexNoise(RandomSource.create(hash(seed, 0L, SALT_NOISE)));
        salts = table.stream().mapToLong(def -> saltName(def).hashCode()).toArray();
        float widest = 0f;
        for (OreDefinition def : table) {
            widest = Math.max(widest, def.clusterSize() * BiomeFilter.maxSize(def));
        }
        reach = Math.max(1f, widest + (float) now.amplitude);
        cells.clear();
        chunks.clear();
    }

    private static double density(List<String> entries, ResourceLocation dimension) {
        for (String entry : entries) {
            String[] parts = entry.split("=", 2);
            if (parts.length == 2 && parts[0].trim().equals(dimension.toString())) {
                return Math.max(0, NumberUtils.toDouble(parts[1].trim(), 1));
            }
        }
        return 1;
    }

    private String saltName(OreDefinition def) {
        OreDefinition first = table.stream()
                .filter(other -> other.id().equals(def.id()))
                .min(Comparator.comparing((OreDefinition other) -> !other.key().getNamespace().equals(CreateTectonic.MOD_ID))
                        .thenComparing(OreDefinition::key))
                .orElse(def);
        return first == def ? def.id().toString() : def.key().toString();
    }

    private Placement compute(int cx, int cz) {
        if (table.isEmpty()) return Placement.NONE;
        int span = (int) Math.ceil(reach);
        Cell best = null;
        double bestScore = 0;
        double bestDist = 0;
        float bestRadius = 0;
        for (int gx = Math.floorDiv(cx - span, CELL); gx <= Math.floorDiv(cx + span, CELL); gx++) {
            for (int gz = Math.floorDiv(cz - span, CELL); gz <= Math.floorDiv(cz + span, CELL); gz++) {
                long cellKey = ChunkPos.asLong(gx, gz);
                if (unit(hash(seed, cellKey, SALT_PRESENCE)) >= presence) continue;
                long jitter = hash(seed, cellKey, SALT_JITTER);
                int mx = gx * CELL + Math.floorMod(jitter, CELL);
                int mz = gz * CELL + Math.floorMod(jitter >>> 32, CELL);
                int dx = cx - mx;
                int dz = cz - mz;
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist >= reach) continue;
                Cell cell = cell(cellKey, mx, mz);
                if (cell.ore == null) continue;
                float radius = radiusAt(cell, cx, cz);
                if (dx == 0 && dz == 0) {
                    return new Placement(cell.ore, cell.key, true, true, 0f, radius, cell.pool);
                }
                if (dist >= radius) continue;
                double score = (1.0 - dist / radius) * cell.effect.dominance();
                if (score <= 0 || best != null && score <= bestScore) continue;
                best = cell;
                bestScore = score;
                bestDist = dist;
                bestRadius = radius;
            }
        }
        if (best == null) return background(cx, cz);
        return new Placement(best.ore, best.key, true, false, (float) bestDist, bestRadius, best.pool);
    }

    private Cell cell(long cellKey, int mx, int mz) {
        Cell cached = cells.getAndMoveToFirst(cellKey);
        if (cached != null) return cached;
        Cell cell = resolve(mx, mz);
        cells.putAndMoveToFirst(cellKey, cell);
        if (cells.size() > CELL_CACHE) cells.removeLast();
        return cell;
    }

    private Cell resolve(int mx, int mz) {
        long key = ChunkPos.asLong(mx, mz);
        Pick pick = pick(BiomeFilter.biomeAt(level, mx, mz), key, SALT_MOTHER_ORE);
        if (pick == null) return new Cell(key, null, BiomeEffect.NEUTRAL, 0f, 0, 0, 0);
        OreDefinition ore = pick.ore;
        double u = unit(hash(seed, key, SALT_POOL));
        int min = ore.minReserve();
        int max = Math.max(min, ore.maxReserve());
        int base = (int) Math.min(max, min + (long) (u * ((long) max - min + 1)));
        int pool = (int) Math.min(Integer.MAX_VALUE,
                Math.max(settings.chunkMinOre, Math.round(base * (double) pick.effect.reserve())));
        long edge = hash(seed, key, SALT_EDGE);
        return new Cell(key, ore, pick.effect, ore.clusterSize() * pick.effect.size(), pool,
                (int) (edge & 0xFFFF), (int) ((edge >>> 16) & 0xFFFF));
    }

    private float radiusAt(Cell cell, int cx, int cz) {
        double scale = settings.scale;
        double wobble = noise.getValue((cx + cell.edgeX) * scale, (cz + cell.edgeZ) * scale);
        return (float) Math.max(1.0, cell.baseRadius + settings.amplitude * wobble);
    }

    private Placement background(int cx, int cz) {
        long key = ChunkPos.asLong(cx, cz);
        if (unit(hash(seed, key, SALT_BACKGROUND_PRESENCE)) >= settings.backgroundChance) return Placement.NONE;
        Pick pick = pick(BiomeFilter.biomeAt(level, cx, cz), key, SALT_BACKGROUND_ORE);
        if (pick == null) return Placement.NONE;
        return new Placement(pick.ore, key, false, false, -1f, 0f, settings.chunkMinOre);
    }

    private Pick pick(Holder<Biome> biome, long key, long salt) {
        Pick best = null;
        double bestKey = Double.MAX_VALUE;
        for (int i = 0; i < salts.length; i++) {
            OreDefinition def = table.get(i);
            if (BiomeFilter.isBlacklisted(biome, def)) continue;
            BiomeEffect effect = BiomeFilter.effect(biome, def);
            double weight = def.spawnWeight() * (double) effect.rarity();
            if (weight <= 0) continue;
            double score = -StrictMath.log(unitOpen(hash(seed, key, salt ^ (salts[i] << 32)))) / weight;
            if (score < bestKey) {
                bestKey = score;
                best = new Pick(def, effect);
            }
        }
        return best;
    }

    static long mix(long h) {
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    static long hash(long seed, long key, long salt) {
        return mix(seed ^ mix(key ^ mix(salt)));
    }

    static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    static double unitOpen(long h) {
        return ((h >>> 11) + 1) * 0x1.0p-53;
    }
}
