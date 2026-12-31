package com.lycoris.tectonic.content.ore;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.ore.gen.OreLayout;
import com.lycoris.tectonic.content.ore.gen.Placement;
import com.lycoris.tectonic.content.ore.gen.ReserveSavedData;
import com.lycoris.tectonic.content.ore.gen.YieldCalculator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

public class OreDeposits {
    public static Placement placement(ServerLevel level, ChunkPos pos) {
        return OreLayout.of(level).at(pos);
    }

    public static boolean hasOre(ServerLevel level, ChunkPos pos) {
        return placement(level, pos).hasOre();
    }

    public static boolean isKnown(ServerLevel level, ChunkPos pos) {
        return !OreTable.server().forDimension(level.dimension().location()).isEmpty();
    }

    public static Grade grade(ServerLevel level, ChunkPos pos) {
        return Grade.of(placement(level, pos));
    }

    public static String getOreType(ServerLevel level, ChunkPos pos) {
        return placement(level, pos).oreType();
    }

    public static int getReserve(ServerLevel level, ChunkPos pos) {
        return reserve(level, placement(level, pos));
    }

    public static int reserve(ServerLevel level, Placement placement) {
        if (!placement.hasOre()) return -1;
        if (endless(placement)) return placement.pool();
        return placement.pool() - ReserveSavedData.get(level)
                .used(placement.poolKey(), placement.ore(), placement.pool(), level.getGameTime());
    }

    public static boolean deplete(ServerLevel level, Placement placement) {
        if (!placement.hasOre()) return false;
        if (endless(placement)) return true;
        ReserveSavedData data = ReserveSavedData.get(level);
        int used = data.used(placement.poolKey(), placement.ore(), placement.pool(), level.getGameTime());
        int reserve = placement.pool() - used;
        if (reserve <= 0) return false;
        int step = Math.min(reserve, Math.max(1, placement.ore().depletionRate()));
        data.setUsed(placement.poolKey(), placement.ore(), used + step, level.getGameTime());
        return true;
    }

    private static boolean endless(Placement placement) {
        return placement.ore().infinite() || TConfigs.server().oreGen.infiniteVeins.get();
    }

    public static void setReserve(ServerLevel level, ChunkPos pos, int amount) {
        Placement placement = placement(level, pos);
        if (!placement.hasOre()) return;
        ReserveSavedData.get(level).setUsed(placement.poolKey(), placement.ore(), placement.pool() - amount,
                level.getGameTime());
    }

    public static void reset(ServerLevel level, ChunkPos pos) {
        Placement placement = placement(level, pos);
        if (!placement.hasOre()) return;
        ReserveSavedData.get(level).setUsed(placement.poolKey(), placement.ore(), 0, level.getGameTime());
    }

    public static float getYieldChance(ServerLevel level, ChunkPos pos) {
        return YieldCalculator.chance(placement(level, pos));
    }

    public static boolean isClusterCenter(ServerLevel level, ChunkPos pos) {
        return placement(level, pos).mother();
    }

    public static ChunkPos getMotherPos(ServerLevel level, ChunkPos pos) {
        return placement(level, pos).motherPos();
    }

    public static float getDistanceFromMother(ServerLevel level, ChunkPos pos) {
        Placement placement = placement(level, pos);
        return placement.cluster() ? placement.dist() : -1f;
    }
}
