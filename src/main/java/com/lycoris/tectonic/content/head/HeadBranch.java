package com.lycoris.tectonic.content.head;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum HeadBranch implements StringRepresentable {
    MAIN, AMETHYST, QUARTZ, OBSIDIAN;

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
