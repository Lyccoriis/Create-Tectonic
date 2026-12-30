package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.ore.OreDeposits;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.createmod.catnip.data.WorldAttached;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ActiveDrills {
    private static final WorldAttached<ActiveDrills> BY_LEVEL = new WorldAttached<>(level -> new ActiveDrills());

    private final Long2ObjectMap<Set<BlockPos>> byChunk = new Long2ObjectOpenHashMap<>();

    private final Long2ObjectMap<Set<BlockPos>> workingByVein = new Long2ObjectOpenHashMap<>();
    private final Map<BlockPos, Long> veinOfWorking = new HashMap<>();

    private ActiveDrills() {}

    public static ActiveDrills of(LevelAccessor level) {
        return BY_LEVEL.get(level);
    }

    public void add(DrillCoreBlockEntity core) {
        BlockPos mining = core.miningPos();
        byChunk.computeIfAbsent(ChunkPos.asLong(mining), key -> new HashSet<>()).add(core.getBlockPos().immutable());
    }

    public void remove(DrillCoreBlockEntity core) {
        long key = ChunkPos.asLong(core.miningPos());
        Set<BlockPos> positions = byChunk.get(key);
        if (positions == null) return;
        positions.remove(core.getBlockPos());
        if (positions.isEmpty()) byChunk.remove(key);
    }

    public void working(ServerLevel level, BlockPos drill, ChunkPos chunk) {
        long vein = OreDeposits.placement(level, chunk).poolKey();
        Long old = veinOfWorking.get(drill);
        if (old != null && old == vein) return;
        stopped(drill);
        veinOfWorking.put(drill.immutable(), vein);
        workingByVein.computeIfAbsent(vein, key -> new HashSet<>()).add(drill.immutable());
    }

    public void stopped(BlockPos drill) {
        Long vein = veinOfWorking.remove(drill);
        if (vein == null) return;
        Set<BlockPos> drills = workingByVein.get(vein.longValue());
        drills.remove(drill);
        if (drills.isEmpty()) workingByVein.remove(vein.longValue());
    }

    public double slowdown(BlockPos drill) {
        Long vein = veinOfWorking.get(drill);
        if (vein == null) return 1;
        int drills = workingByVein.get(vein.longValue()).size();
        return Math.max(1.0, (double) drills / TConfigs.server().drills.fullRateDrillsPerVein.get());
    }

    public LongSet chunks() {
        return byChunk.keySet();
    }

    public List<DrillCoreBlockEntity> running(ServerLevel level, ChunkPos chunk) {
        List<DrillCoreBlockEntity> cores = new ArrayList<>();
        Set<BlockPos> positions = byChunk.get(chunk.toLong());
        if (positions == null) return cores;
        for (BlockPos pos : positions) {
            if (!level.isLoaded(pos)) continue;
            if (level.getBlockEntity(pos) instanceof DrillCoreBlockEntity core && Math.abs(core.getSpeed()) > 0f)
                cores.add(core);
        }
        return cores;
    }
}
