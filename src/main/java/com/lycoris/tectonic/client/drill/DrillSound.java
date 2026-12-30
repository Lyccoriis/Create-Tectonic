package com.lycoris.tectonic.client.drill;

import com.lycoris.tectonic.content.drill.DrillCoreBlockEntity;
import com.lycoris.tectonic.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class DrillSound extends AbstractTickableSoundInstance {
    private static final float FULL_VOLUME = 0.8f;
    private static final float QUIET_SHARE = 0.25f;
    private static final float SLOW_PITCH = 0.7f;
    private static final float FULL_PITCH = 1.1f;
    private static final float FADE_BELOW = 0.12f;
    private static final float SLOWEST_SPIN = 0.2f;
    private static final float FULL_RPM = 256f;
    private static final float SPIN_UP = 0.0125f;
    private static final float SPIN_DOWN = 0.0085f;

    private static final Map<DrillCoreBlockEntity, DrillSound> ACTIVE = new HashMap<>();

    private final DrillCoreBlockEntity drill;
    private float spin;
    private boolean windingDown;

    private DrillSound(DrillCoreBlockEntity drill) {
        super(ModSounds.DRILL_WORKING.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.drill = drill;
        this.looping = true;
        this.volume = 1.0e-4f;
        this.x = drill.getBlockPos().getX() + 0.5;
        this.y = drill.getBlockPos().getY() + 0.5;
        this.z = drill.getBlockPos().getZ() + 0.5;
    }

    public static void tick(DrillCoreBlockEntity drill) {
        if (!drill.isDrilling()) return;
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        DrillSound playing = ACTIVE.get(drill);
        if (playing != null && sounds.isActive(playing)) return;
        ACTIVE.keySet().removeIf(DrillCoreBlockEntity::isRemoved);
        DrillSound sound = new DrillSound(drill);
        ACTIVE.put(drill, sound);
        sounds.play(sound);
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (drill.isRemoved()) {
            stop();
            return;
        }
        float target = drill.isDrilling()
                ? Mth.lerp(Math.min(Math.abs(drill.getSpeed()) / FULL_RPM, 1f), SLOWEST_SPIN, 1f)
                : 0f;
        if (target > 0f) windingDown = false;
        else if (!windingDown) {
            windingDown = true;
            if (spin > FADE_BELOW)
                Minecraft.getInstance().level.playLocalSound(drill.getBlockPos(), ModSounds.DRILL_SPIN_DOWN.get(),
                        SoundSource.BLOCKS, 1f, 1f, false);
        }
        float step = target > spin ? SPIN_UP : SPIN_DOWN;
        spin += Mth.clamp(target - spin, -step, step);
        if (target == 0f && spin <= 0.002f) {
            stop();
            return;
        }
        pitch = Mth.lerp(spin, SLOW_PITCH, FULL_PITCH);
        volume = FULL_VOLUME * Mth.lerp(spin, QUIET_SHARE, 1f) * Mth.clamp(spin / FADE_BELOW, 0f, 1f);
    }
}
