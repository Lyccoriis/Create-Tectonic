package com.lycoris.tectonic.client.reserve;

import com.lycoris.tectonic.registry.ModItems;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class ReserveItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static final float GUI_FRONT_BLOCK = 0.6F;
    private static final float GUI_FRONT_FLAT = 0.05F;
    private static final float WORLD_FRONT_BLOCK = 0.54F;
    private static final float WORLD_FRONT_FLAT = 0.0035F;

    private ItemStack glass;

    public ReserveItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (glass == null) glass = new ItemStack(ModItems.MAGNIFYING_GLASS.get());
        ItemRenderer items = Minecraft.getInstance().getItemRenderer();
        BakedModel glassModel = ReserveItemModel.modelOf(glass);
        ItemStack target = ReserveItemModel.targetStack(stack);
        BakedModel targetModel = ReserveItemModel.modelOf(target);
        boolean block = targetModel.isGui3d();
        boolean leftHand = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        items.render(target, context, leftHand, poseStack, bufferSource, packedLight, packedOverlay, targetModel);

        if (context == ItemDisplayContext.GUI) {
            MultiBufferSource.BufferSource batch =
                    block && bufferSource instanceof MultiBufferSource.BufferSource b ? b : null;
            if (batch != null) {
                batch.endBatch();
                Lighting.setupForFlatItems();
            }
            poseStack.translate(0.0F, 0.0F, block ? GUI_FRONT_BLOCK : GUI_FRONT_FLAT);
            items.render(glass, context, false, poseStack, bufferSource, packedLight, packedOverlay, glassModel);
            if (batch != null) {
                batch.endBatch();
                Lighting.setupFor3DItems();
            }
        } else {
            targetModel.getTransforms().getTransform(context).apply(leftHand, poseStack);
            poseStack.translate(0.0F, 0.0F, block ? WORLD_FRONT_BLOCK : WORLD_FRONT_FLAT);
            items.render(glass, ItemDisplayContext.NONE, false, poseStack, bufferSource, packedLight,
                    packedOverlay, glassModel);
        }
        poseStack.popPose();
    }
}
