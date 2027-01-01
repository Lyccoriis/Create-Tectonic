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

    public static final TagKey<Item> REPAIRS_IRON_HEADS = headRepair("iron");
    public static final TagKey<Item> REPAIRS_BRASS_HEADS = headRepair("brass");
    public static final TagKey<Item> REPAIRS_DIAMOND_HEADS = headRepair("diamond");
    public static final TagKey<Item> REPAIRS_NETHERITE_HEADS = headRepair("netherite");

    private static TagKey<Item> headRepair(String tier) {
        return TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "repairs_" + tier + "_heads"));
    }
}
