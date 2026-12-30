package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.content.ore.OreOutput;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public interface DrillOutput {
    boolean accepts(OreOutput output);

    boolean hasRoomFor(OreOutput output, int units);

    boolean insert(OreOutput output, int units, boolean simulate);

    boolean isEmpty();

    void spill(Level level, BlockPos pos);

    BlockEntityBehaviour behaviour();
}
