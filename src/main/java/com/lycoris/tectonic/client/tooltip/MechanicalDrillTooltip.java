package com.lycoris.tectonic.client.tooltip;

import com.lycoris.tectonic.content.head.DrillHeadItem.HeadType;
import com.lycoris.tectonic.content.head.FortuneRoll;
import com.lycoris.tectonic.content.head.HeadBranch;
import com.lycoris.tectonic.content.head.HeadSpec;
import com.lycoris.tectonic.content.head.HeadStats.MechanicalStats;
import com.lycoris.tectonic.content.head.HeadTier;
import com.lycoris.tectonic.registry.ModBlocks;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.content.kinetics.base.IRotate.StressImpact;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipHelper;
import com.simibubi.create.foundation.item.TooltipModifier;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.infrastructure.config.AllConfigs;
import com.simibubi.create.infrastructure.config.CKinetics;
import net.createmod.catnip.lang.FontHelper;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class MechanicalDrillTooltip implements TooltipModifier {
    @Override
    public void modify(ItemTooltipEvent event) {
        HeadType headType = event.getItemStack().get(ModDataComponents.HEAD_TYPE.get());
        if (headType != null) addHeadLines(event, headType);
        addStressLines(event, headType == null ? HeadType.IRON : headType);
    }

    private static void addHeadLines(ItemTooltipEvent event, HeadType headType) {
        boolean shiftHeld = Screen.hasShiftDown();
        List<Component> lines = new ArrayList<>();
        lines.add(TooltipHelper.holdShift(FontHelper.Palette.GRAY, shiftHeld));
        if (shiftHeld) addShiftDetails(lines, headType);
        event.getToolTip().addAll(lines);
    }

    private static void addStressLines(ItemTooltipEvent event, HeadType headType) {
        List<Component> lines = KineticStats.getKineticStats(ModBlocks.TECTONIC_DRILL.get(), event.getEntity());
        if (lines.isEmpty()) return;

        double impact = headType.spec().stats().mechanical().stressImpact();
        CKinetics config = AllConfigs.server().kinetics;
        StressImpact band = StressImpact.LOW;
        if (impact >= config.highStressImpact.get()) band = StressImpact.HIGH;
        else if (impact >= config.mediumStressImpact.get()) band = StressImpact.MEDIUM;

        LangBuilder line = CreateLang.builder().add(CreateLang
                .text(TooltipHelper.makeProgressBar(3, band.ordinal() + 1))
                .style(band.getAbsoluteColor()));
        if (GogglesItem.isWearingGoggles(event.getEntity())) {
            line.add(CreateLang.number(impact)).text("x ").add(CreateLang.translate("generic.unit.rpm"));
        } else {
            line.translate("tooltip.stressImpact." + band.name().toLowerCase(Locale.ROOT));
        }
        lines.set(lines.size() - 1, line.component());

        event.getToolTip().add(CommonComponents.EMPTY);
        event.getToolTip().addAll(lines);
    }

    private static void addShiftDetails(List<Component> lines, HeadType headType) {
        HeadBranch branch = headType.spec().branch();
        HeadTier tier = headType.spec().tier() == HeadTier.CREATIVE ? HeadTier.IRON : headType.spec().tier();

        MechanicalStats stats = new HeadSpec(tier, branch).stats().mechanical();

        switch (branch) {
            case MAIN -> {
                addStat(lines, "efficiency", String.format("%.2fx", stats.speedMultiplier()), "mech.efficiency", 1);

                if (stats.fortune() instanceof FortuneRoll.Chances chances && chances.chance() > 0) {
                    addStat(lines, "fortune", (int) Math.round(chances.chance() * 100.0) + "%", "mech.fortune_main", 1);
                }
            }
            case AMETHYST -> {
                addStat(lines, "efficiency", String.format("%.2fx", stats.speedMultiplier()), "mech.efficiency", 1);

                String numeral = switch (tier) {
                    case IRON -> "I";
                    case BRASS -> "II";
                    case DIAMOND -> "III";
                    case NETHERITE, CREATIVE -> "IV";
                };
                addStat(lines, "fortune", numeral, "mech.fortune_amethyst", 1);
            }
            case QUARTZ -> {
                addStat(lines, "efficiency", String.format("%.2fx", stats.speedMultiplier()), "mech.efficiency", 1);

                addStat(lines, "silk_touch", (int) Math.round(stats.silkChance() * 100.0) + "%", "mech.silk", 1);
            }
            case OBSIDIAN -> {
                addStat(lines, "efficiency", TooltipText.text("mech.scales").getString(), "mech.obsidian_efficiency", 1);
                addStat(lines, "aoe", "", "mech.aoe", 1);
            }
        }
    }

    private static void addStat(List<Component> lines, String label, String value, String explainKey, int explainLines) {
        lines.add(TooltipText.stat(ChatFormatting.GOLD, ChatFormatting.YELLOW, label, value));
        for (int i = 1; i <= explainLines; i++) {
            lines.add(TooltipText.indented(ChatFormatting.GRAY, explainKey + "." + i));
        }
    }
}
