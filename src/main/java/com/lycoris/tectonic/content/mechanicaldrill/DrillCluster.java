package com.lycoris.tectonic.content.mechanicaldrill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DrillCluster implements IFluidHandler {
    private static final int RANGE = 16;

    private final TectonicDrillBlockEntity origin;
    private List<TectonicDrillBlockEntity> members = List.of();
    private long searched = -1;

    public DrillCluster(TectonicDrillBlockEntity origin) {
        this.origin = origin;
    }

    private List<DrillTank> tanks() {
        Level level = origin.getLevel();
        if (level == null || origin.isRemoved()) return List.of();
        if (level.getGameTime() != searched) {
            searched = level.getGameTime();
            members = search(level);
        }
        return members.stream().filter(drill -> !drill.isRemoved()).map(TectonicDrillBlockEntity::tank).toList();
    }

    private List<TectonicDrillBlockEntity> search(Level level) {
        List<TectonicDrillBlockEntity> drills = new ArrayList<>(List.of(origin));
        Set<BlockPos> seen = new HashSet<>(Set.of(origin.getBlockPos()));
        for (int i = 0; i < drills.size(); i++) {
            for (Direction side : Direction.values()) {
                BlockPos next = drills.get(i).getBlockPos().relative(side);
                if (!inRange(next) || !seen.add(next) || !level.isLoaded(next)) continue;
                if (level.getBlockEntity(next) instanceof TectonicDrillBlockEntity drill && !drill.isRemoved()) {
                    drills.add(drill);
                }
            }
        }
        return drills;
    }

    private boolean inRange(BlockPos pos) {
        BlockPos center = origin.getBlockPos();
        return Math.abs(pos.getX() - center.getX()) <= RANGE
                && Math.abs(pos.getY() - center.getY()) <= RANGE
                && Math.abs(pos.getZ() - center.getZ()) <= RANGE;
    }

    private static List<FluidStack> offered(List<DrillTank> tanks) {
        List<FluidStack> fluids = new ArrayList<>();
        for (DrillTank tank : tanks) {
            FluidStack fluid = tank.getFluid();
            if (!fluid.isEmpty() && fluids.stream().noneMatch(seen -> FluidStack.isSameFluidSameComponents(seen, fluid))) {
                fluids.add(fluid);
            }
        }
        return fluids;
    }

    private static FluidStack drain(List<DrillTank> tanks, FluidStack wanted, int limit, FluidAction action) {
        int taken = 0;
        for (int i = tanks.size() - 1; i >= 0 && taken < limit; i--) {
            DrillTank tank = tanks.get(i);
            if (!FluidStack.isSameFluidSameComponents(tank.getFluid(), wanted)) continue;
            taken += tank.drain(limit - taken, action).getAmount();
        }
        return taken == 0 ? FluidStack.EMPTY : wanted.copyWithAmount(taken);
    }

    @Override
    public int getTanks() {
        return Math.max(1, offered(tanks()).size());
    }

    @Override
    public FluidStack getFluidInTank(int index) {
        List<DrillTank> tanks = tanks();
        List<FluidStack> fluids = offered(tanks);
        if (index >= fluids.size()) return FluidStack.EMPTY;
        return drain(tanks, fluids.get(index).copy(), Integer.MAX_VALUE, FluidAction.SIMULATE);
    }

    @Override
    public int getTankCapacity(int index) {
        return tanks().size() * DrillTank.CAPACITY;
    }

    @Override
    public boolean isFluidValid(int index, FluidStack stack) {
        return false;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) return FluidStack.EMPTY;
        return drain(tanks(), resource.copy(), resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        List<DrillTank> tanks = tanks();
        List<FluidStack> fluids = offered(tanks);
        return fluids.isEmpty() ? FluidStack.EMPTY : drain(tanks, fluids.getFirst().copy(), maxDrain, action);
    }
}
