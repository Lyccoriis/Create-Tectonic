package com.lycoris.tectonic;

import com.lycoris.tectonic.content.compass.CompassScan;
import com.lycoris.tectonic.content.ore.OreTable;
import com.lycoris.tectonic.content.ore.OreTableLoader;
import com.lycoris.tectonic.content.ore.OreTableSyncPayload;
import com.lycoris.tectonic.foundation.PacketGuards;
import com.lycoris.tectonic.registry.ModDataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = CreateTectonic.MOD_ID)
public class CommonEvents {
    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new OreTableLoader());
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        PacketGuards.forget(event.getEntity().getUUID());
        CompassScan.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        event.getItemEntity().getItem().remove(ModDataComponents.KEPT_OUT.get());
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(player ->
                PacketDistributor.sendToPlayer(player, new OreTableSyncPayload(OreTable.server().all())));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) CompassScan.tick(player);
    }
}
