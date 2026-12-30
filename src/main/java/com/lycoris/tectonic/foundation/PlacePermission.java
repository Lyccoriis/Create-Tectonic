package com.lycoris.tectonic.foundation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class PlacePermission {
    private PlacePermission() {}

    public static boolean allows(Level level, BlockPos pos, Player player) {
        return !NeoForge.EVENT_BUS
                .post(new BlockEvent.EntityPlaceEvent(BlockSnapshot.create(level.dimension(), level, pos),
                        level.getBlockState(pos.below()), player))
                .isCanceled();
    }
}
