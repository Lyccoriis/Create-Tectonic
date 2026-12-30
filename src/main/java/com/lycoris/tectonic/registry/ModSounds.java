package com.lycoris.tectonic.registry;

import com.lycoris.tectonic.CreateTectonic;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, CreateTectonic.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> DRILL_WORKING = register("drill_working");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORE_DRILL_CARRIAGE = register("ore_drill_carriage");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORE_DRILL_STONES = register("ore_drill_stones");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRILL_SPIN_DOWN = register("drill_spin_down");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRILL_FLUID = register("drill_fluid");
    public static final DeferredHolder<SoundEvent, SoundEvent> PORTABLE_BURNER = register("portable_burner");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEAD_SWAP = register("head_swap");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, name)));
    }
}
