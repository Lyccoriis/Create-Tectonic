package com.lycoris.tectonic.client.tooltip;

import com.simibubi.create.foundation.item.TooltipModifier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

final class ReserveTooltip implements TooltipModifier {
    @Override
    public void modify(ItemTooltipEvent event) {
        event.getToolTip().add(TooltipText.text("mod_name")
                .withStyle(Style.EMPTY.withColor(ChatFormatting.BLUE).withItalic(true)));
    }
}
