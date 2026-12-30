package com.lycoris.tectonic.content.ore;

import com.lycoris.tectonic.content.ore.gen.OreLayout;
import com.lycoris.tectonic.content.ore.gen.Placement;
import com.lycoris.tectonic.foundation.TectonicMessage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class VeinSearch {
    public static final int DEFAULT_RADIUS = 64;
    public static final int MAX_RADIUS = 256;
    private static final String KEY = "command.create_tectonic.vein.";
    private static final int LIMIT = 5;
    private static final int TEXT = 0xFFAA00;
    private static final int LINK = 0x55FFFF;

    private record Hit(OreDefinition ore, ChunkPos chunk, double blocks, int reserve) {}

    private VeinSearch() {}

    public static int nearest(ServerPlayer player, ResourceLocation ore) {
        return run(player, ore, 0, Integer.MAX_VALUE, MAX_RADIUS, 1);
    }

    public static int find(ServerPlayer player, ResourceLocation ore, int min, int max, int radius) {
        if (min > max) {
            TectonicMessage.toPlayer(player, Component.translatable(KEY + "min_over_max"));
            return 0;
        }
        return run(player, ore, min, max, radius, LIMIT);
    }

    private static int run(ServerPlayer player, ResourceLocation ore, int min, int max, int radius, int limit) {
        ServerLevel level = player.serverLevel();
        List<OreDefinition> table = OreTable.server().forDimension(level.dimension().location());
        if (table.isEmpty()) {
            TectonicMessage.toPlayer(player, Component.translatable(KEY + "no_table"));
            return 0;
        }
        OreDefinition wanted = null;
        if (ore != null && !(ore.getNamespace().equals("minecraft") && ore.getPath().equals("any"))) {
            for (OreDefinition def : table) {
                if (def.id().equals(ore)) wanted = def;
            }
            if (wanted == null) {
                TectonicMessage.toPlayer(player, Component.translatable(KEY + "unknown_ore", ore.toString()));
                return 0;
            }
        }
        List<Hit> hits = search(level, player.blockPosition(), wanted, min, max, radius);
        if (hits.isEmpty()) {
            TectonicMessage.toPlayer(player, Component.translatable(KEY + "none", radius));
            return 0;
        }
        hits.sort(Comparator.comparingDouble(Hit::blocks));
        TectonicMessage.toPlayer(player, Component.translatable(KEY + "closest", radius));
        for (Hit hit : hits.subList(0, Math.min(limit, hits.size()))) {
            player.sendSystemMessage(line(hit));
        }
        return 1;
    }

    private static List<Hit> search(ServerLevel level, BlockPos from, OreDefinition wanted, int min, int max, int radius) {
        OreLayout layout = OreLayout.of(level);
        int fromX = from.getX() >> 4;
        int fromZ = from.getZ() >> 4;
        List<Hit> hits = new ArrayList<>();
        for (int gx = Math.floorDiv(fromX - radius, OreLayout.CELL); gx <= Math.floorDiv(fromX + radius, OreLayout.CELL); gx++) {
            for (int gz = Math.floorDiv(fromZ - radius, OreLayout.CELL); gz <= Math.floorDiv(fromZ + radius, OreLayout.CELL); gz++) {
                Placement mother = layout.motherOf(gx, gz);
                if (!mother.hasOre() || wanted != null && mother.ore() != wanted) continue;
                ChunkPos chunk = new ChunkPos(mother.poolKey());
                int dx = chunk.x - fromX;
                int dz = chunk.z - fromZ;
                if (dx * dx + dz * dz > radius * radius) continue;
                int reserve = OreDeposits.reserve(level, mother);
                if (reserve < min || reserve > max) continue;
                double blocks = Math.hypot(chunk.getMiddleBlockX() - from.getX(), chunk.getMiddleBlockZ() - from.getZ());
                hits.add(new Hit(mother.ore(), chunk, blocks, reserve));
            }
        }
        return hits;
    }

    private static Component line(Hit hit) {
        int x = hit.chunk.getMiddleBlockX();
        int z = hit.chunk.getMiddleBlockZ();
        MutableComponent where = Component.literal("x " + x + ", z " + z).withStyle(style -> style
                .withColor(LINK)
                .withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/tp @s " + x + " ~ " + z)));
        Component reserve = hit.reserve <= 0
                ? Component.translatable(KEY + "depleted")
                : Component.translatable(KEY + "reserve", hit.reserve);
        return Component.translatable(KEY + "line", hit.ore.id().toString(), hit.chunk.x, hit.chunk.z)
                .withStyle(style -> style.withColor(TEXT))
                .append(where)
                .append(Component.translatable(KEY + "away", Math.round(hit.blocks), reserve)
                        .withStyle(style -> style.withColor(TEXT)));
    }
}
