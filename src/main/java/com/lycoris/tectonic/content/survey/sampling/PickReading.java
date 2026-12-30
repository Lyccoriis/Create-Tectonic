package com.lycoris.tectonic.content.survey.sampling;

import com.lycoris.tectonic.content.ore.Grade;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import io.netty.buffer.ByteBuf;

public record PickReading(String dimension, long chunk, String ore, String grade, int richerStreak) {
    public static final Codec<PickReading> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("dimension").forGetter(PickReading::dimension),
            Codec.LONG.fieldOf("chunk").forGetter(PickReading::chunk),
            Codec.STRING.fieldOf("ore").forGetter(PickReading::ore),
            Codec.STRING.fieldOf("grade").forGetter(PickReading::grade),
            Codec.INT.fieldOf("richer_streak").forGetter(PickReading::richerStreak)
    ).apply(inst, PickReading::new));

    public static final StreamCodec<ByteBuf, PickReading> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public enum Trend { RICHER, POORER, SAME }

    public boolean comparableWith(String otherDimension, long otherChunk, String otherOre) {
        return dimension.equals(otherDimension) && ore.equals(otherOre) && chunk != otherChunk;
    }

    public Trend trendTo(Grade next) {
        int difference = next.compareTo(Grade.byName(grade));
        if (difference > 0) return Trend.RICHER;
        return difference < 0 ? Trend.POORER : Trend.SAME;
    }
}
