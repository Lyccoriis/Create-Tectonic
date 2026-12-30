package com.lycoris.tectonic.client.tooltip;

import com.lycoris.tectonic.content.head.HeadBranch;
import com.lycoris.tectonic.content.head.HeadStats;
import com.lycoris.tectonic.content.head.HeadTier;
import com.lycoris.tectonic.content.pneumatics.BacktankHelper;
import com.lycoris.tectonic.content.pneumatics.PneumaticDrillPerks;
import com.lycoris.tectonic.foundation.TextUtil;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.simibubi.create.foundation.item.TooltipHelper;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;
import java.util.Locale;

final class PneumaticDrillTooltip implements TooltipModifier {
    @Override
    public void modify(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        List<Component> tooltip = event.getToolTip();
        String headTypeName = stack.get(ModDataComponents.PNEUMATIC_DRILL_HEAD.get());

        MutableComponent head = headTypeName == null
                ? TooltipText.colored(ChatFormatting.RED, "pneumatic.none")
                : Component.literal(TextUtil.capitalize(headTypeName.toLowerCase(Locale.ROOT).replace('_', ' ')))
                        .withStyle(ChatFormatting.GRAY);
        tooltip.add(TooltipText.colored(ChatFormatting.GRAY, "pneumatic.head").append(head));

        int buffer = stack.getOrDefault(ModDataComponents.DRILL_AIR.get(), BacktankHelper.DRILL_BUFFER_MAX);
        tooltip.add(TooltipText.colored(ChatFormatting.GRAY, "pneumatic.air")
                .append(Component.literal(buffer + " / " + BacktankHelper.DRILL_BUFFER_MAX + " mB")
                        .withStyle(ChatFormatting.GRAY)));

        if (headTypeName == null) return;

        boolean shiftHeld = Screen.hasShiftDown();
        tooltip.add(TooltipHelper.holdShift(FontHelper.Palette.GRAY, shiftHeld));

        if (!shiftHeld) return;

        boolean hasAir = player != null && BacktankHelper.hasAir(player, stack);
        HeadBranch branch = PneumaticDrillPerks.specOf(headTypeName).branch();
        HeadStats.PneumaticStats stats = PneumaticDrillPerks.statsOf(headTypeName);
        HeadTier baseTier = PneumaticDrillPerks.getBaseTier(headTypeName);
        boolean isNetherite = baseTier == HeadTier.NETHERITE;

        if (!hasAir) {
            appendNoAir(tooltip);
            return;
        }

        switch (branch) {
            case MAIN     -> appendMainPerks(tooltip, stats, isNetherite);
            case AMETHYST -> appendAmethystPerks(tooltip, baseTier, stats, isNetherite);
            case QUARTZ   -> appendQuartzPerks(tooltip, stats, isNetherite);
            case OBSIDIAN -> appendObsidianPerks(tooltip, stats);
        }
    }

    private static void appendMainPerks(List<Component> tooltip, HeadStats.PneumaticStats stats, boolean isNetherite) {
        tooltip.add(perkHeader("speed_boost"));
        perkLines(tooltip, "speed_boost", 1);
        tooltip.add(currentLine(String.format(Locale.ROOT, "%.2fx", stats.speedMultiplier())));

        if (isNetherite) appendAreaMining(tooltip, stats, null);
    }

    private static void appendAmethystPerks(List<Component> tooltip, HeadTier tier, HeadStats.PneumaticStats stats, boolean isNetherite) {
        String level = switch (tier) {
            case BRASS     -> "II";
            case DIAMOND   -> "III";
            case NETHERITE -> "IV";
            default        -> "I";
        };
        tooltip.add(perkHeader("fortune"));
        perkLines(tooltip, "fortune", 1);
        tooltip.add(currentLine(TooltipText.text("perk.fortune_level", level).getString()));

        if (isNetherite) appendAreaMining(tooltip, stats, null);
    }

    private static void appendQuartzPerks(List<Component> tooltip, HeadStats.PneumaticStats stats, boolean isNetherite) {
        String silkChance = Math.round(stats.silkChance() * 100.0) + "%";
        String airSaveChance = Math.round(stats.airSaveChance() * 100.0) + "%";

        tooltip.add(perkHeader("silk"));
        perkLines(tooltip, "silk", 1);
        tooltip.add(currentLine(TooltipText.text("perk.chance", silkChance).getString()));

        tooltip.add(perkHeader("air_saver"));
        perkLines(tooltip, "air_saver", 1);
        tooltip.add(currentLine(TooltipText.text("perk.chance", airSaveChance).getString()));

        if (isNetherite) appendAreaMining(tooltip, stats, "area_silk");
    }

    private static void appendObsidianPerks(List<Component> tooltip, HeadStats.PneumaticStats stats) {
        tooltip.add(perkHeader("heavy_duty"));
        tooltip.add(perkLine("area.1"));
        tooltip.add(currentLine(aoeLabel(stats)));

        tooltip.add(perkHeader("penalty"));
        perkLines(tooltip, "penalty", 1);
        tooltip.add(currentLine(String.format(Locale.ROOT, "%.2fx", stats.speedMultiplier())));
    }

    private static void appendAreaMining(List<Component> tooltip, HeadStats.PneumaticStats stats, String extraKey) {
        tooltip.add(perkHeader("area"));
        tooltip.add(perkLine("area.1"));
        if (extraKey != null) tooltip.add(perkLine("area." + extraKey));
        tooltip.add(currentLine(aoeLabel(stats)));
    }

    private static void appendNoAir(List<Component> tooltip) {
        tooltip.add(TooltipText.colored(ChatFormatting.RED, "perk.no_air"));
        tooltip.add(perkLine("no_air.1"));
        tooltip.add(currentLine(TooltipText.text("perk.no_air_speed").getString()));
    }

    private static String aoeLabel(HeadStats.PneumaticStats stats) {
        return stats.aoeSize() + "x" + stats.aoeSize();
    }

    private static MutableComponent perkHeader(String key) {
        return TooltipText.colored(ChatFormatting.LIGHT_PURPLE, "perk." + key);
    }

    private static MutableComponent perkLine(String key) {
        return TooltipText.indented(ChatFormatting.GRAY, "perk." + key);
    }

    private static void perkLines(List<Component> tooltip, String key, int count) {
        for (int i = 1; i <= count; i++) tooltip.add(perkLine(key + "." + i));
    }

    private static MutableComponent currentLine(String value) {
        return TooltipText.indented(ChatFormatting.GRAY, "perk.current")
                .append(Component.literal(value).withStyle(ChatFormatting.GREEN));
    }
}
