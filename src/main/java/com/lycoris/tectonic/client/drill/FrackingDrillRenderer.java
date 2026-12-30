package com.lycoris.tectonic.client.drill;

import com.lycoris.tectonic.client.ModPartialModels;
import com.lycoris.tectonic.client.head.HeadModels;
import com.lycoris.tectonic.content.drill.DrillCoreBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

final class FrackingDrillRenderer {
    private static final float STROKE = 9 / 16f;
    private static final float BIT_Y = 2 / 16f;
    private static final float FLUID_HALF_WIDTH = 4.95f / 16;
    private static final float FLUID_BOTTOM = 36.05f / 16;
    private static final float FLUID_HEIGHT = 7.9f / 16;
    private static final float FLUID_BACK = 22.05f / 16;
    private static final float FLUID_FRONT = 23f / 16;

    private FrackingDrillRenderer() {}

    static void render(DrillCoreBlockEntity drill, Direction facing, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int light) {
        BlockState state = drill.getBlockState();

        poseStack.pushPose();
        poseStack.translate(0.5 + facing.getStepX(), -2.0, 0.5 + facing.getStepZ());
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        VertexConsumer buffer = bufferSource.getBuffer(RenderType.cutoutMipped());
        if (drill.isDrilling())
            DrillMark.draw(0, 0, 1, state, poseStack, buffer, light);

        fluid(drill, partialTick, poseStack, bufferSource, light);
        buffer = bufferSource.getBuffer(RenderType.cutoutMipped());
        draw(ModPartialModels.FRACKING_FRAME, state, poseStack, buffer, light);

        float stroke = drill.motion(partialTick) / DrillCoreBlockEntity.STROKE_FRAMES;
        poseStack.translate(0, -STROKE * (1 - Mth.cos(Mth.TWO_PI * stroke)) / 2, 0);
        draw(ModPartialModels.FRACKING_SLIDE, state, poseStack, buffer, light);

        poseStack.mulPose(Axis.YP.rotation(
                KineticBlockEntityRenderer.getAngleForBe(drill, drill.getBlockPos(), facing.getAxis())));
        draw(ModPartialModels.FRACKING_STRING, state, poseStack, buffer, light);
        poseStack.translate(0, BIT_Y, 0);
        PartialModel bit = HeadModels.fracking(drill.getHeadInventory().getStackInSlot(0));
        if (bit != null) draw(bit, state, poseStack, buffer, light);

        poseStack.popPose();
    }

    private static void fluid(DrillCoreBlockEntity drill, float partialTick, PoseStack poseStack,
                              MultiBufferSource bufferSource, int light) {
        if (!(drill.getOutput() instanceof SmartFluidTankBehaviour tank)) return;
        FluidStack fluid = tank.getPrimaryTank().getRenderedFluid();
        float fill = Mth.clamp(tank.getPrimaryTank().getFluidLevel().getValue(partialTick), 0, 1);
        if (fluid.isEmpty() || fill <= 0) return;

        NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
                -FLUID_HALF_WIDTH, FLUID_BOTTOM, FLUID_BACK,
                FLUID_HALF_WIDTH, FLUID_BOTTOM + FLUID_HEIGHT * fill, FLUID_FRONT,
                bufferSource, poseStack, light, false, true);
    }

    private static void draw(PartialModel model, BlockState state, PoseStack poseStack, VertexConsumer buffer,
                             int light) {
        CachedBuffers.partial(model, state).light(light).renderInto(poseStack, buffer);
    }
}
