package com.lycoris.tectonic.foundation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class PartBreaking {
    private PartBreaking() {
    }

    public static void breakRoot(Level level, BlockPos root, Player player) {
        boolean drop = !player.isCreative() && player.hasCorrectToolForDrops(level.getBlockState(root));
        level.destroyBlock(root, drop, player);
    }
}
