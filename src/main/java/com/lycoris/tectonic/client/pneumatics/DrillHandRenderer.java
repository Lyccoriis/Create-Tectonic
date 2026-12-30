package com.lycoris.tectonic.client.pneumatics;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.pneumatics.PneumaticDrillItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = CreateTectonic.MOD_ID)
public final class DrillHandRenderer {
    private static final float GRIP_X = 0.68F;
    private static final float GRIP_Y = 0.13F;
    private static final float GRIP_Z = -0.05F;
    private static final float GRIP_YAW = 25.0F;
    private static float shakeAmount;
    private static float lastTime;

    private DrillHandRenderer() {
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getItemStack().getItem() instanceof PneumaticDrillItem)) return;

        boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
        float side = rightHanded ? 1.0F : -1.0F;
        float equip = event.getEquipProgress();
        PoseStack ms = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int light = event.getPackedLight();

        ms.pushPose();
        shake(ms, Minecraft.getInstance().options.keyAttack.isDown());

        if (player.getOffhandItem().isEmpty() && !player.isInvisible()) {
            ms.pushPose();
            renderSupportArm(ms, buffer, light, player, side, equip);
            ms.popPose();
        }

        ms.pushPose();
        ms.translate(side * 0.56F, -0.52F - equip * 0.6F, -0.72F);
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player,
                event.getItemStack(),
                rightHanded ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                !rightHanded, ms, buffer, light);
        ms.popPose();

        ms.popPose();
        event.setCanceled(true);
    }

    private static void shake(PoseStack ms, boolean mining) {
        float time = AnimationTickHolder.getRenderTime();
        float delta = Mth.clamp(time - lastTime, 0.0F, 1.0F);
        lastTime = time;
        shakeAmount = Mth.lerp(Math.min(1.0F, delta * 0.18F), shakeAmount, mining ? 1.0F : 0.0F);
        if (shakeAmount < 0.001F) return;
        ms.translate(Mth.sin(time * 2.4F) * 0.005F * shakeAmount, Mth.cos(time * 2.8F) * 0.004F * shakeAmount,
                (Mth.sin(time * 4.5F) * 0.008F + Mth.sin(time * 7.2F) * 0.004F) * shakeAmount);
    }

    private static void renderSupportArm(PoseStack ms, MultiBufferSource buffer, int light, LocalPlayer player,
                                         float side, float equip) {
        float arm = -side;
        ms.translate(arm * 0.54F + side * GRIP_X, -0.4F - equip * 0.6F + GRIP_Y, -0.42F + GRIP_Z);
        ms.mulPose(Axis.YP.rotationDegrees(arm * (75.0F + GRIP_YAW)));
        ms.translate(arm * -1.0F, 3.6F, 3.5F);
        ms.mulPose(Axis.ZP.rotationDegrees(arm * 120.0F));
        ms.mulPose(Axis.XP.rotationDegrees(200.0F));
        ms.mulPose(Axis.YP.rotationDegrees(arm * -135.0F));
        ms.translate(arm * 5.6F, 0.0F, 0.0F);
        ms.mulPose(Axis.YP.rotationDegrees(arm * 40.0F));

        PlayerRenderer renderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        if (side > 0) {
            renderer.renderLeftHand(ms, buffer, light, player);
        } else {
            renderer.renderRightHand(ms, buffer, light, player);
        }
    }
}
