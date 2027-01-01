package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.ore.OreOutput;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

import java.util.Optional;

public class FluidDrillOutput extends SmartFluidTankBehaviour implements DrillOutput {
    public static final BehaviourType<SmartFluidTankBehaviour> TYPE = new BehaviourType<>();

    public FluidDrillOutput(SmartBlockEntity be) {
        super(TYPE, be, 1, TConfigs.server().drills.fluidTankCapacity.get(), false);
        forbidInsertion();
    }

    @Override
    public boolean accepts(OreOutput output) {
        return output instanceof OreOutput.Fluid;
    }

    @Override
    public boolean hasRoomFor(OreOutput output, int units) {
        return insert(output, units, true);
    }

    @Override
    public boolean insert(OreOutput output, int units, boolean simulate) {
        if (!(output instanceof OreOutput.Fluid ore) || units <= 0) return false;
        Optional<Fluid> fluid = BuiltInRegistries.FLUID.getOptional(ore.id());
        if (fluid.isEmpty()) return false;
        int amount = (int) Math.min((long) ore.mbPerOperation() * units, getPrimaryHandler().getTankCapacity(0));
        FluidStack stack = new FluidStack(fluid.get(), amount);
        return getPrimaryHandler().fill(stack, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE) == amount;
    }

    @Override
    public void spill(Level level, BlockPos pos) {}

    @Override
    public BlockEntityBehaviour behaviour() {
        return this;
    }
}
