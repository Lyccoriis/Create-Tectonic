package com.lycoris.tectonic.content.drill;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class FrackingStructuralBlock extends DrillStructuralBlock implements EntityBlock {
    public FrackingStructuralBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return cellOf(state).part() == DrillShape.Part.OUTPUT ? new FluidPortBlockEntity(pos, state) : null;
    }
}
