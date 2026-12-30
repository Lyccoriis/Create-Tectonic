package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class DrillPortBlock extends DrillStructuralBlock implements IBE<DrillPortBlockEntity>, IRotate {
    public DrillPortBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getClockWise().getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING).getClockWise();
    }

    @Override
    public Class<DrillPortBlockEntity> getBlockEntityClass() {
        return DrillPortBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends DrillPortBlockEntity> getBlockEntityType() {
        return ModBlockEntities.ORE_DRILL_PORT_BE.get();
    }
}
