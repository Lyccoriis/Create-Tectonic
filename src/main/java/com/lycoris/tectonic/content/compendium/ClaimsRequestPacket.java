package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.CreateTectonic;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ClaimsRequestPacket(int containerId) implements CustomPacketPayload {
    public static final Type<ClaimsRequestPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "claims_request"));

    public static final StreamCodec<ByteBuf, ClaimsRequestPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ClaimsRequestPacket::containerId,
            ClaimsRequestPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
