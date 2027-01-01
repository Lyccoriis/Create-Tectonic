package com.lycoris.tectonic.client;

import com.lycoris.tectonic.client.portabledrill.PortableDrillRenderer;
import com.lycoris.tectonic.client.bag.BagFold;
import com.lycoris.tectonic.client.casing.ReinforcedCasingClient;
import com.lycoris.tectonic.client.compass.CompassClient;
import com.lycoris.tectonic.client.drill.DrillRenderer;
import com.lycoris.tectonic.client.researchtable.ResearchTableRenderer;
import com.lycoris.tectonic.client.mechanicaldrill.TectonicDrillRenderer;
import com.lycoris.tectonic.client.ponder.TectonicPonderPlugin;
import com.lycoris.tectonic.client.reserve.ReserveItemModel;
import com.lycoris.tectonic.client.reserve.ReserveItemRenderer;
import com.lycoris.tectonic.client.surveyauger.SurveyAugerRenderer;
import com.lycoris.tectonic.client.tooltip.TectonicTooltips;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.registry.ModBlockEntities;
import com.lycoris.tectonic.registry.ModBlocks;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.lycoris.tectonic.registry.ModItems;
import com.lycoris.tectonic.registry.ModMenuTypes;
import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import com.lycoris.tectonic.client.compendium.CompendiumScreen;
import com.lycoris.tectonic.content.compendium.CompendiumMenu;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

public class ClientEvents {
    private static final ModelResourceLocation RESERVE_ITEM_MODEL =
            ModelResourceLocation.inventory(ResourceLocation.fromNamespaceAndPath("create_tectonic", "reserve_item"));

    @SubscribeEvent
    public static void onModelRegister(ModelEvent.RegisterAdditional event) {
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_drill")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_cog")));

        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_iron_drill_head")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_brass_drill_head")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_diamond_drill_head")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_netherite_drill_head")));

        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_amethyst_iron_drill_head")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_amethyst_brass_drill_head")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_amethyst_diamond_drill_head")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_amethyst_netherite_drill_head")));

        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_obsidian_iron_drill_head")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_obsidian_brass_drill_head")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_obsidian_diamond_drill_head")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_obsidian_netherite_drill_head")));

        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_quartz_iron_drill_head")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_quartz_brass_drill_head")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_quartz_diamond_drill_head")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "item/pneumatic_quartz_netherite_drill_head")));

        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/iron")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/brass")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/diamond")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/netherite")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/creative")));

        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/iron_amethyst")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/iron_obsidian")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/iron_quartz")));

        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/brass_amethyst")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/brass_obsidian")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/brass_quartz")));

        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/diamond_amethyst")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/diamond_obsidian")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/diamond_quartz")));

        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/netherite_amethyst")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/netherite_obsidian")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/drillhead/netherite_quartz")));
    }

    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        BakedModel existing = event.getModels().get(RESERVE_ITEM_MODEL);
        if (existing != null) {
            event.getModels().put(RESERVE_ITEM_MODEL, new ReserveItemModel(existing));
        }
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.SELECTED_ITEM_NAME,
                ResourceLocation.fromNamespaceAndPath("create_tectonic", "compass_bound"),
                CompassClient::renderBoundLine);
    }

    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.<CompendiumMenu, CompendiumScreen>register(ModMenuTypes.COMPENDIUM.get(),
                (menu, inventory, title) -> new CompendiumScreen(menu));
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private ReserveItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new ReserveItemRenderer();
                return renderer;
            }
        }, ModItems.RESERVE_ITEM.get());
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.DRILL_ROTATION_BE.get(), context -> new DrillRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.TECTONIC_DRILL_BE.get(), TectonicDrillRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PORTABLE_DRILL_BE.get(), context -> new PortableDrillRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.SURVEY_AUGER_BE.get(), SurveyAugerRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.RESEARCH_TABLE_BE.get(), ResearchTableRenderer::new);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            TectonicTooltips.register();
            PonderIndex.addPlugin(new TectonicPonderPlugin());

            ItemProperties.register(
                    ModBlocks.TECTONIC_DRILL_ITEM.get(),
                    ResourceLocation.fromNamespaceAndPath("create_tectonic", "drill_type"),
                    (stack, level, entity, seed) -> {
                        DrillHeadItem.HeadType type = stack.get(ModDataComponents.HEAD_TYPE.get());
                        return type != null ? (float) type.ordinal() : 0.0f;
                    }
            );

            ItemProperties.register(
                    ModItems.RED_BRASS_COMPASS.get(),
                    ResourceLocation.withDefaultNamespace("angle"),
                    (stack, level, entity, seed) -> CompassClient.getNeedleAngle(stack)
            );

            ItemProperties.register(
                    ModItems.FIELD_SAMPLE_BAG.get(),
                    ResourceLocation.fromNamespaceAndPath("create_tectonic", "open"),
                    (stack, level, entity, seed) -> BagFold.isOpen(stack) ? 1.0f : 0.0f
            );
        });

        ReinforcedCasingClient.register();

        CreateClient.MODEL_SWAPPER.getCustomItemModels().register(
                ResourceLocation.fromNamespaceAndPath("create_tectonic", "pneumatic_drill"),
                CustomRenderedItemModel::new
        );
    }
}
