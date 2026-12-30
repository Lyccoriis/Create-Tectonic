package com.lycoris.tectonic.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lycoris.tectonic.content.pneumatics.DrillDamageSource;
import com.lycoris.tectonic.content.pneumatics.PneumaticDrillItem;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public abstract class PlayerAttackMixin {
    @WrapOperation(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/damagesource/DamageSources;playerAttack(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/damagesource/DamageSource;"))
    private DamageSource tectonic$drillSource(DamageSources sources, Player player, Operation<DamageSource> original) {
        if (player.getMainHandItem().getItem() instanceof PneumaticDrillItem) return DrillDamageSource.of(player);
        return original.call(sources, player);
    }
}
