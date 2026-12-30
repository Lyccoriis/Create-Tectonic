package com.lycoris.tectonic.content.pneumatics;

import com.lycoris.tectonic.foundation.PacketGuards;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public final class PneumaticPackets {
    private PneumaticPackets() {}

    public static void miningRequest(ServerPlayer player, DrillMiningPayload payload) {
        if (!payload.drilling() || PacketGuards.holding(player, PneumaticDrillItem.class)) {
            PacketDistributor.sendToPlayersTrackingEntity(player, new DrillMiningPayload(player.getId(), payload.drilling()));
        }
    }
}
