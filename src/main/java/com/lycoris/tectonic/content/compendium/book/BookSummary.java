package com.lycoris.tectonic.content.compendium.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record BookSummary(int samples, int squares, int claims, int upgrades, boolean shared) {
    public static final BookSummary EMPTY = new BookSummary(0, 0, 0, 0, false);

    public static final Codec<BookSummary> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.fieldOf("samples").forGetter(BookSummary::samples),
            Codec.INT.optionalFieldOf("squares", 0).forGetter(BookSummary::squares),
            Codec.INT.optionalFieldOf("claims", 0).forGetter(BookSummary::claims),
            Codec.INT.optionalFieldOf("upgrades", 0).forGetter(BookSummary::upgrades),
            Codec.BOOL.fieldOf("shared").forGetter(BookSummary::shared)
    ).apply(inst, BookSummary::new));

    public static final StreamCodec<ByteBuf, BookSummary> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BookSummary::samples,
            ByteBufCodecs.VAR_INT, BookSummary::squares,
            ByteBufCodecs.VAR_INT, BookSummary::claims,
            ByteBufCodecs.VAR_INT, BookSummary::upgrades,
            ByteBufCodecs.BOOL, BookSummary::shared,
            BookSummary::new);
}
