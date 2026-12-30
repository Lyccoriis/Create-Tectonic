package com.lycoris.tectonic.client.drill;

import com.lycoris.tectonic.content.drill.DrillCoreBlockEntity;
import com.lycoris.tectonic.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class OreDrillSounds {
    private static final float SLOWEST_PITCH = 0.8f;
    private static final float FASTEST_PITCH = 1.5f;

    private OreDrillSounds() {
    }

    public static void tick(DrillCoreBlockEntity drill) {
        float from = drill.motion(0);
        float to = drill.motion(1);
        if (to <= from) return;
        float pitch = Mth.clamp(to - from, SLOWEST_PITCH, FASTEST_PITCH);
        if (OreDrillMotion.passed(from, to, OreDrillMotion.MOVE_START))
            play(drill, ModSounds.ORE_DRILL_CARRIAGE.get(), pitch);
        if (OreDrillMotion.passed(from, to, OreDrillMotion.STONES_BREAK))
            play(drill, ModSounds.ORE_DRILL_STONES.get(), pitch);
    }

    private static void play(DrillCoreBlockEntity drill, SoundEvent sound, float pitch) {
        Minecraft.getInstance().level.playLocalSound(drill.getBlockPos(), sound, SoundSource.BLOCKS, 1f, pitch, false);
    }
}
