package com.lycoris.tectonic.content.head;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum HeadTier implements StringRepresentable {
    IRON, BRASS, DIAMOND, NETHERITE, CREATIVE;

    public static final Codec<HeadTier> CODEC = StringRepresentable.fromEnum(HeadTier::values);

    public boolean canMine(HeadTier required) {
        return this == CREATIVE || compareTo(required) >= 0;
    }

    public static HeadTier lenient(String name) {
        if (name == null) return IRON;
        String lower = name.toLowerCase(Locale.ROOT);
        for (HeadTier tier : values()) {
            if (tier.getSerializedName().equals(lower)) return tier;
        }
        return IRON;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
