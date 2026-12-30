package com.lycoris.tectonic.content.mechanicaldrill;

import java.util.List;
import net.neoforged.neoforge.fluids.capability.templates.EmptyFluidHandler;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.minecraft.network.chat.Component;
import net.createmod.catnip.animation.LerpedFloat;
import com.lycoris.tectonic.registry.ModBlockEntities;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.simibubi.create.content.kinetics.drill.DrillBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class TectonicDrillBlockEntity extends DrillBlockEntity {
    protected DrillHeadItem.HeadType headType = DrillHeadItem.HeadType.IRON;
    private final DrillTank tank = new DrillTank(this::tankChanged);
    private final LerpedFloat fill = LerpedFloat.linear().startWithValue(0);
    private boolean tankDirty;

    public TectonicDrillBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private void tankChanged() {
        tankDirty = true;
        setChanged();
    }

    @Override
    public void setBlockState(BlockState state) {
        Direction.Axis before = TectonicDrillBlock.pipeAxis(getBlockState());
        super.setBlockState(state);
        if (before != TectonicDrillBlock.pipeAxis(state)) invalidateCapabilities();
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) fill.tickChaser();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level.isClientSide) return;
        if (getSpeed() != 0) {
            BlockPos front = worldPosition.relative(getBlockState().getValue(TectonicDrillBlock.FACING));
            DrillIntake.absorb(level, front, EmptyFluidHandler.INSTANCE, tank);
        }
        if (tankDirty) {
            tankDirty = false;
            sendData();
        }
    }

    DrillTank tank() {
        return tank;
    }

    public FluidStack fluid() {
        return tank.getFluid();
    }

    public void setFluid(FluidStack fluid) {
        tank.setFluid(fluid);
        setChanged();
        sendData();
    }

    public void showFluid(FluidStack fluid) {
        tank.setFluid(fluid);
        fill.startWithValue(tank.getFluidAmount() / (double) tank.getCapacity());
    }

    public float fillLevel(float partialTicks) {
        return fill.getValue(partialTicks);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        boolean stress = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return containedFluidTooltip(tooltip, isPlayerSneaking, tank) || stress;
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                ModBlockEntities.TECTONIC_DRILL_BE.get(),
                (be, side) -> side == null || side.getAxis() == TectonicDrillBlock.pipeAxis(be.getBlockState()) ? new DrillCluster(be) : null
        );
    }

    @Override
    public float calculateStressApplied() {
        lastStressApplied = (float) headType.spec().stats().mechanical().stressImpact();
        return lastStressApplied;
    }

    @Override
    protected float getBreakSpeed() {
        return super.getBreakSpeed() * MechanicalDrillHeads.speedMultiplier(headType, level, getBreakingPos());
    }

    @Override
    public void onBlockBroken(BlockState stateToBreak) {
        boolean silkTouch = MechanicalDrillHeads.rollSilkTouch(headType, level.random);
        int copies = MechanicalDrillHeads.rollDropCopies(headType, stateToBreak, level.random);

        if (silkTouch || copies > 1) {
            BlockPos target = breakingPos;
            MechanicalDrillHeads.breakBlock(level, target, silkTouch, copies, stack -> Block.popResource(level, target, stack));
        } else {
            super.onBlockBroken(stateToBreak);
        }

        if (MechanicalDrillHeads.isObsidian(headType)) {
            breakBlockBehind();
        }
    }

    private void breakBlockBehind() {
        BlockPos behind = breakingPos.relative(getBlockState().getValue(TectonicDrillBlock.FACING));
        if (!new ChunkPos(behind).equals(new ChunkPos(breakingPos))) return;
        BlockState state = level.getBlockState(behind);
        if (canBreak(state, state.getDestroySpeed(level, behind))) {
            level.destroyBlock(behind, true);
        }
    }

    public DrillHeadItem.HeadType getHeadType() {
        return headType;
    }

    public void setHeadType(DrillHeadItem.HeadType headType) {
        this.headType = headType;
        if (level != null && !level.isClientSide && hasNetwork()) {
            getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
        }
        notifyUpdate();
    }

    @Override
    public void read(CompoundTag compound, HolderLookup.Provider provider, boolean clientPacket) {
        super.read(compound, provider, clientPacket);
        if (compound.contains("HeadType")) {
            this.headType = DrillHeadItem.HeadType.byName(compound.getString("HeadType"));
        }
        tank.readFromNBT(provider, compound.getCompound("Tank"));
        if (clientPacket) {
            fill.chase(tank.getFluidAmount() / (double) tank.getCapacity(), 0.5, LerpedFloat.Chaser.EXP);
        }
    }

    @Override
    public void write(CompoundTag compound, HolderLookup.Provider provider, boolean clientPacket) {
        super.write(compound, provider, clientPacket);
        compound.putString("HeadType", headType.name());
        compound.put("Tank", tank.writeToNBT(provider, new CompoundTag()));
    }

    @Override
    public void writeSafe(CompoundTag compound, HolderLookup.Provider provider) {
        super.writeSafe(compound, provider);
        compound.putString("HeadType", headType.name());
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput data) {
        super.applyImplicitComponents(data);
        DrillHeadItem.HeadType type = data.get(ModDataComponents.HEAD_TYPE.get());
        if (type != null) {
            this.headType = type;
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(ModDataComponents.HEAD_TYPE.get(), headType);
    }
}
