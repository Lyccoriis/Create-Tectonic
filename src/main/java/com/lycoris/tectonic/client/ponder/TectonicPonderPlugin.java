package com.lycoris.tectonic.client.ponder;

import com.lycoris.tectonic.registry.ModBlocks;
import com.lycoris.tectonic.registry.ModItems;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class TectonicPonderPlugin implements PonderPlugin {
    @Override
    public String getModId() {
        return "create_tectonic";
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(ModBlocks.REINFORCED_CASING.getId())
                .addStoryBoard("casing_making", CasingCraftScenes::making)
                .addStoryBoard(ResourceLocation.fromNamespaceAndPath("create", "shaft/encasing"),
                        ReinforcedCasingScenes::shaft)
                .addStoryBoard("casing_cogs", CasingCraftScenes::cogwheels)
                .addStoryBoard(ResourceLocation.fromNamespaceAndPath("create", "fluid_pipe/encasing"),
                        ReinforcedCasingScenes::pipe);
        helper.forComponents(ModItems.REINFORCED_IRON_SHEET.getId())
                .addStoryBoard("casing_making", CasingCraftScenes::making);

        helper.forComponents(ModItems.PROSPECTOR_PICKAXE.getId())
                .addStoryBoard("prospector_pickaxe", ProspectorScenes::reading)
                .addStoryBoard("research_table", ResearchTableScenes::studying);
        helper.forComponents(ModBlocks.RESEARCH_TABLE.getId(), ModItems.ROCK_SAMPLE.getId())
                .addStoryBoard("research_table", ResearchTableScenes::studying)
                .addStoryBoard("research_table", ResearchTableScenes::book);
        helper.forComponents(ModItems.FIELD_SAMPLE_BAG.getId())
                .addStoryBoard("haversack", FieldGearScenes::haversack);
        helper.forComponents(ModItems.RED_BRASS_COMPASS.getId())
                .addStoryBoard("compass", FieldGearScenes::compass);
    }
}
