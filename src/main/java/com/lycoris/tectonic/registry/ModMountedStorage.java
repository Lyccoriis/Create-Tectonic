package com.lycoris.tectonic.registry;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.mechanicaldrill.DrillMountedStorageType;
import com.simibubi.create.api.contraption.storage.fluid.MountedFluidStorageType;
import com.simibubi.create.api.registry.CreateRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMountedStorage {
    public static final DeferredRegister<MountedFluidStorageType<?>> FLUID_STORAGE_TYPES =
            DeferredRegister.create(CreateRegistries.MOUNTED_FLUID_STORAGE_TYPE, CreateTectonic.MOD_ID);

    public static final DeferredHolder<MountedFluidStorageType<?>, DrillMountedStorageType> TECTONIC_DRILL =
            FLUID_STORAGE_TYPES.register("tectonic_drill", DrillMountedStorageType::new);
}
