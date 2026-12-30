package com.lycoris.tectonic.client.drill;

import com.lycoris.tectonic.content.drill.DrillCoreBlock;
import com.lycoris.tectonic.content.drill.DrillCoreBlockEntity;
import com.lycoris.tectonic.content.drill.DrillKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;

public class DrillRenderer extends SafeBlockEntityRenderer<DrillCoreBlockEntity> {
    @Override
    protected void renderSafe(DrillCoreBlockEntity blockEntity, float partialTick,
                              PoseStack poseStack, MultiBufferSource bufferSource,
                              int packedLight, int packedOverlay) {
        if (blockEntity.kind() == DrillKind.ORE) {
            OreDrillRenderer.render(blockEntity, partialTick, poseStack, bufferSource, packedLight);
            return;
        }
        Direction facing = blockEntity.getBlockState().getValue(DrillCoreBlock.HORIZONTAL_FACING);
        SuperByteBuffer shaftBuffer = CachedBuffers.block(KineticBlockEntityRenderer.shaft(facing.getAxis()));
        KineticBlockEntityRenderer.standardKineticRotationTransform(shaftBuffer, blockEntity, packedLight);
        shaftBuffer.renderInto(poseStack, bufferSource.getBuffer(RenderType.cutoutMipped()));

        FrackingDrillRenderer.render(blockEntity, facing, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public boolean shouldRenderOffScreen(DrillCoreBlockEntity blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
