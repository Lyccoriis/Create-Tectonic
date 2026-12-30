package com.lycoris.tectonic.foundation;

public final class ChunkKey {
    private ChunkKey() {
    }

    public static long pack(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }
}
