package com.lycoris.tectonic.content.compendium.book;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

public enum BookUpgrade {
    CARTOGRAPHERS_MAP, FIELD_QUILL, ASSAY_LEDGER, DRILL_MANIFEST;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String nameKey() {
        return "item.create_tectonic." + id();
    }

    static ListTag save(Set<BookUpgrade> upgrades) {
        ListTag list = new ListTag();
        upgrades.forEach(upgrade -> list.add(StringTag.valueOf(upgrade.id())));
        return list;
    }

    static Set<BookUpgrade> load(CompoundTag tag) {
        Set<BookUpgrade> upgrades = EnumSet.noneOf(BookUpgrade.class);
        ListTag list = tag.getList("upgrades", Tag.TAG_STRING);
        for (BookUpgrade upgrade : values()) {
            if (list.contains(StringTag.valueOf(upgrade.id()))) upgrades.add(upgrade);
        }
        return upgrades;
    }
}
