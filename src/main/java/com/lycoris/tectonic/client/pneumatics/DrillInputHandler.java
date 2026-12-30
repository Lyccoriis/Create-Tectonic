package com.lycoris.tectonic.client.pneumatics;

import com.lycoris.tectonic.content.pneumatics.DrillMiningTracker;
import com.lycoris.tectonic.content.pneumatics.PneumaticDrillItem;
import com.lycoris.tectonic.content.pneumatics.DrillMiningPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(value = Dist.CLIENT, modid = "create_tectonic")
public class DrillInputHandler {
    private static boolean wasDrilling;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        boolean holdingDrill = player.getMainHandItem().getItem()
                instanceof PneumaticDrillItem;

        boolean isDrilling = holdingDrill
                && mc.options.keyAttack.isDown();

        if (isDrilling != wasDrilling) {
            wasDrilling = isDrilling;
            DrillMiningTracker.setDrilling(player.getUUID(), isDrilling);
            PacketDistributor.sendToServer(new DrillMiningPayload(player.getId(), isDrilling));
        }
    }
}