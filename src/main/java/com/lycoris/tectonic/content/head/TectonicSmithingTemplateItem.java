package com.lycoris.tectonic.content.head;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.Locale;

public class TectonicSmithingTemplateItem extends Item {
    public enum TemplateType {
        AMETHYST,
        OBSIDIAN,
        QUARTZ
    }

    private final TemplateType type;

    public TectonicSmithingTemplateItem(Properties properties, TemplateType type) {
        super(properties);
        this.type = type;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("gui.create_tectonic.smithing_template.ingredients").withStyle(ChatFormatting.BLUE));

        String id = type.name().toLowerCase(Locale.ROOT);
        tooltip.add(Component.translatable("gui.create_tectonic.smithing_template.upgrade_" + id).withStyle(ChatFormatting.GRAY));

        tooltip.add(Component.empty());

        tooltip.add(Component.translatable("gui.create_tectonic.smithing_template.applies_to").withStyle(ChatFormatting.GRAY));

        tooltip.add(Component.translatable("gui.create_tectonic.smithing_template.heads").withStyle(ChatFormatting.BLUE));

        tooltip.add(Component.translatable("gui.create_tectonic.smithing_template.ingredients_label").withStyle(ChatFormatting.GRAY));

        tooltip.add(Component.translatable("gui.create_tectonic.smithing_template.item_" + id).withStyle(ChatFormatting.BLUE));

        super.appendHoverText(stack, context, tooltip, flag);
    }
}