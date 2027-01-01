package com.lycoris.tectonic.content.head;

import com.lycoris.tectonic.content.head.DrillHeadItem.HeadType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class HeadItems {
    private static final Map<HeadSpec, DeferredItem<DrillHeadItem>> HEADS = new LinkedHashMap<>();

    public static void register(DeferredRegister.Items items) {
        List<HeadType> byTier = new ArrayList<>(List.of(HeadType.values()));
        byTier.sort(Comparator.comparing(type -> type.spec().tier()));
        for (HeadType type : byTier) {
            HEADS.put(type.spec(), items.register("head_" + type.spec().id(),
                    () -> new DrillHeadItem(properties(HeadStatTable.get(type.spec())), type)));
        }
    }

    private static Item.Properties properties(HeadStats stats) {
        Item.Properties properties = new Item.Properties().stacksTo(1);
        return stats.wears() ? properties.durability(stats.durability()) : properties;
    }

    public static DrillHeadItem head(HeadSpec spec) {
        return HEADS.get(spec).get();
    }

    public static List<DrillHeadItem> heads() {
        return HEADS.values().stream().map(DeferredItem::get).toList();
    }
}
