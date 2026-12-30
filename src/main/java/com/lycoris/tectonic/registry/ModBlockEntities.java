package com.lycoris.tectonic.registry;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.portabledrill.PortableDrillBlockEntity;
import com.lycoris.tectonic.content.drill.DrillCoreBlockEntity;
import com.lycoris.tectonic.content.drill.DrillPortBlockEntity;
import com.lycoris.tectonic.content.drill.FluidPortBlockEntity;
import com.lycoris.tectonic.content.survey.table.ResearchTableBlockEntity;
import com.lycoris.tectonic.content.mechanicaldrill.TectonicDrillBlockEntity;
import com.lycoris.tectonic.content.survey.auger.SurveyAugerBlockEntity;
import com.lycoris.tectonic.content.survey.auger.SurveyAugerPortBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateTectonic.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TectonicDrillBlockEntity>> TECTONIC_DRILL_BE =
            BLOCK_ENTITIES.register("tectonic_drill_be", () ->
                    BlockEntityType.Builder.of(
                            (pos, state) -> new TectonicDrillBlockEntity(
                                    ModBlockEntities.TECTONIC_DRILL_BE.get(), pos, state),
                            ModBlocks.TECTONIC_DRILL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DrillCoreBlockEntity>> DRILL_ROTATION_BE =
            BLOCK_ENTITIES.register("drill_rotation_be", () ->
                    BlockEntityType.Builder.of(
                            (pos, state) -> new DrillCoreBlockEntity(
                                    ModBlockEntities.DRILL_ROTATION_BE.get(), pos, state),
                            ModBlocks.FRACKING_DRILL.get(),
                            ModBlocks.ORE_DRILL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DrillPortBlockEntity>> ORE_DRILL_PORT_BE =
            BLOCK_ENTITIES.register("ore_drill_port_be", () ->
                    BlockEntityType.Builder.of(
                            (pos, state) -> new DrillPortBlockEntity(
                                    ModBlockEntities.ORE_DRILL_PORT_BE.get(), pos, state),
                            ModBlocks.ORE_DRILL_PORT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidPortBlockEntity>> FLUID_PORT_BE =
            BLOCK_ENTITIES.register("fluid_port_be", () ->
                    BlockEntityType.Builder.of(
                            FluidPortBlockEntity::new,
                            ModBlocks.DRILL_STRUCTURE.get(),
                            ModBlocks.PORTABLE_DRILL_TOP.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PortableDrillBlockEntity>> PORTABLE_DRILL_BE =
            BLOCK_ENTITIES.register("portable_drill_be", () ->
                    BlockEntityType.Builder.of(
                            (pos, state) -> new PortableDrillBlockEntity(
                                    ModBlockEntities.PORTABLE_DRILL_BE.get(), pos, state),
                            ModBlocks.PORTABLE_DRILL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ResearchTableBlockEntity>> RESEARCH_TABLE_BE =
            BLOCK_ENTITIES.register("research_table_be", () ->
                    BlockEntityType.Builder.of(
                            (pos, state) -> new ResearchTableBlockEntity(pos, state),
                            ModBlocks.RESEARCH_TABLE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SurveyAugerBlockEntity>> SURVEY_AUGER_BE =
            BLOCK_ENTITIES.register("survey_auger_be", () ->
                    BlockEntityType.Builder.of(
                            (pos, state) -> new SurveyAugerBlockEntity(
                                    ModBlockEntities.SURVEY_AUGER_BE.get(), pos, state),
                            ModBlocks.SURVEY_AUGER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SurveyAugerPortBlockEntity>> SURVEY_AUGER_PORT_BE =
            BLOCK_ENTITIES.register("survey_auger_port_be", () ->
                    BlockEntityType.Builder.of(
                            (pos, state) -> new SurveyAugerPortBlockEntity(
                                    ModBlockEntities.SURVEY_AUGER_PORT_BE.get(), pos, state),
                            ModBlocks.SURVEY_AUGER_PORT.get()).build(null));
}