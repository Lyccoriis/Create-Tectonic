package com.lycoris.tectonic.foundation;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public class TectonicMessage {
    private static Component build(Component message) {
        return Component.empty()
                .append(Component.literal("[").withStyle(s -> s.withColor(0xAA0000)))
                .append(Component.literal("Tectonic").withStyle(s -> s.withColor(0xAA0000).withBold(true)))
                .append(Component.literal("] ").withStyle(s -> s.withColor(0xAA0000)))
                .append(message.copy().withStyle(s -> s.withColor(0xFFAA00)));
    }

    public static void toPlayer(ServerPlayer player, Component message) {
        player.sendSystemMessage(build(message));
    }

    public static void toOps(List<ServerPlayer> players, Component message) {
        for (ServerPlayer player : players) {
            toPlayer(player, message);
        }
    }

    public static void toLevel(ServerLevel level, Component message) {
        for (ServerPlayer player : level.players()) {
            toPlayer(player, message);
        }
    }
}
