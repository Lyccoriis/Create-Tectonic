package com.lycoris.tectonic.client.drill;

import com.lycoris.tectonic.client.ModPartialModels;
import com.lycoris.tectonic.client.head.HeadModels;
import com.lycoris.tectonic.content.drill.DrillCoreBlock;
import com.lycoris.tectonic.content.drill.DrillCoreBlockEntity;
import com.lycoris.tectonic.content.drill.DrillShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

final class OreDrillRenderer {
    private static final float HEAD_Z = 0.25f;
    private static final float DRUM_Y = 21 / 16f;
    private static final float DRUM_Z = -1.5f;
    private static final int STOP_SPACING = 9;

    private OreDrillRenderer() {}

    static void render(DrillCoreBlockEntity drill, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int light) {
        BlockState state = drill.getBlockState();
        Direction facing = state.getValue(DrillCoreBlock.HORIZONTAL_FACING);
        Direction right = facing.getClockWise();
        BlockPos core = drill.getBlockPos();
        BlockPos port = DrillShape.ORE.portPos(core, facing);
        BlockPos center = DrillShape.at(DrillShape.ORE.originFromCore(core, facing), facing, 0, 0, 2);
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.cutoutMipped());

        sideShaft(drill, core, core, right.getOpposite(), poseStack, buffer, light);
        sideShaft(drill, core, port, right, poseStack, buffer, light);

        float frame = drill.motion(partialTick);
        int cycle = DrillCoreBlockEntity.CYCLE_FRAMES;
        float slide = OreDrillMotion.carriage(frame, cycle) / 16;
        float ram = OreDrillMotion.ram(frame, cycle) / 16;
        float angle = KineticBlockEntityRenderer.getAngleForBe(drill, core, right.getAxis());

        poseStack.pushPose();
        poseStack.translate(center.getX() - core.getX() + 0.5, 0, center.getZ() - core.getZ() + 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        poseStack.translate(-0.5, 0, -0.5);

        draw(ModPartialModels.ORE_FRAME, state, poseStack, buffer, light);
        ground(state, frame, cycle, poseStack, buffer, light);

        poseStack.pushPose();
        poseStack.translate(0, DRUM_Y, DRUM_Z);
        poseStack.mulPose(Axis.XP.rotation(angle * right.getAxisDirection().getStep()));
        poseStack.translate(0, -DRUM_Y, -DRUM_Z);
        draw(ModPartialModels.ORE_DRUM, state, poseStack, buffer, light);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0, 0, slide);
        draw(ModPartialModels.ORE_CARRIAGE, state, poseStack, buffer, light);

        poseStack.pushPose();
        poseStack.translate(0, 2, HEAD_Z - 0.5f);
        SuperByteBuffer input = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, Direction.UP);
        KineticBlockEntityRenderer.kineticRotationTransform(input, drill, Direction.Axis.Y, angle, light)
                .renderInto(poseStack, buffer);
        poseStack.popPose();

        turning(ModPartialModels.ORE_SLEEVE, state, ram / 2, angle, poseStack, buffer, light);
        turning(ModPartialModels.ORE_BEARING, state, ram, angle, poseStack, buffer, light);
        PartialModel head = HeadModels.ore(drill.getHeadInventory().getStackInSlot(0));
        if (head != null) turning(head, state, ram, angle, poseStack, buffer, light);

        poseStack.translate(0, ram, 0);
        draw(ModPartialModels.ORE_RAM, state, poseStack, buffer, light);
        poseStack.popPose();
        poseStack.popPose();
    }

    private static void sideShaft(DrillCoreBlockEntity drill, BlockPos core, BlockPos end, Direction side,
                                  PoseStack poseStack, VertexConsumer buffer, int light) {
        Direction.Axis axis = side.getAxis();
        poseStack.pushPose();
        poseStack.translate(end.getX() - core.getX(), 0, end.getZ() - core.getZ());
        SuperByteBuffer shaft = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, drill.getBlockState(), side);
        KineticBlockEntityRenderer.kineticRotationTransform(shaft, drill, axis,
                        KineticBlockEntityRenderer.getAngleForBe(drill, end, axis), light)
                .renderInto(poseStack, buffer);
        poseStack.popPose();
    }

    private static void ground(BlockState state, float frame, int cycle, PoseStack poseStack,
                               VertexConsumer buffer, int light) {
        for (int stop = 0; stop < OreDrillMotion.CARVES; stop++) {
            DrillMark.draw(stop, 0.5f, HEAD_Z + stop * STOP_SPACING / 16f, OreDrillMotion.carve(stop, frame, cycle),
                    OreDrillMotion.stones(stop, frame, cycle), state, poseStack, buffer, light);
        }
    }

    private static void turning(PartialModel model, BlockState state, float drop, float angle, PoseStack poseStack,
                                VertexConsumer buffer, int light) {
        poseStack.pushPose();
        poseStack.translate(0.5, drop, HEAD_Z);
        poseStack.mulPose(Axis.YP.rotation(angle));
        poseStack.translate(-0.5, 0, -HEAD_Z);
        draw(model, state, poseStack, buffer, light);
        poseStack.popPose();
    }

    private static void draw(PartialModel model, BlockState state, PoseStack poseStack, VertexConsumer buffer,
                             int light) {
        CachedBuffers.partial(model, state).light(light).renderInto(poseStack, buffer);
    }
}
