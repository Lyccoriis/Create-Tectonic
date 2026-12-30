package com.lycoris.tectonic.registry;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.head.TectonicSmithingTemplateItem;
import com.lycoris.tectonic.content.compass.RedBrassCompassItem;
import com.lycoris.tectonic.content.compendium.CompendiumUpgradeItem;
import com.lycoris.tectonic.content.compendium.TectonicCompendiumItem;
import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import com.lycoris.tectonic.content.survey.sampling.FieldSampleBagItem;
import com.lycoris.tectonic.content.survey.sampling.ProspectorPickaxeItem;
import com.lycoris.tectonic.content.survey.sampling.RockSampleItem;
import com.lycoris.tectonic.content.head.HeadItems;
import com.lycoris.tectonic.content.pneumatics.PneumaticDrillItem;
import com.lycoris.tectonic.content.reserve.ReserveItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tiers;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(CreateTectonic.MOD_ID);

    public static final DeferredItem<RockSampleItem> ROCK_SAMPLE =
            ITEMS.register("rock_sample",
                    () -> new RockSampleItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<ProspectorPickaxeItem> PROSPECTOR_PICKAXE =
            ITEMS.register("prospector_pickaxe",
                    () -> new ProspectorPickaxeItem(new Item.Properties().stacksTo(1).durability(250)));

    public static final DeferredItem<FieldSampleBagItem> FIELD_SAMPLE_BAG =
            ITEMS.register("field_sample_bag", () -> new FieldSampleBagItem(new Item.Properties()));

    public static final DeferredItem<TectonicCompendiumItem> TECTONIC_COMPENDIUM =
            ITEMS.register("tectonic_compendium",
                    () -> new TectonicCompendiumItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final DeferredItem<CompendiumUpgradeItem> CARTOGRAPHERS_MAP =
            ITEMS.register("cartographers_map",
                    () -> new CompendiumUpgradeItem(new Item.Properties().stacksTo(1), BookUpgrade.CARTOGRAPHERS_MAP));

    public static final DeferredItem<CompendiumUpgradeItem> FIELD_QUILL =
            ITEMS.register("field_quill",
                    () -> new CompendiumUpgradeItem(new Item.Properties(), BookUpgrade.FIELD_QUILL));

    public static final DeferredItem<CompendiumUpgradeItem> ASSAY_LEDGER =
            ITEMS.register("assay_ledger",
                    () -> new CompendiumUpgradeItem(new Item.Properties(), BookUpgrade.ASSAY_LEDGER));

    public static final DeferredItem<CompendiumUpgradeItem> DRILL_MANIFEST =
            ITEMS.register("drill_manifest",
                    () -> new CompendiumUpgradeItem(new Item.Properties().stacksTo(1), BookUpgrade.DRILL_MANIFEST));

    static {
        HeadItems.register(ITEMS);
    }

    public static final DeferredItem<TectonicSmithingTemplateItem> AMETHYST_SMITHING_TEMPLATE =
            ITEMS.register("amethyst_smithing_template",
                    () -> new TectonicSmithingTemplateItem(new Item.Properties(), TectonicSmithingTemplateItem.TemplateType.AMETHYST));
    public static final DeferredItem<TectonicSmithingTemplateItem> OBSIDIAN_SMITHING_TEMPLATE =
            ITEMS.register("obsidian_smithing_template",
                    () -> new TectonicSmithingTemplateItem(new Item.Properties(), TectonicSmithingTemplateItem.TemplateType.OBSIDIAN));
    public static final DeferredItem<TectonicSmithingTemplateItem> QUARTZ_SMITHING_TEMPLATE =
            ITEMS.register("quartz_smithing_template",
                    () -> new TectonicSmithingTemplateItem(new Item.Properties(), TectonicSmithingTemplateItem.TemplateType.QUARTZ));

    public static final DeferredItem<RedBrassCompassItem> RED_BRASS_COMPASS =
            ITEMS.register("redbrass_compass", () -> new RedBrassCompassItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> REINFORCED_IRON_SHEET =
            ITEMS.registerSimpleItem("reinforced_iron_sheet", new Item.Properties().stacksTo(64));

    public static final DeferredItem<Item> DIAMOND_SHEET =
            ITEMS.registerSimpleItem("diamond_sheet", new Item.Properties().stacksTo(64));

    public static final DeferredItem<Item> INCOMPLETE_SEISMIC_MECHANISM =
            ITEMS.registerSimpleItem("incomplete_seismic_mechanism", new Item.Properties().stacksTo(64));

    public static final DeferredItem<Item> REINFORCED_PHOSPHOR_BULB =
            ITEMS.registerSimpleItem("reinforced_phosphor_bulb", new Item.Properties().stacksTo(64));

    public static final DeferredItem<Item> SEISMIC_MECHANISM =
            ITEMS.registerSimpleItem("seismic_mechanism", new Item.Properties().stacksTo(64));

    public static final DeferredItem<Item> UNPROCESSED_REINFORCED_IRON_SHEET =
            ITEMS.registerSimpleItem("unprocessed_reinforced_iron_sheet", new Item.Properties().stacksTo(64));

    public static final DeferredItem<Item> PHOSPHOR =
            ITEMS.registerSimpleItem("phosphor", new Item.Properties().stacksTo(64));

    public static final DeferredItem<Item> RED_BRASS =
            ITEMS.registerSimpleItem("red_brass", new Item.Properties().stacksTo(64));

    public static final DeferredItem<Item> POLISHED_RED_BRASS =
            ITEMS.registerSimpleItem("polished_red_brass", new Item.Properties().stacksTo(64));

    public static final DeferredItem<Item> PHOSPHOR_BRONZE =
            ITEMS.registerSimpleItem("phosphor_bronze", new Item.Properties().stacksTo(64));

    public static final DeferredItem<ReserveItem> RESERVE_ITEM =
            ITEMS.register("reserve_item", () -> new ReserveItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> MAGNIFYING_GLASS =
            ITEMS.registerSimpleItem("magnifying_glass", new Item.Properties());

    public static final DeferredItem<PneumaticDrillItem> PNEUMATIC_DRILL =
            ITEMS.register("pneumatic_drill", () -> new PneumaticDrillItem(
                    new Item.Properties()
                            .stacksTo(1)
                            .attributes(PickaxeItem.createAttributes(
                                    Tiers.IRON, 1.0F, -2.8F))
            ));
}
