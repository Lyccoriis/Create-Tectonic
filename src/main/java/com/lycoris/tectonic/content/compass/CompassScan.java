package com.lycoris.tectonic.content.compass;

import com.lycoris.tectonic.content.ore.OreDefinition;
import com.lycoris.tectonic.content.ore.OreDeposits;
import com.lycoris.tectonic.content.ore.OreTable;
import com.lycoris.tectonic.content.ore.gen.OreLayout;
import com.lycoris.tectonic.content.ore.gen.Placement;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CompassScan {
    private static final int INTERVAL = 40;
    private static final int REFRESH = 400;
    private static final int MOVE_SQUARED = 16;
    private static final Map<UUID, Memory[]> MEMORY = new HashMap<>();

    private static final class Memory {
        long tick = Long.MIN_VALUE;
        BlockPos pos = BlockPos.ZERO;
        String dimension = "";
        CompassScanPacket sent;
    }

    private CompassScan() {}

    public static void forget(UUID id) {
        MEMORY.remove(id);
    }

    public static void forgetAll() {
        MEMORY.clear();
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % INTERVAL != 0) return;
        RedBrassCompassItem[] items = new RedBrassCompassItem[1];
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof RedBrassCompassItem item && items[item.kind()] == null) {
                items[item.kind()] = item;
            }
        }
        for (int kind = 0; kind < items.length; kind++) {
            if (items[kind] != null) update(player, items[kind]);
        }
    }

    private static void update(ServerPlayer player, RedBrassCompassItem item) {
        Memory[] memories = MEMORY.computeIfAbsent(player.getUUID(), id -> new Memory[1]);
        Memory memory = memories[item.kind()];
        if (memory == null) {
            memory = new Memory();
            memories[item.kind()] = memory;
        }
        String dimension = player.level().dimension().location().toString();
        long now = player.server.getTickCount();
        boolean same = memory.dimension.equals(dimension)
                && memory.pos.distSqr(player.blockPosition()) <= MOVE_SQUARED && now - memory.tick < REFRESH;
        if (same) return;
        memory.tick = now;
        memory.pos = player.blockPosition();
        memory.dimension = dimension;
        CompassScanPacket result = scan(player, item, dimension);
        if (result.equals(memory.sent)) return;
        memory.sent = result;
        PacketDistributor.sendToPlayer(player, result);
    }

    private static CompassScanPacket scan(ServerPlayer player, RedBrassCompassItem item, String dimension) {
        ServerLevel level = player.serverLevel();
        ResourceLocation id = level.dimension().location();
        List<OreDefinition> table = OreTable.server().forDimension(id);
        if (table.isEmpty() || !item.worksIn(id)) {
            return new CompassScanPacket(item.kind(), CompassScanPacket.NO_TABLE, 0, 0, "", 0, dimension);
        }
        OreLayout layout = OreLayout.of(level);
        int radius = item.rangeChunks();
        int fromX = player.blockPosition().getX() >> 4;
        int fromZ = player.blockPosition().getZ() >> 4;
        double bestBlocks = Double.MAX_VALUE;
        int bestReserve = 0;
        ChunkPos best = null;
        OreDefinition bestOre = null;
        for (int gx = Math.floorDiv(fromX - radius, OreLayout.CELL); gx <= Math.floorDiv(fromX + radius, OreLayout.CELL); gx++) {
            for (int gz = Math.floorDiv(fromZ - radius, OreLayout.CELL); gz <= Math.floorDiv(fromZ + radius, OreLayout.CELL); gz++) {
                Placement mother = layout.motherOf(gx, gz);
                if (!mother.hasOre()) continue;
                ChunkPos chunk = new ChunkPos(mother.poolKey());
                int dx = chunk.x - fromX;
                int dz = chunk.z - fromZ;
                if (dx * dx + dz * dz > radius * radius) continue;
                double blocks = Math.hypot(chunk.getMiddleBlockX() - player.getX(), chunk.getMiddleBlockZ() - player.getZ());
                if (blocks >= bestBlocks) continue;
                int reserve = OreDeposits.reserve(level, mother);
                if (reserve <= 0) continue;
                bestBlocks = blocks;
                bestReserve = reserve;
                best = chunk;
                bestOre = mother.ore();
            }
        }
        if (best == null) {
            return new CompassScanPacket(item.kind(), CompassScanPacket.NONE_IN_RANGE, 0, 0, "", 0, dimension);
        }
        return new CompassScanPacket(item.kind(), CompassScanPacket.FOUND, best.getMiddleBlockX(), best.getMiddleBlockZ(),
                bestOre.id().toString(), bestReserve, dimension);
    }
}
