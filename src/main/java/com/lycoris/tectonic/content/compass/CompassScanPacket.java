package com.lycoris.tectonic.content.compass;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record CompassScanPacket(int kind, int status, int x, int z, String ore, int reserve, String dimension)
        implements CustomPacketPayload {
    public static final int NONE_IN_RANGE = 0;
    public static final int FOUND = 1;
    public static final int NO_TABLE = 2;

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("create_tectonic", "compass_scan");
    public static final Type<CompassScanPacket> TYPE = new Type<>(ID);

    public static final StreamCodec<ByteBuf, CompassScanPacket> STREAM_CODEC = StreamCodec.of(
            CompassScanPacket::write, CompassScanPacket::read);

    private static void write(ByteBuf buf, CompassScanPacket packet) {
        ByteBufCodecs.VAR_INT.encode(buf, packet.kind);
        ByteBufCodecs.VAR_INT.encode(buf, packet.status);
        buf.writeInt(packet.x);
        buf.writeInt(packet.z);
        ByteBufCodecs.stringUtf8(256).encode(buf, packet.ore);
        ByteBufCodecs.VAR_INT.encode(buf, packet.reserve);
        ByteBufCodecs.stringUtf8(256).encode(buf, packet.dimension);
    }

    private static CompassScanPacket read(ByteBuf buf) {
        return new CompassScanPacket(ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                buf.readInt(), buf.readInt(), ByteBufCodecs.stringUtf8(256).decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.stringUtf8(256).decode(buf));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
