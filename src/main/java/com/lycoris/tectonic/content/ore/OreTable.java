package com.lycoris.tectonic.content.ore;

import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class OreTable {
    public static final OreTable EMPTY = new OreTable(List.of());

    private static volatile OreTable server = EMPTY;

    private final List<OreDefinition> all;
    private final Map<ResourceLocation, List<OreDefinition>> byDimension;
    private final Map<ResourceLocation, OreDefinition> byId;

    public OreTable(List<OreDefinition> all) {
        Map<ResourceLocation, List<OreDefinition>> dimensions = new HashMap<>();
        Map<ResourceLocation, OreDefinition> ids = new HashMap<>();
        for (OreDefinition def : all) {
            for (ResourceLocation dimension : def.dimensions()) {
                dimensions.computeIfAbsent(dimension, key -> new ArrayList<>()).add(def);
            }
            ids.putIfAbsent(def.id(), def);
        }
        Map<ResourceLocation, List<OreDefinition>> frozen = new HashMap<>();
        dimensions.forEach((dimension, list) -> frozen.put(dimension, List.copyOf(list)));
        this.all = List.copyOf(all);
        this.byDimension = Map.copyOf(frozen);
        this.byId = Map.copyOf(ids);
    }

    public List<OreDefinition> all() {
        return all;
    }

    public List<OreDefinition> forDimension(ResourceLocation dim) {
        return byDimension.getOrDefault(dim, List.of());
    }

    public OreDefinition get(String id) {
        if (id == null) return null;
        ResourceLocation loc = ResourceLocation.tryParse(id);
        return loc == null ? null : byId.get(loc);
    }

    public OreDefinition byItem(String id) {
        OreDefinition def = get(id);
        return def != null && def.isItem() ? def : null;
    }

    public boolean isEmpty() {
        return all.isEmpty();
    }

    public static OreTable server() {
        return server;
    }

    public static void setServer(OreTable table) {
        server = table;
    }
}
