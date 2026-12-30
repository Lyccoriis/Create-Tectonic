package com.lycoris.tectonic.content.ore.gen;

public record BiomeEffect(float rarity, float size, float reserve, float dominance) {
    public static final BiomeEffect NEUTRAL = new BiomeEffect(1f, 1f, 1f, 1f);
}
