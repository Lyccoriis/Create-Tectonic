package com.lycoris.tectonic.foundation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class BreakPermission {
    private BreakPermission() {}

    public static final class Probe extends BlockEvent.BreakEvent {
        private Probe(Level level, BlockPos pos, Player player) {
            super(level, pos, level.getBlockState(pos), player);
        }
    }

    public static boolean allows(Level level, BlockPos pos, Player player) {
        return !NeoForge.EVENT_BUS.post(new Probe(level, pos, player)).isCanceled();
    }
}
