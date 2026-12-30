package com.lycoris.tectonic.content.compendium.book;

import net.minecraft.nbt.CompoundTag;

public record ChunkFact(String ore, int reserve, String biome, boolean mother, int motherX, int motherZ,
                        float distance, float yieldChance) {
    public ChunkFact unmeasured() {
        return new ChunkFact(ore, 0, biome, mother, motherX, motherZ, distance, 0);
    }

    public CompoundTag save(int x, int z) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", x);
        tag.putInt("z", z);
        tag.putString("ore", ore);
        tag.putInt("reserve", reserve);
        tag.putString("biome", biome);
        tag.putBoolean("mother", mother);
        tag.putInt("mother_x", motherX);
        tag.putInt("mother_z", motherZ);
        tag.putFloat("distance", distance);
        tag.putFloat("yield", yieldChance);
        return tag;
    }

    static ChunkFact load(CompoundTag tag) {
        return new ChunkFact(tag.getString("ore"), tag.getInt("reserve"), tag.getString("biome"),
                tag.getBoolean("mother"), tag.getInt("mother_x"), tag.getInt("mother_z"),
                tag.getFloat("distance"), tag.getFloat("yield"));
    }
}
