package com.lycoris.tectonic.client.surveyauger;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.client.ModPartialModels;
import com.lycoris.tectonic.client.drill.DrillMark;
import com.lycoris.tectonic.client.head.HeadModels;
import com.lycoris.tectonic.client.survey.DeskBook;
import com.lycoris.tectonic.content.compendium.TectonicCompendiumItem;
import com.lycoris.tectonic.content.survey.auger.SurveyAugerBlock;
import com.lycoris.tectonic.content.survey.auger.SurveyAugerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SurveyAugerRenderer extends SafeBlockEntityRenderer<SurveyAugerBlockEntity> {
    private static final ResourceLocation BOOK_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CreateTectonic.MOD_ID, "textures/entity/survey/auger/compendium_book.png");
    private static final float SLIDE_DROP = 12 / 16f;
    private static final float SHAFT_Y = 8 / 16f;
    private static final float AXIS_Z = 1;
    private static final Vec3 DESK = new Vec3(0.5, 13 / 16.0, -2 / 16.0);
    private static final float OPEN_SWAY = 0.05f;

    private final BookModel book;

    public SurveyAugerRenderer(BlockEntityRendererProvider.Context context) {
        book = new BookModel(context.bakeLayer(ModelLayers.BOOK));
    }

    @Override
    protected void renderSafe(SurveyAugerBlockEntity auger, float partialTick,
                              PoseStack poseStack, MultiBufferSource bufferSource,
                              int light, int overlay) {
        BlockState state = auger.getBlockState();
        Direction facing = state.getValue(SurveyAugerBlock.HORIZONTAL_FACING);
        Direction right = facing.getClockWise();
        float angle = KineticBlockEntityRenderer.getAngleForBe(auger, auger.getBlockPos(), right.getAxis())
                * right.getAxisDirection().getStep();
        float lowered = auger.slideTime(partialTick) / SurveyAugerBlockEntity.SLIDE_TICKS;
        float drop = -SLIDE_DROP * (1 - Mth.cos(Mth.PI * lowered)) / 2;
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.cutoutMipped());

        poseStack.pushPose();
        poseStack.translate(0.5 + (right.getStepX() + facing.getStepX()) * 0.5, 0,
                0.5 + (right.getStepZ() + facing.getStepZ()) * 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        poseStack.translate(-0.5, 0, -0.5);

        draw(ModPartialModels.AUGER_FRAME, state, light, poseStack, buffer);
        DrillMark.draw(0.5f, AXIS_Z, -drop / SLIDE_DROP, state, poseStack, buffer, light);

        poseStack.pushPose();
        poseStack.translate(0, SHAFT_Y, AXIS_Z);
        poseStack.mulPose(Axis.XP.rotation(angle));
        poseStack.translate(0, -SHAFT_Y, -AXIS_Z);
        draw(ModPartialModels.AUGER_SHAFT, state, light, poseStack, buffer);
        poseStack.popPose();

        turning(ModPartialModels.AUGER_ROD, state, -angle, light, poseStack, buffer);

        poseStack.pushPose();
        poseStack.translate(0, drop, 0);
        draw(ModPartialModels.AUGER_SLIDE, state, light, poseStack, buffer);
        PartialModel head = HeadModels.auger(auger.inventory.getStackInSlot(SurveyAugerBlockEntity.SLOT_HEAD));
        if (head != null) {
            turning(ModPartialModels.AUGER_BIT, state, -angle, light, poseStack, buffer);
            turning(head, state, -angle, light, poseStack, buffer);
        }
        poseStack.popPose();

        if (auger.inventory.getStackInSlot(SurveyAugerBlockEntity.SLOT_COMPENDIUM).getItem()
                instanceof TectonicCompendiumItem)
            book(auger.bookTime(partialTick), poseStack, bufferSource, light, overlay);
        poseStack.popPose();
    }

    private void book(float ticks, PoseStack poseStack, MultiBufferSource bufferSource, int light, int overlay) {
        float slot = ticks / SurveyAugerBlockEntity.PAGE_TICKS;
        float page = Mth.floor(slot);
        float turn = Mth.clamp((slot - page - 0.3f) / 0.4f, 0, 1);
        float flip = (page + turn * turn * (3 - 2 * turn)) / 2;
        float open = DeskBook.OPEN_ANGLE
                + OPEN_SWAY * Mth.sin(Mth.TWO_PI * ticks / SurveyAugerBlockEntity.CYCLE_TICKS);
        DeskBook.draw(book, BOOK_TEXTURE, DESK, flip, open, poseStack, bufferSource, light, overlay);
    }

    private static void turning(PartialModel model, BlockState state, float angle, int light,
                                PoseStack poseStack, VertexConsumer buffer) {
        poseStack.pushPose();
        poseStack.translate(0.5, 0, AXIS_Z);
        poseStack.mulPose(Axis.YP.rotation(angle));
        poseStack.translate(-0.5, 0, -AXIS_Z);
        draw(model, state, light, poseStack, buffer);
        poseStack.popPose();
    }

    private static void draw(PartialModel model, BlockState state, int light, PoseStack poseStack,
                             VertexConsumer buffer) {
        CachedBuffers.partial(model, state).light(light).renderInto(poseStack, buffer);
    }

    @Override
    public AABB getRenderBoundingBox(SurveyAugerBlockEntity auger) {
        return new AABB(auger.getBlockPos()).inflate(1).expandTowards(0, 2, 0);
    }

    @Override
    public boolean shouldRenderOffScreen(SurveyAugerBlockEntity auger) {
        return true;
    }
}
