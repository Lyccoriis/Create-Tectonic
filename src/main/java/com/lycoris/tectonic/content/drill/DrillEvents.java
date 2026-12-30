package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.portabledrill.PortableDrillBlock;
import com.lycoris.tectonic.content.portabledrill.PortableDrillTopBlock;
import com.lycoris.tectonic.foundation.BreakPermission;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

@EventBusSubscriber(modid = CreateTectonic.MOD_ID)
public class DrillEvents {
    @SubscribeEvent
    public static void onTakeHead(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getItemStack().isEmpty()
                || !event.getEntity().isShiftKeyDown()) return;
        Block block = event.getLevel().getBlockState(event.getPos()).getBlock();
        if (block instanceof DrillStructuralBlock || block instanceof DrillCoreBlock
                || block instanceof PortableDrillBlock || block instanceof PortableDrillTopBlock)
            event.setUseBlock(TriState.TRUE);
    }

    @SubscribeEvent
    public static void onDrillBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer().level() instanceof ServerLevel level)) return;
        BlockState state = event.getState();
        BlockPos corePos;
        if (state.getBlock() instanceof DrillStructuralBlock) corePos = DrillStructuralBlock.corePos(event.getPos(), state);
        else if (state.getBlock() instanceof DrillCoreBlock) corePos = event.getPos();
        else return;
        if (!(level.getBlockEntity(corePos) instanceof DrillCoreBlockEntity core)) return;
        if (core.hasStoredOutput()) {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(
                    Component.translatable("gui.create_tectonic.drill.empty_first").withStyle(ChatFormatting.RED), true);
        } else if (!corePos.equals(event.getPos()) && !BreakPermission.allows(level, corePos, event.getPlayer())) {
            event.setCanceled(true);
        }
    }
}
