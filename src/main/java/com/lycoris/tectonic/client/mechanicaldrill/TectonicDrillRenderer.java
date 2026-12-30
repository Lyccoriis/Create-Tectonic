package com.lycoris.tectonic.client.mechanicaldrill;

import net.neoforged.neoforge.fluids.FluidStack;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import com.lycoris.tectonic.content.mechanicaldrill.DrillTank;
import com.lycoris.tectonic.client.head.HeadModels;
import com.lycoris.tectonic.content.mechanicaldrill.MechanicalDrillHeads;
import com.lycoris.tectonic.content.mechanicaldrill.TectonicDrillBlock;
import com.lycoris.tectonic.content.mechanicaldrill.TectonicDrillBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.math.VecHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public class TectonicDrillRenderer extends KineticBlockEntityRenderer<TectonicDrillBlockEntity> {
    private static final float NICHE_OUTER = 1.05f / 16;
    private static final float NICHE_INNER = 3.95f / 16;
    private static final float WINDOW_BACK = 2.05f / 16;
    private static final float WINDOW_FRONT = 7.95f / 16;
    private static final float WINDOW_LOW = 4.05f / 16;
    private static final float WINDOW_HIGH = 11.95f / 16;

    public TectonicDrillRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(TectonicDrillBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        renderRotatingBuffer(be, getRotatedModel(be, be.getBlockState()), ms, buffer.getBuffer(RenderType.solid()), light);
        renderFluid(be.fluid(), be.fillLevel(partialTicks), be.getBlockState(), ms, buffer, light);
    }

    private static void renderFluid(FluidStack fluid, float fill, BlockState state, PoseStack ms,
                                    MultiBufferSource buffer, int light) {
        if (fluid.isEmpty() || fill <= 0) return;

        Direction facing = state.getValue(TectonicDrillBlock.FACING);
        boolean positive = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        int depth = facing.getAxis().ordinal();
        int across = TectonicDrillBlock.pipeAxis(state).ordinal();
        int side = 3 - depth - across;

        float[] min = new float[3];
        float[] max = new float[3];
        min[depth] = positive ? WINDOW_BACK : 1 - WINDOW_FRONT;
        max[depth] = positive ? WINDOW_FRONT : 1 - WINDOW_BACK;
        min[across] = WINDOW_LOW;
        max[across] = WINDOW_HIGH;
        float top = min[1] + (max[1] - min[1]) * Math.min(fill, 1);

        for (boolean far : new boolean[]{false, true}) {
            min[side] = far ? 1 - NICHE_INNER : NICHE_OUTER;
            max[side] = far ? 1 - NICHE_OUTER : NICHE_INNER;
            NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
                    min[0], min[1], min[2], max[0], top, max[2],
                    buffer, ms, light, true, false);
        }
    }

    @Override
    protected SuperByteBuffer getRotatedModel(TectonicDrillBlockEntity be, BlockState state) {
        return CachedBuffers.partialFacing(HeadModels.get(be.getHeadType().spec()), state);
    }

    public static void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld, ContraptionMatrices matrices, MultiBufferSource buffer) {
        if (context.contraption.getBlockEntityClientSide(context.localPos) instanceof TectonicDrillBlockEntity be
                && !be.fluid().isEmpty()) {
            PoseStack ms = matrices.getViewProjection();
            PoseStack model = matrices.getModel();
            ms.pushPose();
            ms.last().pose().mul(model.last().pose());
            ms.last().normal().mul(model.last().normal());
            renderFluid(be.fluid(), be.fluid().getAmount() / (float) DrillTank.CAPACITY, context.state, ms, buffer,
                    LevelRenderer.getLightColor(renderWorld, context.localPos));
            ms.popPose();
        }
        if (VisualizationManager.supportsVisualization(context.world)) return;

        BlockState state = context.state;
        Direction facing = state.getValue(TectonicDrillBlock.FACING);
        float speed = context.contraption.stalled || !VecHelper.isVecPointingTowards(context.relativeMotion, facing.getOpposite())
                ? context.getAnimationSpeed() : 0.0F;
        float angle = AnimationTickHolder.getRenderTime() / 20.0F * speed % 360.0F;

        CachedBuffers.partial(HeadModels.get(MechanicalDrillHeads.fromContext(context).spec()), state)
                .transform(matrices.getModel())
                .center()
                .rotateYDegrees(AngleHelper.horizontalAngle(facing))
                .rotateXDegrees(AngleHelper.verticalAngle(facing))
                .rotateZDegrees(angle)
                .uncenter()
                .light(LevelRenderer.getLightColor(renderWorld, context.localPos))
                .useLevelLight(context.world, matrices.getWorld())
                .renderInto(matrices.getViewProjection(), buffer.getBuffer(RenderType.solid()));
    }
}
