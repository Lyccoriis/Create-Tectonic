package com.lycoris.tectonic.client.tooltip;

import com.lycoris.tectonic.content.survey.sampling.BagContents;
import com.lycoris.tectonic.content.survey.sampling.FieldSampleBagItem;
import com.lycoris.tectonic.content.survey.sampling.RockSampleItem;
import com.simibubi.create.foundation.item.TooltipHelper;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;

final class FieldSampleBagTooltip implements TooltipModifier {
    @Override
    public void modify(ItemTooltipEvent event) {
        BagContents contents = FieldSampleBagItem.contents(event.getItemStack());
        if (contents.pockets().isEmpty()) return;

        List<Component> tooltip = event.getToolTip();
        boolean shiftHeld = Screen.hasShiftDown();
        tooltip.add(TooltipHelper.holdShift(FontHelper.Palette.GRAY, shiftHeld));
        if (!shiftHeld) return;

        for (int i = 0; i < contents.pockets().size(); i++) {
            ItemStack face = contents.face(i);
            Component name = face.getItem() instanceof RockSampleItem
                    ? TooltipText.colored(ChatFormatting.GRAY, "bag.samples")
                    : face.getHoverName().copy().withStyle(ChatFormatting.GRAY);
            tooltip.add(Component.literal("  ").append(name)
                    .append(Component.literal(" x" + contents.count(i)).withStyle(ChatFormatting.WHITE)));
        }
    }
}
