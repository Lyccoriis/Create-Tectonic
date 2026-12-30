package com.lycoris.tectonic.client.tooltip;

import com.lycoris.tectonic.client.compass.CompassClient;
import com.lycoris.tectonic.content.compass.RedBrassCompassItem;
import com.simibubi.create.foundation.item.TooltipHelper;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;

final class CompassTooltip implements TooltipModifier {
    @Override
    public void modify(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> tooltip = event.getToolTip();
        boolean shiftHeld = Screen.hasShiftDown();

        if (!RedBrassCompassItem.isBound(stack)) {
            tooltip.add(TooltipText.colored(ChatFormatting.GRAY, "compass.unbound"));
        } else if (CompassClient.isInCorrectDimension(stack)) {
            tooltip.add(TooltipText.colored(ChatFormatting.GOLD, "compass.bound",
                    RedBrassCompassItem.getBoundChunkX(stack), RedBrassCompassItem.getBoundChunkZ(stack)));
        } else {
            tooltip.add(TooltipText.colored(ChatFormatting.GOLD, "compass.bound_unknown"));
            tooltip.add(TooltipText.colored(ChatFormatting.RED, "compass.wrong_dimension"));
        }

        tooltip.add(TooltipHelper.holdShift(FontHelper.Palette.GRAY, shiftHeld));

        if (shiftHeld) {
            tooltip.add(TooltipText.colored(ChatFormatting.GRAY, "compass.hint.1"));
            tooltip.add(TooltipText.colored(ChatFormatting.GRAY, "compass.hint.2"));
        }
    }
}
