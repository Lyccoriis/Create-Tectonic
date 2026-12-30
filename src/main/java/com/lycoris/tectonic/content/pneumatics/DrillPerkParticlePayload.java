package com.lycoris.tectonic.content.pneumatics;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record DrillPerkParticlePayload(BlockPos pos, PerkType perkType) implements CustomPacketPayload {
    public enum PerkType {
        AMETHYST,
        AIR_SAVE;

        public static PerkType fromByte(byte b) {
            return values()[b];
        }

        public byte toByte() {
            return (byte) ordinal();
        }
    }

    public static final CustomPacketPayload.Type<DrillPerkParticlePayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("create_tectonic", "drill_perk_particle"));

    public static final StreamCodec<FriendlyByteBuf, DrillPerkParticlePayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeBlockPos(payload.pos());
                        buf.writeByte(payload.perkType().toByte());
                    },
                    buf -> new DrillPerkParticlePayload(
                            buf.readBlockPos(),
                            PerkType.fromByte(buf.readByte())
                    )
            );

    @Override
    public CustomPacketPayload.Type<DrillPerkParticlePayload> type() {
        return TYPE;
    }
}