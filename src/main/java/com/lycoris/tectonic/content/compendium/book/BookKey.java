package com.lycoris.tectonic.content.compendium.book;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public record BookKey(ResourceLocation dimension, int x, int z) {
    public static BookKey groupOf(CompoundTag sample) {
        boolean grouped = sample.contains("mother_chunk_x");
        return new BookKey(ResourceLocation.parse(sample.getString("dimension")),
                sample.getInt(grouped ? "mother_chunk_x" : "chunk_x"),
                sample.getInt(grouped ? "mother_chunk_z" : "chunk_z"));
    }
}
