package com.lycoris.tectonic.client.pneumatics;

import com.lycoris.tectonic.content.pneumatics.PneumaticDrillItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = "create_tectonic")
public class DrillMovementHandler {
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) return;
        if (!(player.getMainHandItem().getItem() instanceof PneumaticDrillItem)) return;
        if (!Minecraft.getInstance().options.keyAttack.isDown()) return;

        if (Minecraft.getInstance().options.keySprint.isDown()
                && (player.input.forwardImpulse != 0 || player.input.leftImpulse != 0)
                && player.getFoodData().getFoodLevel() > 6
                && !player.isCrouching()) {
            player.setSprinting(true);
        }
    }
}