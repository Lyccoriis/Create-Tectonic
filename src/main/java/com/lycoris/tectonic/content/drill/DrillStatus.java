package com.lycoris.tectonic.content.drill;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public enum DrillStatus {
    WORKING, DEPLETED, BROKEN, WRONG_TIER, IDLE, MISSING, NO_HEAD, WRONG_OUTPUT, NOTHING_HERE, FULL, PAUSED, NO_FUEL, SUB_LEVEL;

    public static final StreamCodec<ByteBuf, DrillStatus> STREAM_CODEC = StreamCodec.of(
            (buf, val) -> ByteBufCodecs.VAR_INT.encode(buf, val.ordinal()),
            buf -> fromOrdinal(ByteBufCodecs.VAR_INT.decode(buf))
    );

    public static DrillStatus fromOrdinal(int index) {
        DrillStatus[] all = values();
        return index >= 0 && index < all.length ? all[index] : IDLE;
    }

    public static DrillStatus fromName(String name) {
        for (DrillStatus status : values()) {
            if (status.name().equals(name)) return status;
        }
        return IDLE;
    }
}
