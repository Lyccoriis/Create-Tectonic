package com.lycoris.tectonic.content.pneumatics;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record DrillMiningPayload(int entityId, boolean drilling) implements CustomPacketPayload {
    public static final Type<DrillMiningPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("create_tectonic", "drill_mining"));

    public static final StreamCodec<ByteBuf, DrillMiningPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, DrillMiningPayload::entityId,
                    ByteBufCodecs.BOOL, DrillMiningPayload::drilling,
                    DrillMiningPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}