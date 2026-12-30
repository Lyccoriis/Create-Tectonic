package com.lycoris.tectonic.content.ore;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.compass.CompassScan;
import com.lycoris.tectonic.content.compendium.CompendiumMenu;
import com.lycoris.tectonic.content.ore.gen.OreLayout;
import com.lycoris.tectonic.content.ore.gen.ReserveSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = CreateTectonic.MOD_ID)
public final class OreReestablish {
    private static final int CONFIRM_TICKS = 600;
    private static final String CONFIRM_COMMAND = "/createtectonic reestablish confirm";
    private static final String KEY = "command.create_tectonic.reestablish.";
    private static final Map<String, Integer> PENDING = new HashMap<>();

    private OreReestablish() {}

    public static int warn(CommandSourceStack source) {
        PENDING.put(senderOf(source), source.getServer().getTickCount() + CONFIRM_TICKS);
        source.sendSuccess(() -> Component.translatable(KEY + "warning").withStyle(ChatFormatting.RED), false);
        source.sendSuccess(() -> Component.translatable(KEY + "confirm", CONFIRM_COMMAND, CONFIRM_TICKS / 20)
                .withStyle(style -> style
                        .withColor(ChatFormatting.GOLD)
                        .withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, CONFIRM_COMMAND))), false);
        return 1;
    }

    public static int confirm(CommandSourceStack source) {
        Integer expires = PENDING.remove(senderOf(source));
        MinecraftServer server = source.getServer();
        if (expires == null || server.getTickCount() > expires) {
            source.sendFailure(Component.translatable(KEY + "expired"));
            return 0;
        }
        int veins = run(server);
        source.sendSuccess(() -> Component.translatable(KEY + "done", veins), true);
        return 1;
    }

    private static int run(MinecraftServer server) {
        ReserveSavedData.get(server.overworld()).nextGeneration();
        int veins = 0;
        for (ServerLevel level : server.getAllLevels()) {
            veins += ReserveSavedData.get(level).clearUsed();
            OreLayout.invalidate(level);
        }
        PacketDistributor.sendToAllPlayers(new OreTableSyncPayload(OreTable.server().all()));
        CompassScan.forgetAll();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof CompendiumMenu) player.closeContainer();
        }
        return veins;
    }

    private static String senderOf(CommandSourceStack source) {
        return source.getEntity() != null ? source.getEntity().getStringUUID() : "#" + source.getTextName();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        PENDING.clear();
    }
}
