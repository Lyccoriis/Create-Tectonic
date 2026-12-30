package com.lycoris.tectonic.registry;

import com.lycoris.tectonic.CreateTectonic;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public class ModTags {
    public static final TagKey<Block> PROSPECTABLE = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "prospectable"));

    public static final TagKey<Block> SINGLE_DROP_BLOCKS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "single_drop_ores"));

    public static final TagKey<Item> SINGLE_DROP_ITEMS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "single_drop_ores"));
}
