package com.lycoris.tectonic.client.researchtable;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.client.ModPartialModels;
import com.lycoris.tectonic.client.survey.DeskBook;
import com.lycoris.tectonic.content.survey.table.ResearchTableBlock;
import com.lycoris.tectonic.content.survey.table.ResearchTableBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ResearchTableRenderer extends SafeBlockEntityRenderer<ResearchTableBlockEntity> {
    private static final ResourceLocation BOOK_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CreateTectonic.MOD_ID, "textures/entity/survey/researchtable/compendium_book.png");
    private static final Vec3 DESK = new Vec3(24 / 16.0, 12.5 / 16.0, 7.5 / 16.0);
    private static final float LENS_DROP = 3 / 16f;
    private static final float ITEM_SCALE = 0.375f;
    private static final Vec3 TRAY = new Vec3(8 / 16.0, 12 / 16.0 + ITEM_SCALE / 32, 7 / 16.0);
    private static final Vec3 SHELF = new Vec3(21.5 / 16.0, 3 / 16.0 + ITEM_SCALE / 2, 8 / 16.0);

    private final BookModel book;

    public ResearchTableRenderer(BlockEntityRendererProvider.Context context) {
        book = new BookModel(context.bakeLayer(ModelLayers.BOOK));
    }

    @Override
    protected void renderSafe(ResearchTableBlockEntity table, float partialTick,
                              PoseStack poseStack, MultiBufferSource bufferSource,
                              int light, int overlay) {
        BlockState state = table.getBlockState();
        Direction facing = state.getValue(ResearchTableBlock.FACING);
        int sideLight = LevelRenderer.getLightColor(table.getLevel(),
                ResearchTableBlock.getExtensionPos(table.getBlockPos(), facing));

        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        poseStack.translate(-0.5, 0, -0.5);

        lens(table, partialTick, state, poseStack, bufferSource, light);
        if (table.hasBook())
            DeskBook.draw(book, BOOK_TEXTURE, DESK, table.animation.pageTurn(partialTick) / 2, DeskBook.OPEN_ANGLE,
                    poseStack, bufferSource, sideLight, overlay);
        tray(table, poseStack, bufferSource, light, overlay);
        shelf(table, poseStack, bufferSource, sideLight, overlay);
        poseStack.popPose();
    }

    private static void lens(ResearchTableBlockEntity table, float partialTick, BlockState state,
                             PoseStack poseStack, MultiBufferSource bufferSource, int light) {
        float lowered = table.animation.lens(partialTick);
        poseStack.pushPose();
        poseStack.translate(0, -LENS_DROP * lowered * lowered * (3 - 2 * lowered), 0);
        CachedBuffers.partial(ModPartialModels.TABLE_LENS, state).light(light)
                .renderInto(poseStack, bufferSource.getBuffer(RenderType.cutout()));
        poseStack.popPose();
    }

    private static void tray(ResearchTableBlockEntity table, PoseStack poseStack, MultiBufferSource bufferSource,
                             int light, int overlay) {
        poseStack.pushPose();
        poseStack.translate(TRAY.x, TRAY.y, TRAY.z);
        poseStack.mulPose(Axis.XP.rotationDegrees(90));
        item(table, table.trayStack(), poseStack, bufferSource, light, overlay);
        poseStack.popPose();
    }

    private static void shelf(ResearchTableBlockEntity table, PoseStack poseStack, MultiBufferSource bufferSource,
                              int light, int overlay) {
        poseStack.pushPose();
        poseStack.translate(SHELF.x, SHELF.y, SHELF.z);
        item(table, table.bagStack(), poseStack, bufferSource, light, overlay);
        poseStack.popPose();
    }

    private static void item(ResearchTableBlockEntity table, ItemStack stack, PoseStack poseStack,
                             MultiBufferSource bufferSource, int light, int overlay) {
        if (stack.isEmpty()) return;
        poseStack.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay,
                poseStack, bufferSource, table.getLevel(), 0);
    }

    @Override
    public AABB getRenderBoundingBox(ResearchTableBlockEntity table) {
        return new AABB(table.getBlockPos()).inflate(1).expandTowards(0, 1, 0);
    }

    @Override
    public boolean shouldRenderOffScreen(ResearchTableBlockEntity table) {
        return true;
    }
}
