package com.lycoris.tectonic.client.pneumatics;

import com.lycoris.tectonic.client.compendium.SurveyColorCache;
import com.lycoris.tectonic.content.ore.ClientOreTable;
import com.lycoris.tectonic.content.pneumatics.DrillMiningTracker;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = "create_tectonic")
public class DrillClientLifecycle {
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        DrillMiningTracker.clear();
        SurveyColorCache.clear();
        ClientOreTable.clear();
    }
}