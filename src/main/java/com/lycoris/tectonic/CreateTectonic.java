package com.lycoris.tectonic;

import com.lycoris.tectonic.registry.ModMountedStorage;
import com.lycoris.tectonic.content.mechanicaldrill.TectonicDrillBlockEntity;
import com.lycoris.tectonic.client.ClientEvents;
import com.lycoris.tectonic.client.ModPartialModels;
import com.lycoris.tectonic.client.head.HeadModels;
import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.compendium.CartographyUpgradeHandler;
import com.lycoris.tectonic.content.drill.DrillStructuralBlock;
import com.lycoris.tectonic.content.portabledrill.PortableDrillBlockEntity;
import com.lycoris.tectonic.content.drill.DrillCoreBlockEntity;
import com.lycoris.tectonic.content.survey.storage.SurveyColorStorage;
import com.lycoris.tectonic.registry.ModBlockEntities;
import com.lycoris.tectonic.registry.ModBlocks;
import com.lycoris.tectonic.registry.ModCommands;
import com.lycoris.tectonic.registry.ModCreativeTab;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.lycoris.tectonic.registry.ModItems;
import com.lycoris.tectonic.registry.ModMenuTypes;
import com.lycoris.tectonic.registry.ModDataMaps;
import com.lycoris.tectonic.registry.ModPackets;
import com.lycoris.tectonic.registry.ModSounds;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.slf4j.Logger;

import java.util.function.UnaryOperator;

@Mod(CreateTectonic.MOD_ID)
public class CreateTectonic {
    public static final String MOD_ID = "create_tectonic";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateTectonic(IEventBus modEventBus, ModContainer modContainer) {
        TConfigs.register(modContainer);

        modEventBus.addListener(DrillCoreBlockEntity::registerCapabilities);
        modEventBus.addListener(PortableDrillBlockEntity::registerCapabilities);
        modEventBus.addListener(DrillStructuralBlock::registerCapabilities);
        modEventBus.addListener(TectonicDrillBlockEntity::registerCapabilities);
        ModMountedStorage.FLUID_STORAGE_TYPES.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(ModBlocks::addToCreateBlockEntities);
        modEventBus.addListener(this::addOptionalPacks);

        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModBlocks.ITEMS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTab.TABS.register(modEventBus);
        ModMenuTypes.MENU_TYPES.register(modEventBus);
        modEventBus.addListener(ModPackets::register);
        modEventBus.addListener(ModDataMaps::register);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(new ModCommands());
        NeoForge.EVENT_BUS.register(new CartographyUpgradeHandler());

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ModPartialModels.init();
            HeadModels.init();
            modEventBus.register(ClientEvents.class);
        }
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModBlocks::registerBehaviours);
    }

    private void addOptionalPacks(AddPackFindersEvent event) {
        event.addPackFinders(
                ResourceLocation.fromNamespaceAndPath(MOD_ID, "datapacks/create_ore_rebalance"),
                PackType.SERVER_DATA,
                Component.translatable("pack.create_tectonic.create_ore_rebalance"),
                PackSource.create(UnaryOperator.identity(), false),
                false,
                Pack.Position.TOP);
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        SurveyColorStorage.closeAll();
    }
}