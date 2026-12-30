package com.lycoris.tectonic.content.mechanicaldrill;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public class DrillTank extends FluidTank {
    public static final int CAPACITY = 4000;

    private final Runnable onChange;

    public DrillTank(Runnable onChange) {
        super(CAPACITY);
        this.onChange = onChange;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return 0;
    }

    public int store(FluidStack resource, FluidAction action) {
        return super.fill(resource, action);
    }

    @Override
    protected void onContentsChanged() {
        onChange.run();
    }
}
