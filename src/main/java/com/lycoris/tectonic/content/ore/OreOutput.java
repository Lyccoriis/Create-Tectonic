package com.lycoris.tectonic.content.ore;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public sealed interface OreOutput permits OreOutput.Item, OreOutput.Fluid {
    ResourceLocation id();

    Component displayName();

    record Item(ResourceLocation id) implements OreOutput {
        @Override
        public Component displayName() {
            return BuiltInRegistries.ITEM.get(id).getDescription();
        }
    }

    record Fluid(ResourceLocation id, int mbPerOperation) implements OreOutput {
        @Override
        public Component displayName() {
            return BuiltInRegistries.FLUID.get(id).getFluidType().getDescription();
        }
    }
}
