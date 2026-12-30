package com.lycoris.tectonic.content.mechanicaldrill;

import com.simibubi.create.api.contraption.storage.fluid.MountedFluidStorageType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class DrillMountedStorageType extends MountedFluidStorageType<DrillMountedStorage> {
    public DrillMountedStorageType() {
        super(DrillMountedStorage.CODEC);
    }

    @Override
    @Nullable
    public DrillMountedStorage mount(Level level, BlockState state, BlockPos pos, @Nullable BlockEntity be) {
        return be instanceof TectonicDrillBlockEntity drill ? new DrillMountedStorage(drill.fluid().copy()) : null;
    }
}
