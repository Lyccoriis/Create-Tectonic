package com.lycoris.tectonic.content.pneumatics;

import com.lycoris.tectonic.content.head.HeadBranch;
import com.lycoris.tectonic.content.head.HeadStats.PneumaticStats;
import com.lycoris.tectonic.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

public class VeinMinerHelper {
    public static void tryVeinMine(ServerPlayer player, ItemStack drill, BlockPos origin, BlockState originState,
                                   ServerLevel level, int maxBlocks) {
        if (player.isShiftKeyDown()) return;
        if (!originState.is(Tags.Blocks.ORES)) return;

        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();

        queue.add(origin);
        visited.add(origin);

        int minedCount = 0;
        Block targetBlock = originState.getBlock();
        String headTypeName = drill.get(ModDataComponents.PNEUMATIC_DRILL_HEAD.get());
        PneumaticStats stats = PneumaticDrillPerks.statsOf(headTypeName);
        boolean quartz = PneumaticDrillPerks.specOf(headTypeName).branch() == HeadBranch.QUARTZ;

        while (!queue.isEmpty()) {
            BlockPos currentPos = queue.poll();

            for (Direction dir : Direction.values()) {
                BlockPos nextPos = currentPos.relative(dir);

                if (!visited.add(nextPos)) continue;

                BlockState nextState = level.getBlockState(nextPos);
                if (!nextState.is(targetBlock)) continue;
                if (!BacktankHelper.hasAir(player, drill)) return;

                boolean silkTouch = level.random.nextFloat() < stats.silkChance();
                if (!PneumaticDrillEvents.breakExtra(player, drill, nextPos, silkTouch)) continue;

                if (quartz) {
                    PneumaticDrillEvents.spendAir(player, drill, nextPos, stats);
                } else if (PneumaticDrillPerks.applyPerks(player, drill, nextPos, nextState, level, true)) {
                    BacktankHelper.tryConsumeAir(player, drill);
                }

                minedCount++;
                queue.add(nextPos);

                if (minedCount >= maxBlocks) return;
            }
        }
    }
}
