package com.lycoris.tectonic.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

public class ModPartialModels {
    public static final PartialModel
    DRILL_BODY = PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_drill")),
            PNEUMATIC_COG = PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_cog")),

    PNEUMATIC_HEAD_IRON =      PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_iron_drill_head")),
            PNEUMATIC_HEAD_BRASS =     PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_brass_drill_head")),
            PNEUMATIC_HEAD_DIAMOND =   PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_diamond_drill_head")),
            PNEUMATIC_HEAD_NETHERITE = PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_netherite_drill_head")),

    PNEUMATIC_HEAD_IRON_AMETHYST =      PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_amethyst_iron_drill_head")),
            PNEUMATIC_HEAD_BRASS_AMETHYST =     PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_amethyst_brass_drill_head")),
            PNEUMATIC_HEAD_DIAMOND_AMETHYST =   PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_amethyst_diamond_drill_head")),
            PNEUMATIC_HEAD_NETHERITE_AMETHYST = PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_amethyst_netherite_drill_head")),

    PNEUMATIC_HEAD_IRON_OBSIDIAN =      PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_obsidian_iron_drill_head")),
            PNEUMATIC_HEAD_BRASS_OBSIDIAN =     PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_obsidian_brass_drill_head")),
            PNEUMATIC_HEAD_DIAMOND_OBSIDIAN =   PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_obsidian_diamond_drill_head")),
            PNEUMATIC_HEAD_NETHERITE_OBSIDIAN = PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_obsidian_netherite_drill_head")),

    PNEUMATIC_HEAD_IRON_QUARTZ =      PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_quartz_iron_drill_head")),
            PNEUMATIC_HEAD_BRASS_QUARTZ =     PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_quartz_brass_drill_head")),
            PNEUMATIC_HEAD_DIAMOND_QUARTZ =   PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_quartz_diamond_drill_head")),
            PNEUMATIC_HEAD_NETHERITE_QUARTZ = PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_quartz_netherite_drill_head"));

    public static final PartialModel
    FRACKING_FRAME = PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drill/fracking/frame")),
            FRACKING_SLIDE = PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drill/fracking/slide")),
            FRACKING_STRING = PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drill/fracking/string"));

    public static final PartialModel ORE_FRAME = oreDrill("frame");
    public static final PartialModel ORE_CARRIAGE = oreDrill("carriage");
    public static final PartialModel ORE_RAM = oreDrill("ram");
    public static final PartialModel ORE_DRUM = oreDrill("drum");
    public static final PartialModel ORE_SLEEVE = oreDrill("sleeve");
    public static final PartialModel ORE_BEARING = oreDrill("bearing");
    public static final PartialModel[] ORE_CARVES = {oreDrill("carve_0"), oreDrill("carve_1"), oreDrill("carve_2")};
    public static final PartialModel[] ORE_RUBBLE = {oreDrill("rubble_0"), oreDrill("rubble_1"), oreDrill("rubble_2")};

    public static final PartialModel AUGER_FRAME = surveyAuger("frame");
    public static final PartialModel AUGER_SLIDE = surveyAuger("slide");
    public static final PartialModel AUGER_SHAFT = surveyAuger("shaft");
    public static final PartialModel AUGER_ROD = surveyAuger("rod");
    public static final PartialModel AUGER_BIT = surveyAuger("bit");

    public static final PartialModel TABLE_LENS = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/researchtable/lens"));

    public static final PartialModel PORTABLE_RAM = portableDrill("ram");
    public static final PartialModel PORTABLE_BEARING = portableDrill("bearing");
    public static final PartialModel PORTABLE_NEEDLE = portableDrill("needle");

    private static PartialModel portableDrill(String part) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/portabledrill/" + part));
    }

    private static PartialModel surveyAuger(String part) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/survey/auger/" + part));
    }

    private static PartialModel oreDrill(String part) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drill/ore/" + part));
    }

    public static void init() {}
}