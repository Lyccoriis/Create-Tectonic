package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.compendium.book.SquareKey;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BookSquareRequestPacket(int containerId, SquareKey square, int revision,
                                      long[] colorsHeld) implements CustomPacketPayload {
    public static final int COLOR_WORDS = SquareKey.CHUNKS * SquareKey.CHUNKS / Long.SIZE;

    public static final Type<BookSquareRequestPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "book_square_request"));

    public static final StreamCodec<FriendlyByteBuf, BookSquareRequestPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.containerId());
                buf.writeResourceLocation(packet.square().dimension());
                buf.writeInt(packet.square().x());
                buf.writeInt(packet.square().z());
                buf.writeInt(packet.revision());
                for (int i = 0; i < COLOR_WORDS; i++) buf.writeLong(packet.colorsHeld()[i]);
            },
            buf -> {
                int containerId = buf.readVarInt();
                SquareKey square = new SquareKey(buf.readResourceLocation(), buf.readInt(), buf.readInt());
                int revision = buf.readInt();
                long[] held = new long[COLOR_WORDS];
                for (int i = 0; i < held.length; i++) held[i] = buf.readLong();
                return new BookSquareRequestPacket(containerId, square, revision, held);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
