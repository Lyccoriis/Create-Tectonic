package com.lycoris.tectonic.content.mechanicaldrill;

import com.simibubi.create.content.fluids.OpenEndedPipe;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class DrillIntake {
    private DrillIntake() {
    }

    public static void absorb(Level level, BlockPos pos, IFluidHandler tanks, DrillTank own) {
        if (!level.isLoaded(pos)) return;
        OpenEndedPipe pipe = new OpenEndedPipe(new BlockFace(pos.below(), Direction.UP));
        pipe.manageSource(level, null);
        IFluidHandler source = pipe.provideHandler().getCapability();

        FluidStack found = source.drain(FluidType.BUCKET_VOLUME, FluidAction.SIMULATE);
        if (found.isEmpty()) return;
        int room = tanks.fill(found, FluidAction.SIMULATE);
        room += own.store(found.copyWithAmount(found.getAmount() - room), FluidAction.SIMULATE);
        if (room < found.getAmount()) return;

        FluidStack taken = source.drain(FluidType.BUCKET_VOLUME, FluidAction.EXECUTE);
        taken.shrink(tanks.fill(taken, FluidAction.EXECUTE));
        own.store(taken, FluidAction.EXECUTE);
    }
}
