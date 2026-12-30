package com.lycoris.tectonic.content.mechanicaldrill;

import com.lycoris.tectonic.registry.ModMountedStorage;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.contraption.storage.SyncedMountedStorage;
import com.simibubi.create.api.contraption.storage.fluid.WrapperMountedFluidStorage;
import com.simibubi.create.content.contraptions.Contraption;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

public class DrillMountedStorage extends WrapperMountedFluidStorage<DrillTank> implements SyncedMountedStorage {
    public static final MapCodec<DrillMountedStorage> CODEC =
            FluidStack.OPTIONAL_CODEC.fieldOf("fluid").xmap(DrillMountedStorage::new, DrillMountedStorage::fluid);

    private boolean dirty;

    public DrillMountedStorage(FluidStack fluid) {
        super(ModMountedStorage.TECTONIC_DRILL.get(), new DrillTank(() -> {
        }));
        wrapped.setFluid(fluid);
    }

    public FluidStack fluid() {
        return wrapped.getFluid();
    }

    public DrillTank tank() {
        return wrapped;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        FluidStack drained = super.drain(resource, action);
        dirty |= action.execute() && !drained.isEmpty();
        return drained;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        FluidStack drained = super.drain(maxDrain, action);
        dirty |= action.execute() && !drained.isEmpty();
        return drained;
    }

    public void markDirty() {
        dirty = true;
    }

    @Override
    public void unmount(Level level, BlockState state, BlockPos pos, @Nullable BlockEntity be) {
        if (be instanceof TectonicDrillBlockEntity drill) drill.setFluid(fluid().copy());
    }

    @Override
    public boolean isDirty() {
        return dirty;
    }

    @Override
    public void markClean() {
        dirty = false;
    }

    @Override
    public void afterSync(Contraption contraption, BlockPos localPos) {
        if (contraption.getBlockEntityClientSide(localPos) instanceof TectonicDrillBlockEntity drill) {
            drill.showFluid(fluid().copy());
        }
    }
}
