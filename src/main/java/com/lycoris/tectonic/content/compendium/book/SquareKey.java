package com.lycoris.tectonic.content.compendium.book;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public record SquareKey(ResourceLocation dimension, int x, int z) {
    public static final int CHUNKS = 32;
    private static final int SHIFT = 5;
    private static final int OFFSET = 4;

    public static SquareKey of(ResourceLocation dimension, int chunkX, int chunkZ) {
        return new SquareKey(dimension, (chunkX + OFFSET) >> SHIFT, (chunkZ + OFFSET) >> SHIFT);
    }

    public int firstChunkX() {
        return x * CHUNKS - OFFSET;
    }

    public int firstChunkZ() {
        return z * CHUNKS - OFFSET;
    }

    public int index(int chunkX, int chunkZ) {
        return chunkX - firstChunkX() + (chunkZ - firstChunkZ()) * CHUNKS;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", dimension.toString());
        tag.putInt("x", x);
        tag.putInt("z", z);
        return tag;
    }

    public static SquareKey load(CompoundTag tag) {
        return new SquareKey(ResourceLocation.parse(tag.getString("dimension")), tag.getInt("x"), tag.getInt("z"));
    }
}
