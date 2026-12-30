package com.lycoris.tectonic.client.casing;

import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.CTType;
import net.createmod.catnip.data.Couple;
import net.minecraft.resources.ResourceLocation;

public class TectonicSpriteShifts {
    public static final CTSpriteShiftEntry REINFORCED_CASING =
            getCT(AllCTTypes.OMNIDIRECTIONAL, "casing/reinforced");
    public static final Couple<CTSpriteShiftEntry> REINFORCED_COGWHEEL_SIDE = Couple.create(
            getCT(AllCTTypes.VERTICAL, "casing/reinforced_cogwheel_side"),
            getCT(AllCTTypes.HORIZONTAL, "casing/reinforced_cogwheel_side"));

    private static CTSpriteShiftEntry getCT(CTType type, String name) {
        return CTSpriteShifter.getCT(
                type,
                ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/" + name),
                ResourceLocation.fromNamespaceAndPath("create_tectonic", "block/" + name + "_connected")
        );
    }
}