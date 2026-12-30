package com.lycoris.tectonic.client.tooltip;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.content.head.DrillHeadItem.HeadType;
import com.lycoris.tectonic.content.head.HeadStats;
import com.simibubi.create.foundation.item.TooltipHelper;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class HeadTooltip implements TooltipModifier {
    @Override
    public void modify(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof DrillHeadItem item)) return;
        HeadType headType = item.getHeadType();
        if (headType == HeadType.CREATIVE) return;

        boolean shiftHeld = Screen.hasShiftDown();
        List<Component> lines = new ArrayList<>();
        lines.add(TooltipHelper.holdShift(FontHelper.Palette.GRAY, shiftHeld));
        if (shiftHeld) {
            appendTectonicSection(lines, headType);
            appendPneumaticSection(lines, headType);
        }
        event.getToolTip().addAll(1, lines);
    }

    private static void appendTectonicSection(List<Component> lines, HeadType headType) {
        lines.add(TooltipText.colored(ChatFormatting.GOLD, "head.in_tectonic"));
        HeadStats stats = headType.spec().stats();
        double speed = TConfigs.serverLoaded() ? TConfigs.server().drills.headSpeedMultiplier.get() : 1;
        addStat(lines, "efficiency", Math.round(100.0 * speed / stats.cycleMultiplier()) + "%", "head.efficiency", 1);
        switch (headType.spec().branch()) {
            case MAIN -> {}
            case AMETHYST -> {
                addStat(lines, "fortune", numeral(headType), "head.fortune_amethyst", 1);
                addStat(lines, "su_cost", String.format("%.2fx", stats.stressMultiplier()), "head.su_amethyst", 1);
            }
            case QUARTZ -> {
                addStat(lines, "su_cost", String.format("%.2fx", stats.stressMultiplier()), "head.su_quartz", 1);
                addStat(lines, "volatile", Math.round(stats.extraReserveChance() * 100.0) + "%",
                        "head.volatile", 1);
            }
            case OBSIDIAN -> addStat(lines, "unbreaking", "", "head.unbreaking", 1);
        }
    }

    private static void appendPneumaticSection(List<Component> lines, HeadType headType) {
        lines.add(TooltipText.colored(ChatFormatting.GOLD, "head.in_pneumatic"));
        HeadStats.PneumaticStats pneumatic = headType.spec().stats().pneumatic();
        String aoe = pneumatic.aoeSize() + "x" + pneumatic.aoeSize();
        switch (headType.spec().branch()) {
            case MAIN -> {
                addStat(lines, "speed", String.format(Locale.ROOT, "%.2fx", pneumatic.speedMultiplier()), null, 0);
                if (pneumatic.aoeSize() > 0) addStat(lines, "aoe", aoe, null, 0);
            }
            case AMETHYST -> {
                addStat(lines, "fortune", numeral(headType), null, 0);
                if (pneumatic.aoeSize() > 0) addStat(lines, "aoe", aoe, null, 0);
            }
            case QUARTZ -> {
                addStat(lines, "silk_touch", Math.round(pneumatic.silkChance() * 100.0) + "%", null, 0);
                addStat(lines, "air_save", Math.round(pneumatic.airSaveChance() * 100.0) + "%", null, 0);
                if (pneumatic.aoeSize() > 0) addStat(lines, "aoe", aoe, null, 0);
            }
            case OBSIDIAN -> {
                addStat(lines, "aoe", aoe, null, 0);
                addStat(lines, "speed_penalty", String.format(Locale.ROOT, "%.2fx", pneumatic.speedMultiplier()), null, 0);
            }
        }
    }

    private static void addStat(List<Component> lines, String label, String value, String explainKey, int explainLines) {
        lines.add(TooltipText.stat(ChatFormatting.LIGHT_PURPLE, ChatFormatting.GREEN, label, value));
        for (int i = 1; i <= explainLines; i++) {
            lines.add(TooltipText.indented(ChatFormatting.GRAY, explainKey + "." + i));
        }
    }

    private static String numeral(HeadType headType) {
        return switch (headType.spec().tier()) {
            case IRON -> "I";
            case BRASS -> "II";
            case DIAMOND -> "III";
            case NETHERITE -> "IV";
            case CREATIVE -> "";
        };
    }
}
