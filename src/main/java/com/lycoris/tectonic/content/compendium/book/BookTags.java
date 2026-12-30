package com.lycoris.tectonic.content.compendium.book;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.Collection;
import java.util.function.Consumer;

final class BookTags {
    private BookTags() {}

    static ListTag list(Collection<CompoundTag> tags) {
        ListTag list = new ListTag();
        tags.forEach(tag -> list.add(tag.copy()));
        return list;
    }

    static void forEach(CompoundTag tag, String key, Consumer<CompoundTag> consumer) {
        ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            consumer.accept(list.getCompound(i));
        }
    }

    static ResourceKey<Level> level(ResourceLocation dimension) {
        return ResourceKey.create(Registries.DIMENSION, dimension);
    }
}
