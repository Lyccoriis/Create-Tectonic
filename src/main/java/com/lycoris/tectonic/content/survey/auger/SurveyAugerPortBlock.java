package com.lycoris.tectonic.content.survey.auger;

import com.lycoris.tectonic.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class SurveyAugerPortBlock extends SurveyAugerStructureBlock implements IBE<SurveyAugerPortBlockEntity>, IRotate {
    public SurveyAugerPortBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getClockWise().getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING).getClockWise();
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        IBE.onRemove(state, level, pos, newState);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public Class<SurveyAugerPortBlockEntity> getBlockEntityClass() {
        return SurveyAugerPortBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SurveyAugerPortBlockEntity> getBlockEntityType() {
        return ModBlockEntities.SURVEY_AUGER_PORT_BE.get();
    }
}
