package com.lycoris.tectonic.client.pneumatics;

import com.lycoris.tectonic.client.ModPartialModels;
import com.lycoris.tectonic.content.head.HeadSpec;
import com.lycoris.tectonic.content.head.HeadTier;
import com.lycoris.tectonic.content.pneumatics.DrillMiningTracker;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModelRenderer;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.WeakHashMap;

public class PneumaticDrillRenderer extends CustomRenderedItemModelRenderer {
    private static final float RPM_TO_DEG_PER_TICK = 0.3F;

    private static final float IDLE_SPEED = 4.8F;
    private static final float SPIN_UP_FACTOR = 0.08F;
    private static final float SPIN_DOWN_FACTOR = 0.01F;

    private final Map<Player, Spin> spins = new WeakHashMap<>();

    @Override
    protected void render(ItemStack stack, CustomRenderedItemModel model,
                          PartialItemModelRenderer renderer,
                          ItemDisplayContext transformType, PoseStack ms,
                          MultiBufferSource buffer, int light, int overlay) {
        BakedModel originalModel = model.getOriginalModel();
        while (originalModel instanceof CustomRenderedItemModel custom) {
            originalModel = custom.getOriginalModel();
        }

        String headTypeName = stack.get(
                ModDataComponents.PNEUMATIC_DRILL_HEAD.get());

        Player holder = holderOf(stack, transformType);
        Spin spin = holder == null ? new Spin() : spins.computeIfAbsent(holder, player -> new Spin());
        if (holder != null) {
            boolean mining = DrillMiningTracker.isDrilling(holder.getUUID());
            spin.advance(mining ? getTierSpeed(headTypeName) : IDLE_SPEED);
        }

        PartialModel head = headTypeName != null ? getHeadModel(headTypeName) : null;

        renderer.renderSolid(originalModel, light);

        ms.pushPose();
        ms.translate(0.0F, 0.03125F, 0.0F);
        ms.mulPose(Axis.ZP.rotationDegrees(spin.cogAngle));
        ms.translate(0.0F, -0.03125F, 0.0F);
        renderer.renderSolid(ModPartialModels.PNEUMATIC_COG.get(), light);
        ms.popPose();

        if (head != null) {
            ms.pushPose();
            ms.translate(0.0F, 0.03125F, 0.0F);
            ms.mulPose(Axis.ZP.rotationDegrees(spin.headAngle));
            ms.translate(0.0F, -0.03125F, 0.0F);
            renderer.renderSolid(head.get(), light);
            ms.popPose();
        }
    }

    private static Player holderOf(ItemStack stack, ItemDisplayContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (context.firstPerson()) return mc.player;
        if (mc.level == null || context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) return null;
        for (Player player : mc.level.players()) {
            if (player.getMainHandItem() == stack) return player;
        }
        return null;
    }

    private float getTierSpeed(String headTypeName) {
        if (headTypeName == null) return IDLE_SPEED;

        HeadSpec spec = HeadSpec.parse(headTypeName).result().orElse(null);
        if (spec == null || spec.tier() == HeadTier.CREATIVE) return IDLE_SPEED;

        float rpm = switch (spec.tier()) {
            case IRON      -> 64.0F;
            case BRASS     -> 128.0F;
            case DIAMOND   -> 192.0F;
            case NETHERITE -> 256.0F;
            default        -> 0.0F;
        };

        return rpm * RPM_TO_DEG_PER_TICK;
    }

    private PartialModel getHeadModel(String type) {
        return switch (type) {
            case "IRON"     -> ModPartialModels.PNEUMATIC_HEAD_IRON;
            case "BRASS"    -> ModPartialModels.PNEUMATIC_HEAD_BRASS;
            case "DIAMOND"  -> ModPartialModels.PNEUMATIC_HEAD_DIAMOND;
            case "NETHERITE"-> ModPartialModels.PNEUMATIC_HEAD_NETHERITE;

            case "IRON_QUARTZ"        -> ModPartialModels.PNEUMATIC_HEAD_IRON_QUARTZ;
            case "BRASS_QUARTZ"       -> ModPartialModels.PNEUMATIC_HEAD_BRASS_QUARTZ;
            case "DIAMOND_QUARTZ"     -> ModPartialModels.PNEUMATIC_HEAD_DIAMOND_QUARTZ;
            case "NETHERITE_QUARTZ"   -> ModPartialModels.PNEUMATIC_HEAD_NETHERITE_QUARTZ;

            case "IRON_AMETHYST"      -> ModPartialModels.PNEUMATIC_HEAD_IRON_AMETHYST;
            case "BRASS_AMETHYST"     -> ModPartialModels.PNEUMATIC_HEAD_BRASS_AMETHYST;
            case "DIAMOND_AMETHYST"   -> ModPartialModels.PNEUMATIC_HEAD_DIAMOND_AMETHYST;
            case "NETHERITE_AMETHYST" -> ModPartialModels.PNEUMATIC_HEAD_NETHERITE_AMETHYST;

            case "IRON_OBSIDIAN"      -> ModPartialModels.PNEUMATIC_HEAD_IRON_OBSIDIAN;
            case "BRASS_OBSIDIAN"     -> ModPartialModels.PNEUMATIC_HEAD_BRASS_OBSIDIAN;
            case "DIAMOND_OBSIDIAN"   -> ModPartialModels.PNEUMATIC_HEAD_DIAMOND_OBSIDIAN;
            case "NETHERITE_OBSIDIAN" -> ModPartialModels.PNEUMATIC_HEAD_NETHERITE_OBSIDIAN;

            default -> null;
        };
    }

    private static final class Spin {
        private float headSpeed = IDLE_SPEED;
        private float cogSpeed = IDLE_SPEED;
        private float headAngle;
        private float cogAngle;
        private float lastRenderTime = -1.0F;

        private void advance(float targetSpeed) {
            float renderTime = AnimationTickHolder.getRenderTime();
            float dt = lastRenderTime < 0.0F ? 0.0F : renderTime - lastRenderTime;
            if (dt < 0.0F || dt > 5.0F) dt = 0.0F;
            lastRenderTime = renderTime;

            headSpeed = approach(headSpeed, targetSpeed, 1.0F);
            cogSpeed = approach(cogSpeed, targetSpeed, 1.2F);
            headAngle = (headAngle + headSpeed * dt) % 360.0F;
            cogAngle = (cogAngle + cogSpeed * dt) % 360.0F;
        }

        private static float approach(float speed, float target, float factor) {
            float next = speed + (target - speed) * (target > speed ? SPIN_UP_FACTOR : SPIN_DOWN_FACTOR) * factor;
            return Math.abs(next - target) < 0.01F ? target : next;
        }
    }
}