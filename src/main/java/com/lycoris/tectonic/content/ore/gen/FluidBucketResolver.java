package com.lycoris.tectonic.content.ore.gen;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.ore.OreDefinition;
import com.lycoris.tectonic.content.ore.OreOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public final class FluidBucketResolver {
    private FluidBucketResolver() {}

    public static ItemStack getBucketStack(String fluidId) {
        if (fluidId == null || fluidId.isEmpty()) return ItemStack.EMPTY;
        ResourceLocation fluidLoc = ResourceLocation.tryParse(fluidId);
        if (fluidLoc == null) return ItemStack.EMPTY;

        Fluid fluid = BuiltInRegistries.FLUID.get(fluidLoc);
        if (fluid != Fluids.EMPTY) {
            Item bucket = fluid.getBucket();
            if (bucket != Items.AIR) return new ItemStack(bucket);
        }

        ResourceLocation bucketLoc = ResourceLocation.fromNamespaceAndPath(
                fluidLoc.getNamespace(), fluidLoc.getPath() + "_bucket");
        if (BuiltInRegistries.ITEM.containsKey(bucketLoc))
            return new ItemStack(BuiltInRegistries.ITEM.get(bucketLoc));

        CreateTectonic.LOGGER.warn("[Tectonic] Could not resolve bucket for fluid '{}'", fluidId);
        return ItemStack.EMPTY;
    }

    public static ItemStack getDisplayStack(OreDefinition entry) {
        if (entry.isFluid()) return getBucketStack(entry.id().toString());
        return entry.output() instanceof OreOutput.Item item ? item.stack().copyWithCount(1) : ItemStack.EMPTY;
    }
}