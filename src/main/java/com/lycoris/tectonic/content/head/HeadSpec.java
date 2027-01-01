package com.lycoris.tectonic.content.head;

import com.lycoris.tectonic.registry.ModDataMaps;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public record HeadSpec(HeadTier tier, HeadBranch branch) {
    public static final List<HeadSpec> ALL = buildAll();
    public static final Codec<HeadSpec> CODEC = Codec.STRING.comapFlatMap(HeadSpec::parse, HeadSpec::id);
    public static final Codec<HeadSpec> LEGACY_CODEC = Codec.STRING.comapFlatMap(HeadSpec::parse, HeadSpec::legacyName);

    public String id() {
        return branch == HeadBranch.MAIN ? tier.getSerializedName()
                : tier.getSerializedName() + "_" + branch.getSerializedName();
    }

    public HeadStats stats() {
        HeadStats base = HeadStatTable.get(this);
        HeadData data = BuiltInRegistries.ITEM.wrapAsHolder(HeadItems.head(this)).getData(ModDataMaps.HEAD_STATS);
        return data == null ? base : data.apply(base);
    }

    public String legacyName() {
        return id().toUpperCase(Locale.ROOT);
    }

    public static DataResult<HeadSpec> parse(String id) {
        String lower = id.toLowerCase(Locale.ROOT);
        for (HeadSpec spec : ALL) {
            if (spec.id().equals(lower)) return DataResult.success(spec);
        }
        return DataResult.error(() -> "Unknown head: " + id);
    }

    private static List<HeadSpec> buildAll() {
        List<HeadSpec> all = new ArrayList<>();
        for (HeadBranch branch : HeadBranch.values()) {
            for (HeadTier tier : HeadTier.values()) {
                if (tier != HeadTier.CREATIVE) all.add(new HeadSpec(tier, branch));
            }
        }
        all.add(new HeadSpec(HeadTier.CREATIVE, HeadBranch.MAIN));
        return List.copyOf(all);
    }
}
