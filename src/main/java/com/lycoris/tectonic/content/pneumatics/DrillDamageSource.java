package com.lycoris.tectonic.content.pneumatics;

import com.lycoris.tectonic.CreateTectonic;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class DrillDamageSource extends DamageSource {
    public static final ResourceKey<DamageType> TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "pneumatic_drill"));
    private static final int MESSAGES = 10;

    private DrillDamageSource(Player attacker) {
        super(attacker.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TYPE), attacker);
    }

    public static DamageSource of(Player attacker) {
        return new DrillDamageSource(attacker);
    }

    @Override
    public Component getLocalizedDeathMessage(LivingEntity victim) {
        return Component.translatable(
                "death.attack.create_tectonic.pneumatic_drill." + victim.getRandom().nextInt(MESSAGES),
                victim.getDisplayName(), getEntity().getDisplayName());
    }
}
