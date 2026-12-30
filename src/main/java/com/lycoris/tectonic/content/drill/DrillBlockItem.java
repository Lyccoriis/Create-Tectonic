package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.foundation.PlacePermission;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.lycoris.tectonic.registry.ModDataComponents.DrillSavedData;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class DrillBlockItem extends BlockItem {
    public DrillBlockItem(DrillCoreBlock block, Properties properties) {
        super(block, properties);
    }

    public DrillKind kind() {
        return ((DrillCoreBlock) getBlock()).kind();
    }

    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos origin = context.getClickedPos();
        Direction facing = context.getHorizontalDirection().getOpposite();

        if (!kind().shape().hasFloor(level, origin, facing)) {
            if (context.getPlayer() != null)
                context.getPlayer().displayClientMessage(
                        Component.translatable("gui.create_tectonic.drill.needs_floor").withStyle(ChatFormatting.RED), true);
            return null;
        }
        if (!kind().shape().hasSpace(level, origin, facing)) {
            if (context.getPlayer() != null)
                context.getPlayer().displayClientMessage(
                        Component.translatable("gui.create_tectonic.drill.not_enough_space").withStyle(ChatFormatting.RED), true);
            return null;
        }
        BlockState state = getBlock().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, facing);
        return canPlace(context, state) ? state : null;
    }

    @Override
    protected boolean canPlace(BlockPlaceContext context, BlockState state) {
        if (!super.canPlace(context, state)) return false;
        Player player = context.getPlayer();
        if (!(context.getLevel() instanceof ServerLevel level) || player == null) return true;
        BlockPos origin = context.getClickedPos();
        Direction facing = state.getValue(DrillCoreBlock.HORIZONTAL_FACING);
        for (BlockPos cell : kind().shape().positions(origin, facing)) {
            if (!PlacePermission.allows(level, cell, player)) {
                DrillClaims.refuse(player, "gui.create_tectonic.drill.claimed");
                return false;
            }
        }
        BlockPos mining = kind().shape().miningPos(kind().shape().corePos(origin, facing), facing);
        if (!DrillClaims.veinAllows(level, new ChunkPos(mining), origin.getY(), player)) {
            DrillClaims.refuse(player, "message.create_tectonic.vein_claimed");
            return false;
        }
        return true;
    }

    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        Level level = context.getLevel();
        BlockPos origin = context.getClickedPos();
        Direction facing = state.getValue(DrillCoreBlock.HORIZONTAL_FACING);
        if (level.isClientSide) return true;

        DrillStructureBuilder.place(level, origin, facing, (DrillCoreBlock) getBlock());

        if (!(level.getBlockEntity(kind().shape().corePos(origin, facing)) instanceof DrillCoreBlockEntity core))
            return true;
        DrillSavedData data = context.getItemInHand().get(ModDataComponents.DRILL_SAVED_DATA.get());
        if (data != null && data.hasData()) core.restoreFromSavedData(data);
        return true;
    }
}
