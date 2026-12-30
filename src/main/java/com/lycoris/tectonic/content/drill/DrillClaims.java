package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.content.ore.OreDeposits;
import com.lycoris.tectonic.foundation.PlacePermission;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;

public final class DrillClaims {
    private DrillClaims() {}

    public static boolean veinAllows(ServerLevel level, ChunkPos mining, int y, Player player) {
        ChunkPos mother = OreDeposits.getMotherPos(level, mining);
        return mother == null || PlacePermission.allows(level,
                new BlockPos(mother.getMiddleBlockX(), y, mother.getMiddleBlockZ()), player);
    }

    public static void refuse(Player player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
        player.containerMenu.sendAllDataToRemote();
    }
}
