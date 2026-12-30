package com.lycoris.tectonic.client.survey;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class DeskBook {
    public static final float OPEN_ANGLE = 1.35f;

    private static final float DESK_LEAN = -22.5f;
    private static final float SPINE_Y = 1.1f / 16;
    private static final float SPINE_Z = 0.5f / 16;
    private static final float BOOK_MODEL_ANGLE = 1.25f;
    private static final float SHEET_MIN = 0.015f;
    private static final float SHEET_MAX = 0.985f;

    private DeskBook() {}

    public static void draw(BookModel book, ResourceLocation texture, Vec3 desk, float flip, float open,
                            PoseStack poseStack, MultiBufferSource bufferSource, int light, int overlay) {
        poseStack.pushPose();
        poseStack.translate(desk.x, desk.y, desk.z);
        poseStack.mulPose(Axis.XP.rotationDegrees(DESK_LEAN));
        poseStack.translate(0, SPINE_Y, SPINE_Z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-90));
        poseStack.mulPose(Axis.ZP.rotationDegrees(90));
        book.setupAnim(0, 1 - sheet(flip + 0.25f), 1 - sheet(flip + 0.75f), open / BOOK_MODEL_ANGLE);
        book.render(poseStack, bufferSource.getBuffer(RenderType.entitySolid(texture)), light, overlay, -1);
        poseStack.popPose();
    }

    private static float sheet(float flip) {
        return Mth.clamp(Mth.frac(flip) * 1.6f - 0.3f, SHEET_MIN, SHEET_MAX);
    }
}
