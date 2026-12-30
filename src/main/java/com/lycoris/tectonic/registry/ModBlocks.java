package com.lycoris.tectonic.registry;

import com.simibubi.create.api.contraption.storage.fluid.MountedFluidStorageType;
import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.casing.ReinforcedCasingBlock;
import com.lycoris.tectonic.content.portabledrill.PortableDrillBlock;
import com.lycoris.tectonic.content.portabledrill.PortableDrillTopBlock;
import com.lycoris.tectonic.content.drill.DrillBlockItem;
import com.lycoris.tectonic.content.drill.DrillCoreBlock;
import com.lycoris.tectonic.content.drill.DrillKind;
import com.lycoris.tectonic.content.drill.DrillPortBlock;
import com.lycoris.tectonic.content.drill.DrillStructuralBlock;
import com.lycoris.tectonic.content.drill.FrackingStructuralBlock;
import com.lycoris.tectonic.content.head.HeadStatTable;
import com.lycoris.tectonic.content.survey.table.ResearchTableBlock;
import com.lycoris.tectonic.content.mechanicaldrill.TectonicDrillBlock;
import com.lycoris.tectonic.content.mechanicaldrill.TectonicDrillItem;
import com.lycoris.tectonic.content.mechanicaldrill.TectonicDrillMovementBehaviour;
import com.lycoris.tectonic.content.survey.auger.SurveyAugerBlock;
import com.lycoris.tectonic.content.survey.auger.SurveyAugerBlockItem;
import com.lycoris.tectonic.content.survey.auger.SurveyAugerPortBlock;
import com.lycoris.tectonic.content.survey.auger.SurveyAugerStructureBlock;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.EncasingRegistry;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(CreateTectonic.MOD_ID);

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(CreateTectonic.MOD_ID);

    private static BlockBehaviour.Properties tectonicDrill() {
        return BlockBehaviour.Properties.of()
                .strength(3.0f, 6.0f)
                .sound(SoundType.NETHERITE_BLOCK)
                .requiresCorrectToolForDrops()
                .noOcclusion();
    }

    private static BlockBehaviour.Properties drillFrame() {
        return BlockBehaviour.Properties.of()
                .strength(3.0f, 6.0f)
                .sound(SoundType.NETHERITE_BLOCK)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .isSuffocating((s, r, p) -> false);
    }

    private static BlockBehaviour.Properties surveyAugerPart() {
        return BlockBehaviour.Properties.of()
                .strength(3.0f, 6.0f)
                .sound(SoundType.DEEPSLATE)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .noLootTable()
                .isSuffocating((s, r, p) -> false);
    }

    public static final DeferredBlock<TectonicDrillBlock> TECTONIC_DRILL =
            BLOCKS.register("tectonic_drill",
                    () -> new TectonicDrillBlock(tectonicDrill()));
    public static final DeferredItem<TectonicDrillItem> TECTONIC_DRILL_ITEM =
            ITEMS.register("tectonic_drill", () -> new TectonicDrillItem(TECTONIC_DRILL.get(), new Item.Properties()));

    public static final DeferredBlock<DrillCoreBlock> FRACKING_DRILL =
            BLOCKS.register("fracking_drill",
                    () -> new DrillCoreBlock(drillFrame(), DrillKind.FRACKING));
    public static final DeferredItem<DrillBlockItem> FRACKING_DRILL_ITEM =
            ITEMS.register("fracking_drill", () -> new DrillBlockItem(FRACKING_DRILL.get(), new Item.Properties()));

    public static final DeferredBlock<DrillStructuralBlock> DRILL_STRUCTURE =
            BLOCKS.register("drill_structure",
                    () -> new FrackingStructuralBlock(drillFrame()));

    public static final DeferredBlock<DrillCoreBlock> ORE_DRILL =
            BLOCKS.register("ore_drill",
                    () -> new DrillCoreBlock(drillFrame().forceSolidOn(), DrillKind.ORE));
    public static final DeferredItem<DrillBlockItem> ORE_DRILL_ITEM =
            ITEMS.register("ore_drill", () -> new DrillBlockItem(ORE_DRILL.get(), new Item.Properties()));
    public static final DeferredBlock<DrillStructuralBlock> ORE_DRILL_STRUCTURE =
            BLOCKS.register("ore_drill_structure",
                    () -> new DrillStructuralBlock(drillFrame().forceSolidOn()));
    public static final DeferredBlock<DrillPortBlock> ORE_DRILL_PORT =
            BLOCKS.register("ore_drill_port",
                    () -> new DrillPortBlock(drillFrame().forceSolidOn()));

    public static final DeferredBlock<SurveyAugerBlock> SURVEY_AUGER =
            BLOCKS.register("survey_auger",
                    () -> new SurveyAugerBlock(BlockBehaviour.Properties.of()
                            .strength(3.0f, 6.0f)
                            .sound(SoundType.DEEPSLATE)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()));
    public static final DeferredItem<SurveyAugerBlockItem> SURVEY_AUGER_ITEM =
            ITEMS.register("survey_auger", () -> new SurveyAugerBlockItem(SURVEY_AUGER.get(), new Item.Properties()));
    public static final DeferredBlock<SurveyAugerStructureBlock> SURVEY_AUGER_STRUCTURE =
            BLOCKS.register("survey_auger_structure",
                    () -> new SurveyAugerStructureBlock(surveyAugerPart()));
    public static final DeferredBlock<SurveyAugerPortBlock> SURVEY_AUGER_PORT =
            BLOCKS.register("survey_auger_port",
                    () -> new SurveyAugerPortBlock(surveyAugerPart()));

    public static final DeferredBlock<PortableDrillBlock> PORTABLE_DRILL =
            BLOCKS.register("portable_drill",
                    () -> new PortableDrillBlock(BlockBehaviour.Properties.of()
                            .strength(3.0f, 6.0f)
                            .sound(SoundType.STONE)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()));
    public static final DeferredItem<BlockItem> PORTABLE_DRILL_ITEM =
            ITEMS.registerSimpleBlockItem(PORTABLE_DRILL);
    public static final DeferredBlock<PortableDrillTopBlock> PORTABLE_DRILL_TOP =
            BLOCKS.register("portable_drill_top",
                    () -> new PortableDrillTopBlock(BlockBehaviour.Properties.of()
                            .strength(3.0f, 6.0f)
                            .sound(SoundType.STONE)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()));

    public static final DeferredBlock<ResearchTableBlock> RESEARCH_TABLE =
            BLOCKS.register("research_table",
                    () -> new ResearchTableBlock(BlockBehaviour.Properties.of()
                            .strength(3.0f, 6.0f)
                            .sound(SoundType.WOOD)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()));
    public static final DeferredItem<BlockItem> RESEARCH_TABLE_ITEM =
            ITEMS.registerSimpleBlockItem(RESEARCH_TABLE);

    public static final DeferredBlock<ReinforcedCasingBlock> REINFORCED_CASING =
            BLOCKS.register("reinforced_casing", () -> new ReinforcedCasingBlock(
                    BlockBehaviour.Properties.of()
                            .strength(3.0f, 6.0f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .requiresCorrectToolForDrops()));

    public static final DeferredItem<BlockItem> REINFORCED_CASING_ITEM =
            ITEMS.registerSimpleBlockItem(REINFORCED_CASING);

    private static BlockBehaviour.Properties reinforcedEncased() {
        return BlockBehaviour.Properties.of()
                .strength(3.0f, 6.0f)
                .sound(SoundType.NETHERITE_BLOCK)
                .requiresCorrectToolForDrops()
                .noOcclusion();
    }

    public static final DeferredBlock<EncasedShaftBlock> REINFORCED_ENCASED_SHAFT =
            BLOCKS.register("reinforced_encased_shaft",
                    () -> new EncasedShaftBlock(reinforcedEncased(), REINFORCED_CASING::get));

    public static final DeferredBlock<EncasedCogwheelBlock> REINFORCED_ENCASED_COGWHEEL =
            BLOCKS.register("reinforced_encased_cogwheel",
                    () -> new EncasedCogwheelBlock(reinforcedEncased(), false, REINFORCED_CASING::get));

    public static final DeferredBlock<EncasedCogwheelBlock> REINFORCED_ENCASED_LARGE_COGWHEEL =
            BLOCKS.register("reinforced_encased_large_cogwheel",
                    () -> new EncasedCogwheelBlock(reinforcedEncased(), true, REINFORCED_CASING::get));

    public static final DeferredBlock<EncasedPipeBlock> REINFORCED_ENCASED_FLUID_PIPE =
            BLOCKS.register("reinforced_encased_fluid_pipe",
                    () -> new EncasedPipeBlock(reinforcedEncased(), REINFORCED_CASING::get));

    public static void addToCreateBlockEntities(BlockEntityTypeAddBlocksEvent event) {
        event.modify(AllBlockEntityTypes.ENCASED_SHAFT.get(), REINFORCED_ENCASED_SHAFT.get());
        event.modify(AllBlockEntityTypes.ENCASED_COGWHEEL.get(), REINFORCED_ENCASED_COGWHEEL.get());
        event.modify(AllBlockEntityTypes.ENCASED_LARGE_COGWHEEL.get(), REINFORCED_ENCASED_LARGE_COGWHEEL.get());
        event.modify(AllBlockEntityTypes.ENCASED_FLUID_PIPE.get(), REINFORCED_ENCASED_FLUID_PIPE.get());
    }

    public static final DeferredBlock<Block> PHOSPHOR_ORE =
            BLOCKS.register("phosphor_ore",
                    () -> new DropExperienceBlock(UniformInt.of(2, 5),
                            BlockBehaviour.Properties.of()
                                    .strength(3.0f, 3.0f)
                                    .sound(SoundType.NETHER_ORE)
                                    .requiresCorrectToolForDrops()));

    public static final DeferredItem<BlockItem> PHOSPHOR_ORE_ITEM =
            ITEMS.registerSimpleBlockItem(PHOSPHOR_ORE);

    public static void registerBehaviours() {
        EncasingRegistry.addVariant(AllBlocks.SHAFT.get(), REINFORCED_ENCASED_SHAFT.get());
        EncasingRegistry.addVariant(AllBlocks.COGWHEEL.get(), REINFORCED_ENCASED_COGWHEEL.get());
        EncasingRegistry.addVariant(AllBlocks.LARGE_COGWHEEL.get(), REINFORCED_ENCASED_LARGE_COGWHEEL.get());
        EncasingRegistry.addVariant(AllBlocks.FLUID_PIPE.get(), REINFORCED_ENCASED_FLUID_PIPE.get());
        BlockStressValues.IMPACTS.register(FRACKING_DRILL.get(), () -> TConfigs.server().drills.frackingSuPerRpm.get());
        BlockStressValues.IMPACTS.register(ORE_DRILL.get(), () -> TConfigs.server().drills.basicSuPerRpm.get());
        BlockStressValues.IMPACTS.register(TECTONIC_DRILL.get(), () -> HeadStatTable.MECHANICAL_STRESS);
        BlockStressValues.IMPACTS.register(SURVEY_AUGER.get(), () -> TConfigs.server().auger.augerSuPerRpm.get());
        MovementBehaviour.REGISTRY.register(TECTONIC_DRILL.get(), new TectonicDrillMovementBehaviour());
        MountedFluidStorageType.REGISTRY.register(TECTONIC_DRILL.get(), ModMountedStorage.TECTONIC_DRILL.get());
        BlockMovementChecks.registerNotSupportiveCheck((state, facing) -> state.getBlock() instanceof TectonicDrillBlock
                ? CheckResult.of(state.getValue(TectonicDrillBlock.FACING) == facing)
                : CheckResult.PASS);
    }
}
