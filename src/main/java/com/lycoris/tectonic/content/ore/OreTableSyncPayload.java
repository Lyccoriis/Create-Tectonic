package com.lycoris.tectonic.content.ore;

import com.lycoris.tectonic.CreateTectonic;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record OreTableSyncPayload(List<OreDefinition> entries) implements CustomPacketPayload {
    private static final int MAX_ENTRIES = 1024;

    public static final CustomPacketPayload.Type<OreTableSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "ore_table_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OreTableSyncPayload> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public OreTableSyncPayload decode(RegistryFriendlyByteBuf buf) {
                    int size = buf.readVarInt();
                    if (size > MAX_ENTRIES) throw new DecoderException("Ore table too large: " + size);
                    List<OreDefinition> entries = new ArrayList<>(size);
                    for (int i = 0; i < size; i++) entries.add(OreDefinition.STREAM_CODEC.decode(buf));
                    return new OreTableSyncPayload(entries);
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, OreTableSyncPayload payload) {
                    buf.writeVarInt(payload.entries().size());
                    for (OreDefinition def : payload.entries()) OreDefinition.STREAM_CODEC.encode(buf, def);
                }
            };

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
