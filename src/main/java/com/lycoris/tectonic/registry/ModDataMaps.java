package com.lycoris.tectonic.registry;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.head.HeadData;
import com.lycoris.tectonic.content.portabledrill.DrillFuel;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

public class ModDataMaps {
    public static final DataMapType<Fluid, DrillFuel> PORTABLE_DRILL_FUEL = DataMapType.builder(
                    ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "portable_drill_fuel"),
                    Registries.FLUID, DrillFuel.CODEC)
            .synced(DrillFuel.CODEC, false)
            .build();

    public static final DataMapType<Item, HeadData> HEAD_STATS = DataMapType.builder(
                    ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "drill_head"),
                    Registries.ITEM, HeadData.CODEC)
            .synced(HeadData.CODEC, false)
            .build();

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(HEAD_STATS);
        event.register(PORTABLE_DRILL_FUEL);
    }
}
