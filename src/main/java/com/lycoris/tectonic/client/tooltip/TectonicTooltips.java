package com.lycoris.tectonic.client.tooltip;

import com.lycoris.tectonic.client.compass.CompassScanTooltip;
import com.lycoris.tectonic.content.head.HeadItems;
import com.lycoris.tectonic.registry.ModBlocks;
import com.lycoris.tectonic.registry.ModItems;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.world.item.Item;

import java.util.List;

public final class TectonicTooltips {
    private TectonicTooltips() {}

    public static void register() {
        HeadTooltip heads = new HeadTooltip();
        HeadItems.heads().forEach(head -> TooltipModifier.REGISTRY.register(head, heads));
        TooltipModifier.REGISTRY.register(ModBlocks.TECTONIC_DRILL_ITEM.get(), new MechanicalDrillTooltip());
        registerStats(ModBlocks.ORE_DRILL_ITEM.get());
        registerStats(ModBlocks.FRACKING_DRILL_ITEM.get());
        registerStats(ModBlocks.SURVEY_AUGER_ITEM.get());
        registerDescription(ModBlocks.RESEARCH_TABLE_ITEM.get());
        TooltipModifier.REGISTRY.register(ModItems.PNEUMATIC_DRILL.get(), new PneumaticDrillTooltip());
        CompassScanTooltip.register();
        TooltipModifier.REGISTRY.register(ModItems.FIELD_SAMPLE_BAG.get(), new FieldSampleBagTooltip());
        TooltipModifier.REGISTRY.register(ModItems.PROSPECTOR_PICKAXE.get(),
                new ItemDescription.Modifier(ModItems.PROSPECTOR_PICKAXE.get(), FontHelper.Palette.STANDARD_CREATE));
        List.of(ModItems.CARTOGRAPHERS_MAP, ModItems.FIELD_QUILL, ModItems.ASSAY_LEDGER, ModItems.DRILL_MANIFEST)
                .forEach(item -> TooltipModifier.REGISTRY.register(item.get(),
                        new ItemDescription.Modifier(item.get(), FontHelper.Palette.STANDARD_CREATE)));
        TooltipModifier.REGISTRY.register(ModItems.RESERVE_ITEM.get(), new ReserveTooltip());
    }

    private static void registerStats(Item item) {
        TooltipModifier.REGISTRY.register(item, TooltipModifier.mapNull(KineticStats.create(item)));
    }

    private static void registerDescription(Item item) {
        TooltipModifier.REGISTRY.register(item,
                new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                        .andThen(TooltipModifier.mapNull(KineticStats.create(item))));
    }
}
