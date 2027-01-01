package com.lycoris.tectonic.content.portabledrill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;

public record DrillFuel(float rate) {
    public static final Codec<DrillFuel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("rate", 1.0f).forGetter(DrillFuel::rate)
    ).apply(instance, DrillFuel::new));
}
