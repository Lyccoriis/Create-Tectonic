package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.registry.ModBlocks;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.minecraft.world.item.Item;

import java.util.function.Function;
import java.util.function.Supplier;

public record DrillKind(String name, Function<SmartBlockEntity, DrillOutput> output,
                        Supplier<? extends Item> item, DrillShape shape) {
    public static final DrillKind FRACKING = new DrillKind("fracking", FluidDrillOutput::new,
            () -> ModBlocks.FRACKING_DRILL_ITEM.get(), DrillShape.FRACKING);

    public static final DrillKind ORE = new DrillKind("ore", ItemDrillOutput::new,
            () -> ModBlocks.ORE_DRILL_ITEM.get(), DrillShape.ORE);
}
