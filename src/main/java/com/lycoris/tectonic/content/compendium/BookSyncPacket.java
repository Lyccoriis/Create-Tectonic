package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.CreateTectonic;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BookSyncPacket(int containerId, CompoundTag data) implements CustomPacketPayload {
    public static final Type<BookSyncPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "book_sync"));

    public static final StreamCodec<ByteBuf, BookSyncPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BookSyncPacket::containerId,
            ByteBufCodecs.TRUSTED_COMPOUND_TAG, BookSyncPacket::data,
            BookSyncPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
