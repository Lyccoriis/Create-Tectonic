package com.lycoris.tectonic.content.ore.gen;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.config.TServer;
import com.lycoris.tectonic.content.ore.OreDefinition;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

public class BiomeFilter {
    private static final float MAX_FACTOR = 8f;

    public static Holder<Biome> biomeAt(ServerLevel level, int chunkX, int chunkZ) {
        return level.getUncachedNoiseBiome(QuartPos.fromBlock(chunkX * 16 + 8), QuartPos.fromBlock(TConfigs.server().oreGen.biomeSampleY.get()), QuartPos.fromBlock(chunkZ * 16 + 8));
    }

    public static BiomeEffect effect(Holder<Biome> biome, OreDefinition def) {
        float rarity = 1f;
        float size = 1f;
        float reserve = 1f;
        float dominance = 1f;
        boolean any = false;
        for (OreDefinition.BiomeBonus bonus : def.biomeBonuses()) {
            if (!matches(biome, bonus.tag(), bonus.biome())) continue;
            any = true;
            rarity *= bonus.rarity();
            size *= bonus.size();
            reserve *= bonus.reserve();
            dominance *= bonus.dominance();
        }
        if (!any) return BiomeEffect.NEUTRAL;
        TServer.OreGen config = TConfigs.server().oreGen;
        return new BiomeEffect(
                apply(rarity, config.biomeRarityIntensity.get()),
                apply(size, config.biomeSizeIntensity.get()),
                apply(reserve, config.biomeReserveIntensity.get()),
                apply(dominance, config.biomeDominanceIntensity.get()));
    }

    public static float maxSize(OreDefinition def) {
        float size = 1f;
        for (OreDefinition.BiomeBonus bonus : def.biomeBonuses()) {
            if (bonus.size() > 1f) size *= bonus.size();
        }
        return apply(size, TConfigs.server().oreGen.biomeSizeIntensity.get());
    }

    public static boolean isBlacklisted(Holder<Biome> biome, OreDefinition def) {
        for (OreDefinition.BiomeFilter filter : def.biomeBlacklist()) {
            if (matches(biome, filter.tag(), filter.biome())) return true;
        }
        return false;
    }

    public static TagKey<Biome> resolveTagKey(String tagId) {
        ResourceLocation id = ResourceLocation.tryParse(tagId);
        return id == null ? null : TagKey.create(Registries.BIOME, id);
    }

    private static boolean matches(Holder<Biome> biome, String tag, String biomeId) {
        if (tag != null) {
            TagKey<Biome> tagKey = resolveTagKey(tag);
            return tagKey != null && biome.is(tagKey);
        }
        if (biomeId != null) {
            ResourceLocation id = ResourceLocation.tryParse(biomeId);
            return id != null && biome.is(ResourceKey.create(Registries.BIOME, id));
        }
        return false;
    }

    private static float apply(float combined, double intensity) {
        float clamped = Math.min(combined, MAX_FACTOR);
        return (float) Math.min(MAX_FACTOR, StrictMath.pow(clamped, intensity));
    }
}
