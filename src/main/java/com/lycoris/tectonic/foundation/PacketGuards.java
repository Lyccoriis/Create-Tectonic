package com.lycoris.tectonic.foundation;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class PacketGuards {
    public static final int MAX_CHUNK_COORD = 1_875_000;

    private static final Map<UUID, EnumMap<Limit, double[]>> BUCKETS = new HashMap<>();

    public enum Limit {
        EDIT(10, 0.2),
        REQUEST(6, 0.1),
        REGION(32, 0.4),
        INPUT(20, 0.5);

        private final int burst;
        private final double perTick;

        Limit(int burst, double perTick) {
            this.burst = burst;
            this.perTick = perTick;
        }
    }

    private PacketGuards() {}

    public static Optional<ServerPlayer> player(IPayloadContext ctx, Limit limit) {
        return player(ctx).filter(player -> take(player, limit));
    }

    public static void forget(UUID id) {
        BUCKETS.remove(id);
    }

    private static boolean take(ServerPlayer player, Limit limit) {
        long now = player.server.getTickCount();
        double[] bucket = BUCKETS
                .computeIfAbsent(player.getUUID(), id -> new EnumMap<>(Limit.class))
                .computeIfAbsent(limit, l -> new double[]{l.burst, now});
        bucket[0] = Math.min(limit.burst, bucket[0] + (now - bucket[1]) * limit.perTick);
        bucket[1] = now;
        if (bucket[0] < 1) return false;
        bucket[0] -= 1;
        return true;
    }

    public static Optional<ServerPlayer> player(IPayloadContext ctx) {
        if (!ctx.flow().isServerbound()) return Optional.empty();
        if (!(ctx.player() instanceof ServerPlayer player)) return Optional.empty();
        if (player.isSpectator()) return Optional.empty();
        return Optional.of(player);
    }

    public static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos);
    }

    public static boolean holding(ServerPlayer player, Class<? extends Item> type) {
        return type.isInstance(player.getMainHandItem().getItem())
                || type.isInstance(player.getOffhandItem().getItem());
    }

    public static boolean chunkInRange(long chunkX, long chunkZ) {
        return Math.abs(chunkX) <= MAX_CHUNK_COORD && Math.abs(chunkZ) <= MAX_CHUNK_COORD;
    }

    public static <T> List<T> capped(List<T> list, int max) {
        return list.size() <= max ? list : list.subList(0, max);
    }
}
