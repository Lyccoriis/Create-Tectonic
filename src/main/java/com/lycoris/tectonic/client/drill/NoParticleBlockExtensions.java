package com.lycoris.tectonic.client.drill;

import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;

public final class NoParticleBlockExtensions implements IClientBlockExtensions {
    public static final NoParticleBlockExtensions INSTANCE = new NoParticleBlockExtensions();

    private NoParticleBlockExtensions() {
    }

    @Override
    public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos,
                                     ParticleEngine manager) {
        return true;
    }

    @Override
    public boolean addHitEffects(BlockState state, Level level, HitResult target,
                                 ParticleEngine manager) {
        return true;
    }
}
