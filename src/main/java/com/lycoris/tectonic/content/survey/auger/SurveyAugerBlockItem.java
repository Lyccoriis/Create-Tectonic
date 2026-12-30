package com.lycoris.tectonic.content.survey.auger;

import com.lycoris.tectonic.content.drill.DrillClaims;
import com.lycoris.tectonic.foundation.PlacePermission;
import com.lycoris.tectonic.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class SurveyAugerBlockItem extends BlockItem {
    public SurveyAugerBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        if (!SurveyAugerShape.hasSpace(context.getLevel(), context.getClickedPos(), facing)) {
            if (context.getPlayer() != null)
                context.getPlayer().displayClientMessage(Component
                        .translatable("gui.create_tectonic.survey_auger.not_enough_space")
                        .withStyle(ChatFormatting.RED), true);
            return null;
        }
        BlockState state = getBlock().defaultBlockState().setValue(SurveyAugerBlock.HORIZONTAL_FACING, facing);
        return canPlace(context, state) ? state : null;
    }

    @Override
    protected boolean canPlace(BlockPlaceContext context, BlockState state) {
        if (!super.canPlace(context, state)) return false;
        Player player = context.getPlayer();
        if (!(context.getLevel() instanceof ServerLevel level) || player == null) return true;
        Direction facing = state.getValue(SurveyAugerBlock.HORIZONTAL_FACING);
        for (int cell = 0; cell < SurveyAugerShape.CELLS; cell++) {
            if (!PlacePermission.allows(level, SurveyAugerShape.at(context.getClickedPos(), facing, cell), player)) {
                DrillClaims.refuse(player, "gui.create_tectonic.survey_auger.claimed");
                return false;
            }
        }
        return true;
    }

    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        Level level = context.getLevel();
        if (level.isClientSide) return true;
        BlockPos origin = context.getClickedPos();
        Direction facing = state.getValue(SurveyAugerBlock.HORIZONTAL_FACING);

        for (int cell = 0; cell < SurveyAugerShape.CELLS; cell++) {
            BlockPos pos = SurveyAugerShape.at(origin, facing, cell);
            if (!level.getBlockState(pos).isAir()) level.destroyBlock(pos, false);
        }
        for (int cell = 0; cell < SurveyAugerShape.CELLS; cell++) {
            if (cell == SurveyAugerShape.CORE) continue;
            Block block = cell == SurveyAugerShape.PORT
                    ? ModBlocks.SURVEY_AUGER_PORT.get()
                    : ModBlocks.SURVEY_AUGER_STRUCTURE.get();
            level.setBlock(SurveyAugerShape.at(origin, facing, cell), block.defaultBlockState()
                    .setValue(SurveyAugerStructureBlock.FACING, facing)
                    .setValue(SurveyAugerStructureBlock.CELL, cell), Block.UPDATE_ALL);
        }
        BlockPos core = SurveyAugerShape.at(origin, facing, SurveyAugerShape.CORE);
        level.setBlock(core, state, Block.UPDATE_ALL);
        getBlock().setPlacedBy(level, core, state, context.getPlayer(), context.getItemInHand());
        return true;
    }
}
