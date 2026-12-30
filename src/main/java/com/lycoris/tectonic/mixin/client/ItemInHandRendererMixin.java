package com.lycoris.tectonic.mixin.client;

import com.lycoris.tectonic.content.pneumatics.PneumaticDrillItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
    @Shadow private float mainHandHeight;
    @Shadow private float oMainHandHeight;
    @Shadow private ItemStack mainHandItem;

    @Inject(method = "tick", at = @At("TAIL"))
    private void suppressDrillDipTick(CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null
                && player.getMainHandItem().getItem() instanceof PneumaticDrillItem
                && mainHandItem.getItem() instanceof PneumaticDrillItem) {
            this.mainHandHeight = 1.0f;
            this.oMainHandHeight = 1.0f;
        }
    }

    @Inject(method = "renderHandsWithItems", at = @At("HEAD"))
    private void suppressDrillDipRender(float partialTicks,
                                        PoseStack poseStack,
                                        MultiBufferSource.BufferSource bufferSource,
                                        LocalPlayer player,
                                        int light,
                                        CallbackInfo ci) {
        if (player != null
                && player.getMainHandItem().getItem() instanceof PneumaticDrillItem
                && mainHandItem.getItem() instanceof PneumaticDrillItem) {
            this.mainHandHeight = 1.0f;
            this.oMainHandHeight = 1.0f;
        }
    }
}
