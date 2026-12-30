package com.lycoris.tectonic.client.drill;

import com.lycoris.tectonic.client.ModPartialModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.world.level.block.state.BlockState;

public final class DrillMark {
    private static final float MODEL_X = 0.5f;
    private static final float MODEL_Z = 0.25f;
    private static final float MODEL_SPACING = 9 / 16f;
    private static final float HIDDEN = 0.01f;

    private DrillMark() {}

    public static void draw(float x, float z, float open, BlockState state, PoseStack poseStack,
                            VertexConsumer buffer, int light) {
        draw(0, x, z, open, 1, state, poseStack, buffer, light);
    }

    static void draw(int variant, float x, float z, float open, float stones, BlockState state,
                     PoseStack poseStack, VertexConsumer buffer, int light) {
        if (open < HIDDEN) return;
        poseStack.pushPose();
        poseStack.translate(x, 0, z);
        poseStack.scale(open, 1, open);
        poseStack.translate(-MODEL_X, 0, -MODEL_Z - variant * MODEL_SPACING);
        CachedBuffers.partial(ModPartialModels.ORE_CARVES[variant], state).light(light).renderInto(poseStack, buffer);
        if (stones >= HIDDEN) {
            poseStack.scale(1, stones, 1);
            CachedBuffers.partial(ModPartialModels.ORE_RUBBLE[variant], state).light(light).renderInto(poseStack, buffer);
        }
        poseStack.popPose();
    }
}
