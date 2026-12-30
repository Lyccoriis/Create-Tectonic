package com.lycoris.tectonic.client.portabledrill;

import com.lycoris.tectonic.client.ModPartialModels;
import com.lycoris.tectonic.client.drill.DrillMark;
import com.lycoris.tectonic.client.head.HeadModels;
import com.lycoris.tectonic.content.portabledrill.PortableDrillBlock;
import com.lycoris.tectonic.content.portabledrill.PortableDrillBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

public class PortableDrillRenderer extends SafeBlockEntityRenderer<PortableDrillBlockEntity> {
    private static final float SLIDE_TRAVEL = 6 / 16f;
    private static final float NEEDLE_PIVOT_Y = 22 / 16f;
    private static final float NEEDLE_SWING = 52;
    private static final float LAVA_BOTTOM = 21.05f / 16f;
    private static final float LAVA_HEIGHT = 5.9f / 16f;
    private static final float[] NICHES = {2.05f / 16f, 12.05f / 16f};
    private static final float NICHE_WIDTH = 1.9f / 16f;
    private static final float NICHE_MIN_Z = 4.05f / 16f;
    private static final float NICHE_MAX_Z = 11.95f / 16f;

    @Override
    protected void renderSafe(PortableDrillBlockEntity drill, float partialTick, PoseStack poseStack,
                              MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = drill.getBlockState();
        float yaw = 180 - state.getValue(PortableDrillBlock.HORIZONTAL_FACING).toYRot();
        int upperLight = LevelRenderer.getLightColor(drill.getLevel(), drill.getBlockPos().above());
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.cutoutMipped());

        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.translate(-0.5, 0, -0.5);

        if (HeadModels.portable(drill.head()) != null)
            DrillMark.draw(0.5f, 0.5f, drill.slideProgress(partialTick), state, poseStack, buffer, packedLight);
        renderNeedle(drill, state, partialTick, poseStack, buffer, upperLight);
        renderSlide(drill, state, partialTick, poseStack, buffer, packedLight, upperLight);
        if (state.getValue(PortableDrillBlock.WINDOW)) renderLava(drill, poseStack, bufferSource);

        poseStack.popPose();
    }

    private static void renderNeedle(PortableDrillBlockEntity drill, BlockState state, float partialTick,
                                     PoseStack poseStack, VertexConsumer buffer, int light) {
        float fill = Mth.clamp(drill.needleFill(partialTick), 0, 1);

        poseStack.pushPose();
        poseStack.translate(0.5, NEEDLE_PIVOT_Y, 0);
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(fill, -NEEDLE_SWING, NEEDLE_SWING)));
        poseStack.translate(-0.5, -NEEDLE_PIVOT_Y, 0);
        CachedBuffers.partial(ModPartialModels.PORTABLE_NEEDLE, state)
                .light(light)
                .renderInto(poseStack, buffer);
        poseStack.popPose();
    }

    private static void renderSlide(PortableDrillBlockEntity drill, BlockState state, float partialTick,
                                    PoseStack poseStack, VertexConsumer buffer, int light, int upperLight) {
        poseStack.pushPose();
        poseStack.translate(0, -SLIDE_TRAVEL * drill.slideProgress(partialTick), 0);
        CachedBuffers.partial(ModPartialModels.PORTABLE_RAM, state)
                .light(upperLight)
                .renderInto(poseStack, buffer);

        float angle = -drill.headAngle(partialTick);
        renderTurning(ModPartialModels.PORTABLE_BEARING, state, angle, poseStack, buffer, light);
        PartialModel head = HeadModels.portable(drill.head());
        if (head != null) renderTurning(head, state, angle, poseStack, buffer, light);
        poseStack.popPose();
    }

    private static void renderTurning(PartialModel model, BlockState state, float angle, PoseStack poseStack,
                                      VertexConsumer buffer, int light) {
        CachedBuffers.partial(model, state)
                .rotateCentered(Axis.YP.rotationDegrees(angle))
                .light(light)
                .renderInto(poseStack, buffer);
    }

    private static void renderLava(PortableDrillBlockEntity drill, PoseStack poseStack,
                                   MultiBufferSource bufferSource) {
        FluidStack fluid = drill.lavaStack();
        float fill = drill.lavaFill();
        if (fluid.isEmpty() || fill <= 0) return;

        float top = LAVA_BOTTOM + LAVA_HEIGHT * Math.min(fill, 1);
        for (float minX : NICHES)
            NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
                    minX, LAVA_BOTTOM, NICHE_MIN_Z, minX + NICHE_WIDTH, top, NICHE_MAX_Z,
                    bufferSource, poseStack, LightTexture.FULL_BRIGHT, false, true);
    }

    @Override
    public boolean shouldRenderOffScreen(PortableDrillBlockEntity drill) {
        return true;
    }
}
