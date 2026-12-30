package com.lycoris.tectonic.content.compendium.book;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public record BookArea(int id, ResourceLocation dimension, String name, int order) {
    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("id", id);
        tag.putString("dimension", dimension.toString());
        tag.putString("name", name);
        tag.putInt("order", order);
        return tag;
    }

    static BookArea load(CompoundTag tag) {
        return new BookArea(tag.getInt("id"), ResourceLocation.parse(tag.getString("dimension")),
                tag.getString("name"), tag.getInt("order"));
    }
}
