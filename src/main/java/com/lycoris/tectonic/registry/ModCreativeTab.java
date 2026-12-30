package com.lycoris.tectonic.registry;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.head.DrillHeadItem.HeadType;
import com.lycoris.tectonic.content.head.HeadItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Arrays;
import java.util.List;

public class ModCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateTectonic.MOD_ID);

    private static final List<HeadType> HEADS = List.of(
            HeadType.IRON, HeadType.BRASS, HeadType.DIAMOND, HeadType.NETHERITE,
            HeadType.IRON_QUARTZ, HeadType.BRASS_QUARTZ, HeadType.DIAMOND_QUARTZ, HeadType.NETHERITE_QUARTZ,
            HeadType.IRON_AMETHYST, HeadType.BRASS_AMETHYST, HeadType.DIAMOND_AMETHYST, HeadType.NETHERITE_AMETHYST,
            HeadType.IRON_OBSIDIAN, HeadType.BRASS_OBSIDIAN, HeadType.DIAMOND_OBSIDIAN, HeadType.NETHERITE_OBSIDIAN);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TECTONIC_TAB =
            TABS.register("tectonic_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.create_tectonic"))
                    .icon(() -> new ItemStack(ModItems.TECTONIC_COMPENDIUM.get()))
                    .displayItems((params, output) -> {
                        output.acceptAll(tectonic());
                        output.acceptAll(heads());
                        output.accept(creativeHead());
                        output.acceptAll(mechanicalDrills());
                        output.acceptAll(pneumaticDrills());
                        output.acceptAll(ingredients());
                    })
                    .build());

    public static List<ItemStack> tectonic() {
        return stacks(ModItems.TECTONIC_COMPENDIUM.get(), ModItems.RED_BRASS_COMPASS.get(),
                ModItems.PROSPECTOR_PICKAXE.get(), ModItems.FIELD_SAMPLE_BAG.get(),
                ModBlocks.RESEARCH_TABLE_ITEM.get(), ModBlocks.PORTABLE_DRILL_ITEM.get(),
                ModBlocks.ORE_DRILL_ITEM.get(), ModBlocks.FRACKING_DRILL_ITEM.get(),
                ModBlocks.SURVEY_AUGER_ITEM.get());
    }

    public static List<ItemStack> heads() {
        return HEADS.stream().map(type -> new ItemStack(HeadItems.head(type.spec()))).toList();
    }

    public static ItemStack creativeHead() {
        return new ItemStack(HeadItems.head(HeadType.CREATIVE.spec()));
    }

    public static List<ItemStack> mechanicalDrills() {
        return HEADS.stream().map(type -> {
            ItemStack drill = new ItemStack(ModBlocks.TECTONIC_DRILL.get());
            drill.set(ModDataComponents.HEAD_TYPE.get(), type);
            return drill;
        }).toList();
    }

    public static List<ItemStack> pneumaticDrills() {
        return HEADS.stream().map(type -> {
            ItemStack drill = new ItemStack(ModItems.PNEUMATIC_DRILL.get());
            drill.set(ModDataComponents.PNEUMATIC_DRILL_HEAD.get(), type.name());
            return drill;
        }).toList();
    }

    public static List<ItemStack> ingredients() {
        return stacks(ModItems.CARTOGRAPHERS_MAP.get(), ModItems.FIELD_QUILL.get(), ModItems.ASSAY_LEDGER.get(),
                ModItems.DRILL_MANIFEST.get(), ModBlocks.REINFORCED_CASING.get(), ModBlocks.PHOSPHOR_ORE_ITEM.get(),
                ModItems.PHOSPHOR.get(), ModItems.RED_BRASS.get(), ModItems.POLISHED_RED_BRASS.get(),
                ModItems.PHOSPHOR_BRONZE.get(), ModItems.REINFORCED_IRON_SHEET.get(), ModItems.DIAMOND_SHEET.get(),
                ModItems.REINFORCED_PHOSPHOR_BULB.get(), ModItems.SEISMIC_MECHANISM.get(),
                ModItems.AMETHYST_SMITHING_TEMPLATE.get(), ModItems.OBSIDIAN_SMITHING_TEMPLATE.get(),
                ModItems.QUARTZ_SMITHING_TEMPLATE.get());
    }

    private static List<ItemStack> stacks(ItemLike... items) {
        return Arrays.stream(items).map(ItemStack::new).toList();
    }
}
