package com.lycoris.tectonic.compat.sable;

import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public final class SubLevels {
    private SubLevels() {}

    public static boolean contains(Level level, ChunkPos chunk) {
        return SableCompanion.INSTANCE.getContaining(level, chunk.x, chunk.z) != null;
    }
}
