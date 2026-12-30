package com.lycoris.tectonic.client.pneumatics;

import com.lycoris.tectonic.content.pneumatics.PneumaticDrillItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;
import java.util.Optional;

@EventBusSubscriber(value = Dist.CLIENT, modid = "create_tectonic")
public class PneumaticDrillClientEvents {
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) return;
        if (player.getMainHandItem().getItem() instanceof PneumaticDrillItem
                || player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof PneumaticDrillItem) {
            if (player.swinging) {
                player.swingTime = 0;
                player.swinging = false;
            }
            player.attackAnim = 0.0F;
            player.oAttackAnim = 0.0F;

            if (Minecraft.getInstance().options.keyAttack.isDown()) {
                Vec3 eyePos = player.getEyePosition(1.0f);
                Vec3 lookVec = player.getLookAngle();
                Vec3 reach = eyePos.add(lookVec.scale(4.0));

                AABB searchBox = player.getBoundingBox().expandTowards(lookVec.scale(4.0)).inflate(1.0);
                List<LivingEntity> entities = player.level().getEntitiesOfClass(
                        LivingEntity.class, searchBox,
                        e -> e != player && e.isAlive());

                LivingEntity target = null;
                double closest = Double.MAX_VALUE;

                for (LivingEntity entity : entities) {
                    Optional<Vec3> hit = entity.getBoundingBox().clip(eyePos, reach);
                    if (hit.isPresent()) {
                        double dist = eyePos.distanceToSqr(hit.get());
                        if (dist < closest) {
                            closest = dist;
                            target = entity;
                        }
                    }
                }

                MultiPlayerGameMode gameMode = Minecraft.getInstance().gameMode;
                if (target != null && gameMode != null && player.getAttackStrengthScale(0.0F) >= 1.0F) {
                    gameMode.attack(player, target);
                }
            }
        }
    }
}
