package com.lycoris.tectonic.content.compendium.book;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public record BookMapItem(int id, ItemStack stack, int zoom, ResourceLocation dimension, List<SquareKey> squares) {
    CompoundTag save(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("id", id);
        tag.put("stack", stack.save(provider));
        tag.putInt("zoom", zoom);
        tag.putString("dimension", dimension.toString());
        tag.put("squares", BookTags.list(squares.stream().map(SquareKey::save).toList()));
        return tag;
    }

    static BookMapItem load(HolderLookup.Provider provider, CompoundTag tag) {
        List<SquareKey> squares = new ArrayList<>();
        BookTags.forEach(tag, "squares", square -> squares.add(SquareKey.load(square)));
        ItemStack stack = ItemStack.parse(provider, tag.getCompound("stack"))
                .orElseThrow(() -> new IllegalStateException("Compendium map item could not be read"));
        return new BookMapItem(tag.getInt("id"), stack, tag.getInt("zoom"),
                ResourceLocation.parse(tag.getString("dimension")), squares);
    }
}
