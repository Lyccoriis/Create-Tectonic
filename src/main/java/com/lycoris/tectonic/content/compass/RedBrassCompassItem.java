package com.lycoris.tectonic.content.compass;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.registry.ModDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public class RedBrassCompassItem extends Item {
    public static final int RED_BRASS = 0;

    public RedBrassCompassItem(Properties properties) {
        super(properties);
    }

    public int kind() {
        return RED_BRASS;
    }

    public int rangeChunks() {
        return TConfigs.server().compass.redBrassRange.get();
    }

    public boolean worksIn(ResourceLocation dimension) {
        return dimension.equals(Level.OVERWORLD.location());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isBound(stack) || super.isFoil(stack);
    }

    public static void bindTo(ItemStack stack, int chunkX, int chunkZ, String dimension, @Nullable Component name) {
        stack.set(ModDataComponents.COMPASS_TARGET.get(), ChunkPos.asLong(chunkX, chunkZ));
        stack.set(ModDataComponents.COMPASS_TARGET_DIM.get(), dimension);
        if (name == null) stack.remove(ModDataComponents.COMPASS_TARGET_NAME.get());
        else stack.set(ModDataComponents.COMPASS_TARGET_NAME.get(), name);
    }

    public static boolean isBound(ItemStack stack) {
        return stack.has(ModDataComponents.COMPASS_TARGET.get());
    }

    public static int getBoundChunkX(ItemStack stack) {
        Long packed = stack.get(ModDataComponents.COMPASS_TARGET.get());
        if (packed == null) return 0;
        return new ChunkPos(packed).x;
    }

    public static int getBoundChunkZ(ItemStack stack) {
        Long packed = stack.get(ModDataComponents.COMPASS_TARGET.get());
        if (packed == null) return 0;
        return new ChunkPos(packed).z;
    }

    @Nullable
    public static Component getBoundName(ItemStack stack) {
        return stack.get(ModDataComponents.COMPASS_TARGET_NAME.get());
    }

    public static String getBoundDimension(ItemStack stack) {
        String dim = stack.get(ModDataComponents.COMPASS_TARGET_DIM.get());
        return dim != null ? dim : "";
    }
}
