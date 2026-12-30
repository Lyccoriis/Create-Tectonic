package com.lycoris.tectonic.content.drill;

import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class DrillPortBlockEntity extends KineticBlockEntity {
    public DrillPortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public List<BlockPos> addPropagationLocations(IRotate block, BlockState state, List<BlockPos> neighbours) {
        super.addPropagationLocations(block, state, neighbours);
        BlockPos core = corePos();
        if (level.isLoaded(core)) neighbours.add(core);
        return neighbours;
    }

    @Override
    public float propagateRotationTo(KineticBlockEntity target, BlockState stateFrom, BlockState stateTo,
                                     BlockPos diff, boolean connectedViaAxes, boolean connectedViaCogs) {
        return isCore(target) ? 1 : 0;
    }

    @Override
    public boolean isCustomConnection(KineticBlockEntity other, BlockState state, BlockState otherState) {
        return isCore(other);
    }

    private BlockPos corePos() {
        return DrillStructuralBlock.corePos(worldPosition, getBlockState());
    }

    private boolean isCore(KineticBlockEntity other) {
        return other instanceof DrillCoreBlockEntity && other.getBlockPos().equals(corePos());
    }
}
