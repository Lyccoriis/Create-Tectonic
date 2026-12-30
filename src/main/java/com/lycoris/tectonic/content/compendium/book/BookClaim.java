package com.lycoris.tectonic.content.compendium.book;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public record BookClaim(ResourceLocation dimension, int motherX, int motherZ, String ore, int reserve, int capacity,
                        long lastSeen, boolean closed) {
    public BookKey key() {
        return new BookKey(dimension, motherX, motherZ);
    }

    public BookClaim withClosed(boolean next) {
        return new BookClaim(dimension, motherX, motherZ, ore, reserve, capacity, lastSeen, next);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", dimension.toString());
        tag.putInt("x", motherX);
        tag.putInt("z", motherZ);
        tag.putString("ore", ore);
        tag.putInt("reserve", reserve);
        tag.putInt("capacity", capacity);
        tag.putLong("last_seen", lastSeen);
        tag.putBoolean("closed", closed);
        return tag;
    }

    static BookClaim load(CompoundTag tag) {
        return new BookClaim(ResourceLocation.parse(tag.getString("dimension")), tag.getInt("x"), tag.getInt("z"),
                tag.getString("ore"), tag.getInt("reserve"), tag.getInt("capacity"), tag.getLong("last_seen"),
                tag.getBoolean("closed"));
    }
}
