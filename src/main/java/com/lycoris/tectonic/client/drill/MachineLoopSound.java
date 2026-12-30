package com.lycoris.tectonic.client.drill;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

@OnlyIn(Dist.CLIENT)
public class MachineLoopSound extends AbstractTickableSoundInstance {
    private static final float FADE_STEP = 0.05f;

    private static final Map<BlockEntity, MachineLoopSound> ACTIVE = new HashMap<>();

    private final BlockEntity machine;
    private final BooleanSupplier running;

    private MachineLoopSound(BlockEntity machine, SoundEvent sound, BooleanSupplier running) {
        super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.machine = machine;
        this.running = running;
        this.looping = true;
        this.volume = FADE_STEP;
        this.x = machine.getBlockPos().getX() + 0.5;
        this.y = machine.getBlockPos().getY() + 0.5;
        this.z = machine.getBlockPos().getZ() + 0.5;
    }

    public static void tick(BlockEntity machine, SoundEvent sound, BooleanSupplier running) {
        if (!running.getAsBoolean()) return;
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        MachineLoopSound playing = ACTIVE.get(machine);
        if (playing != null && sounds.isActive(playing)) return;
        ACTIVE.keySet().removeIf(BlockEntity::isRemoved);
        MachineLoopSound loop = new MachineLoopSound(machine, sound, running);
        ACTIVE.put(machine, loop);
        sounds.play(loop);
    }

    @Override
    public void tick() {
        volume = Mth.clamp(volume + (running.getAsBoolean() ? FADE_STEP : -FADE_STEP), 0f, 1f);
        if (machine.isRemoved() || volume == 0f) stop();
    }
}
