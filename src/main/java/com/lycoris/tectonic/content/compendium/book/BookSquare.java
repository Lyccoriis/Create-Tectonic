package com.lycoris.tectonic.content.compendium.book;

import net.minecraft.nbt.CompoundTag;

public record BookSquare(SquareKey key, int mapId, int surveyed, int waiting, int area) {
    CompoundTag save() {
        CompoundTag tag = key.save();
        tag.putInt("map", mapId);
        tag.putInt("surveyed", surveyed);
        tag.putInt("waiting", waiting);
        tag.putInt("area", area);
        return tag;
    }

    static BookSquare load(CompoundTag tag) {
        return new BookSquare(SquareKey.load(tag), tag.getInt("map"), tag.getInt("surveyed"),
                tag.getInt("waiting"), tag.getInt("area"));
    }
}
