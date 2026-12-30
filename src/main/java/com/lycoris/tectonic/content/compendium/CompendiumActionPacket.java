package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.compendium.book.BookKey;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record CompendiumActionPacket(int containerId, Action action, int id, int x, int z,
                                     String dimension, String name, String text) implements CustomPacketPayload {
    public static final int MAX_NAME = 32;
    public static final int MAX_NOTES = 512;
    private static final int MAX_DIMENSION = 256;

    public enum Action {
        SET_SAMPLE_TEXT, DELETE_SAMPLE, BOOKMARK, TAPE_MAP, TAKE_MAP, RENAME_AREA, UNBIND_DRILL, REBIND_DRILL,
        CLOSE_CLAIM
    }

    public static final Type<CompendiumActionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "compendium_action"));

    public static final StreamCodec<FriendlyByteBuf, CompendiumActionPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.containerId());
                buf.writeEnum(packet.action());
                buf.writeVarInt(packet.id());
                buf.writeInt(packet.x());
                buf.writeInt(packet.z());
                buf.writeUtf(packet.dimension(), MAX_DIMENSION);
                buf.writeUtf(packet.name(), MAX_NAME);
                buf.writeUtf(packet.text(), MAX_NOTES);
            },
            buf -> new CompendiumActionPacket(buf.readVarInt(), buf.readEnum(Action.class), buf.readVarInt(),
                    buf.readInt(), buf.readInt(), buf.readUtf(MAX_DIMENSION), buf.readUtf(MAX_NAME),
                    buf.readUtf(MAX_NOTES)));

    public static CompendiumActionPacket sampleText(int containerId, int sampleId, String name, String notes) {
        return new CompendiumActionPacket(containerId, Action.SET_SAMPLE_TEXT, sampleId, 0, 0, "", name, notes);
    }

    public static CompendiumActionPacket deleteSample(int containerId, int sampleId) {
        return byId(containerId, Action.DELETE_SAMPLE, sampleId);
    }

    public static CompendiumActionPacket bookmark(int containerId, String dimension, int x, int z) {
        return new CompendiumActionPacket(containerId, Action.BOOKMARK, 0, x, z, dimension, "", "");
    }

    public static CompendiumActionPacket tapeMap(int containerId, int slot) {
        return byId(containerId, Action.TAPE_MAP, slot);
    }

    public static CompendiumActionPacket takeMap(int containerId, int mapId) {
        return byId(containerId, Action.TAKE_MAP, mapId);
    }

    public static CompendiumActionPacket renameArea(int containerId, int areaId, String name) {
        return new CompendiumActionPacket(containerId, Action.RENAME_AREA, areaId, 0, 0, "", name, "");
    }

    public static CompendiumActionPacket unbindDrill(int containerId, GlobalPos drill) {
        return drill(containerId, Action.UNBIND_DRILL, drill);
    }

    public static CompendiumActionPacket rebindDrill(int containerId, GlobalPos drill) {
        return drill(containerId, Action.REBIND_DRILL, drill);
    }

    public static CompendiumActionPacket closeClaim(int containerId, BookKey claim) {
        return new CompendiumActionPacket(containerId, Action.CLOSE_CLAIM, 0, claim.x(), claim.z(),
                claim.dimension().toString(), "", "");
    }

    private static CompendiumActionPacket byId(int containerId, Action action, int id) {
        return new CompendiumActionPacket(containerId, action, id, 0, 0, "", "", "");
    }

    private static CompendiumActionPacket drill(int containerId, Action action, GlobalPos drill) {
        return new CompendiumActionPacket(containerId, action, drill.pos().getY(), drill.pos().getX(),
                drill.pos().getZ(), drill.dimension().location().toString(), "", "");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
