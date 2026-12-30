package com.lycoris.tectonic.content.ore.names;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.lycoris.tectonic.CreateTectonic;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class OreNamesLoader {
    private static final Gson GSON = new Gson();

    private static Map<String, OreNameEntry> entries = new LinkedHashMap<>();

    private static List<String> fallbackPrefixes    = new ArrayList<>();
    private static List<String> globalVeinSuffixes  = new ArrayList<>();
    private static List<String> globalRegionSuffixes = new ArrayList<>();

    private static Map<String, List<String>> biomeSuffixes = new LinkedHashMap<>();

    public static void load() {
        Path configDir = FMLPaths.CONFIGDIR.get().resolve("create_tectonic");
        Path file      = configDir.resolve("ore_names.json");

        if (!Files.exists(file)) {
            try {
                Files.createDirectories(configDir);
                Files.writeString(file, getDefaultJson());
                CreateTectonic.LOGGER.info("[Tectonic] Created default ore_names.json");
            } catch (IOException e) {
                CreateTectonic.LOGGER.error("[Tectonic] Failed to write ore_names.json: {}", e.getMessage());
            }
        }

        try (Reader reader = Files.newBufferedReader(file)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            parseRoot(root);
            CreateTectonic.LOGGER.info("[Tectonic] Loaded ore_names.json: {} ore entries, {} biome suffix entries",
                    entries.size(), biomeSuffixes.size());
        } catch (IOException e) {
            CreateTectonic.LOGGER.error("[Tectonic] Failed to read ore_names.json: {}", e.getMessage());
        }
    }

    private static void parseRoot(JsonObject root) {
        entries          = new LinkedHashMap<>();
        fallbackPrefixes = new ArrayList<>();
        globalVeinSuffixes   = new ArrayList<>();
        globalRegionSuffixes = new ArrayList<>();
        biomeSuffixes    = new LinkedHashMap<>();

        if (root.has("fallback_prefixes"))
            fallbackPrefixes = parseStringList(root.getAsJsonArray("fallback_prefixes"));

        if (root.has("global_vein_suffixes"))
            globalVeinSuffixes = parseStringList(root.getAsJsonArray("global_vein_suffixes"));

        if (root.has("global_region_suffixes"))
            globalRegionSuffixes = parseStringList(root.getAsJsonArray("global_region_suffixes"));

        if (root.has("biome_suffixes")) {
            JsonObject biomes = root.getAsJsonObject("biome_suffixes");
            for (Map.Entry<String, JsonElement> e : biomes.entrySet()) {
                biomeSuffixes.put(e.getKey(), parseStringList(e.getValue().getAsJsonArray()));
            }
        }

        if (root.has("ores")) {
            JsonArray ores = root.getAsJsonArray("ores");
            for (JsonElement el : ores) {
                JsonObject obj = el.getAsJsonObject();
                String item = obj.get("item").getAsString();

                List<String> prefixes      = obj.has("prefixes")       ? parseStringList(obj.getAsJsonArray("prefixes"))        : new ArrayList<>();
                List<String> veinSuf       = obj.has("vein_suffixes")  ? parseStringList(obj.getAsJsonArray("vein_suffixes"))   : new ArrayList<>();
                List<String> regionSuf     = obj.has("region_suffixes")? parseStringList(obj.getAsJsonArray("region_suffixes")) : new ArrayList<>();

                entries.put(item, new OreNameEntry(item, prefixes, veinSuf, regionSuf));
            }
        }
    }

    private static List<String> parseStringList(JsonArray arr) {
        List<String> list = new ArrayList<>();
        for (JsonElement el : arr) list.add(el.getAsString());
        return list;
    }

    public static List<String> getPrefixes(String itemId) {
        OreNameEntry entry = entries.get(itemId);
        if (entry != null && !entry.prefixes.isEmpty()) return entry.prefixes;
        return fallbackPrefixes.isEmpty()
                ? List.of("Lithic", "Igneous", "Metamorphic", "Sedimentary", "Plutonic")
                : fallbackPrefixes;
    }

    public static List<String> getVeinSuffixes(String itemId) {
        OreNameEntry entry = entries.get(itemId);
        if (entry != null && !entry.veinSuffixes.isEmpty()) return entry.veinSuffixes;
        if (!globalVeinSuffixes.isEmpty()) return globalVeinSuffixes;
        return List.of("Formation", "Seam", "Vein", "Deposit", "Intrusion", "Lode", "Pocket", "Stratum");
    }

    public static List<String> getRegionSuffixes(String itemId, String biomeId) {
        if (biomeId != null && !biomeId.isEmpty()) {
            List<String> biomeSuf = biomeSuffixes.get(biomeId);
            if (biomeSuf != null && !biomeSuf.isEmpty()) return biomeSuf;
        }

        OreNameEntry entry = entries.get(itemId);
        if (entry != null && !entry.regionSuffixes.isEmpty()) return entry.regionSuffixes;

        if (!globalRegionSuffixes.isEmpty()) return globalRegionSuffixes;

        return getVeinSuffixes(itemId);
    }

    private static String getDefaultJson() {
        return """
                {
                  "fallback_prefixes": [
                    "Lithic", "Igneous", "Metamorphic", "Sedimentary", "Plutonic"
                  ],

                  "global_vein_suffixes": [
                    "Formation", "Seam", "Vein", "Deposit", "Intrusion", "Lode", "Pocket", "Stratum"
                  ],

                  "global_region_suffixes": [
                    "Basin", "Highlands", "Reach", "Expanse", "Territory",
                    "Frontier", "Borderlands", "Province", "Shelf", "Corridor",
                    "Flats", "Marches"
                  ],

                  "biome_suffixes": {
                    "minecraft:plains":            ["Plains", "Flats", "Reach", "Corridor"],
                    "minecraft:sunflower_plains":  ["Flats", "Meadow", "Reach"],
                    "minecraft:forest":            ["Woodlands", "Thicket", "Grove", "Canopy"],
                    "minecraft:flower_forest":     ["Glade", "Grove", "Bloom"],
                    "minecraft:birch_forest":      ["Woodlands", "Pale Grove", "Thicket"],
                    "minecraft:dark_forest":       ["Hollows", "Gloom", "Umbral Reach"],
                    "minecraft:jungle":            ["Canopy", "Undergrowth", "Thicket", "Wilds"],
                    "minecraft:bamboo_jungle":     ["Groves", "Canopy", "Wilds"],
                    "minecraft:taiga":             ["Boreal Reach", "Pines", "Frost Shelf"],
                    "minecraft:snowy_taiga":       ["Frost Shelf", "Snowfield", "Tundra"],
                    "minecraft:old_growth_pine_taiga":   ["Old Pines", "Boreal Reach"],
                    "minecraft:old_growth_spruce_taiga": ["Spruce Hollows", "Deep Pines"],
                    "minecraft:snowy_plains":      ["Snowfield", "Tundra", "Frost Flats"],
                    "minecraft:ice_spikes":        ["Spires", "Frost Basin", "Glacier Reach"],
                    "minecraft:desert":            ["Dunes", "Expanse", "Flats", "Wastes"],
                    "minecraft:badlands":          ["Badlands", "Mesa", "Canyon Reach"],
                    "minecraft:eroded_badlands":   ["Eroded Mesa", "Canyon Shelf"],
                    "minecraft:wooded_badlands":   ["Painted Highlands", "Mesa Woodlands"],
                    "minecraft:savanna":           ["Savanna Reach", "Plateau", "Expanse"],
                    "minecraft:savanna_plateau":   ["Plateau", "Highlands", "Overlook"],
                    "minecraft:windswept_savanna": ["Windswept Reach", "Plateau"],
                    "minecraft:swamp":             ["Boglands", "Marshes", "Fens"],
                    "minecraft:mangrove_swamp":    ["Mangrove Shelf", "Tidal Marshes"],
                    "minecraft:beach":             ["Shoreline", "Coastal Shelf", "Tidewash"],
                    "minecraft:snowy_beach":       ["Frost Shore", "Iceflow Shelf"],
                    "minecraft:stony_shore":       ["Rocky Shelf", "Breakwater"],
                    "minecraft:ocean":             ["Abyssal Shelf", "Ocean Basin", "Seabed"],
                    "minecraft:deep_ocean":        ["Deep Basin", "Abyssal Reach"],
                    "minecraft:cold_ocean":        ["Cold Shelf", "Northern Basin"],
                    "minecraft:deep_cold_ocean":   ["Deep Cold Basin", "Polar Shelf"],
                    "minecraft:frozen_ocean":      ["Polar Basin", "Ice Shelf"],
                    "minecraft:deep_frozen_ocean": ["Deep Polar Basin", "Glacial Shelf"],
                    "minecraft:lukewarm_ocean":    ["Warm Shelf", "Coastal Basin"],
                    "minecraft:deep_lukewarm_ocean":["Warm Deep Basin", "Coral Shelf"],
                    "minecraft:warm_ocean":        ["Coral Shelf", "Tropical Basin"],
                    "minecraft:river":             ["River Valley", "Corridor", "Basin"],
                    "minecraft:frozen_river":      ["Frost Corridor", "Ice Basin"],
                    "minecraft:mushroom_fields":   ["Mycelial Basin", "Spore Flats"],
                    "minecraft:meadow":            ["Meadow", "Upland Reach", "Greens"],
                    "minecraft:cherry_grove":      ["Cherry Basin", "Blossom Reach"],
                    "minecraft:grove":             ["Alpine Grove", "Frost Meadow"],
                    "minecraft:snowy_slopes":      ["Snowfield", "Alpine Shelf", "Frost Highlands"],
                    "minecraft:frozen_peaks":      ["Glacial Peaks", "Frost Spires"],
                    "minecraft:jagged_peaks":      ["Jagged Reach", "Craglands"],
                    "minecraft:stony_peaks":       ["Stony Highlands", "Rocky Reach"],
                    "minecraft:windswept_hills":   ["Windswept Highlands", "Gale Reach"],
                    "minecraft:windswept_gravelly_hills": ["Gravelly Highlands", "Scree Shelf"],
                    "minecraft:windswept_forest":  ["Windswept Woodlands", "Gale Canopy"],
                    "minecraft:sparse_jungle":     ["Fringe Wilds", "Open Canopy"],
                    "minecraft:dripstone_caves":   ["Dripstone Basin", "Karst Hollows"],
                    "minecraft:lush_caves":        ["Lush Hollows", "Root Shelf"],
                    "minecraft:deep_dark":         ["Deep Hollows", "Abyssal Dark", "Void Basin"],
                    "minecraft:nether_wastes":     ["Wastes", "Infernal Reach", "Scorch Basin"],
                    "minecraft:soul_sand_valley":  ["Soul Basin", "Ash Flats", "Infernal Shelf"],
                    "minecraft:crimson_forest":    ["Crimson Canopy", "Infernal Thicket"],
                    "minecraft:warped_forest":     ["Warped Reach", "Twisted Canopy"],
                    "minecraft:basalt_deltas":     ["Basalt Shelf", "Pyroclastic Basin"],
                    "minecraft:the_end":           ["Void Shelf", "End Basin", "Outer Reach"],
                    "minecraft:end_highlands":     ["End Highlands", "Chorus Reach"],
                    "minecraft:end_midlands":      ["End Midlands", "Ether Shelf"],
                    "minecraft:small_end_islands": ["Void Isles", "Outer Basin"],
                    "minecraft:end_barrens":       ["End Barrens", "Void Flats"]
                  },

                  "ores": [
                    {
                      "item": "minecraft:raw_iron",
                      "prefixes": ["Ferreous", "Sideritic", "Ferruginous", "Sidereal", "Martitic"],
                      "vein_suffixes": [],
                      "region_suffixes": []
                    },
                    {
                      "item": "minecraft:raw_copper",
                      "prefixes": ["Cuprite", "Chalcopyrite", "Cupriferous", "Malachitic", "Tenorite"],
                      "vein_suffixes": [],
                      "region_suffixes": []
                    },
                    {
                      "item": "create:raw_zinc",
                      "prefixes": ["Zincian", "Sphaleritic", "Calamine", "Smithsonite", "Galvanic"],
                      "vein_suffixes": [],
                      "region_suffixes": []
                    },
                    {
                      "item": "minecraft:raw_gold",
                      "prefixes": ["Auriferous", "Auric", "Aurite", "Electrum", "Telluric"],
                      "vein_suffixes": [],
                      "region_suffixes": []
                    },
                    {
                      "item": "minecraft:lapis_lazuli",
                      "prefixes": ["Lazurite", "Cerulean", "Azurite", "Hauynite", "Sodalitic"],
                      "vein_suffixes": [],
                      "region_suffixes": []
                    },
                    {
                      "item": "minecraft:redstone",
                      "prefixes": ["Lithic", "Ferroflux", "Pyritic", "Cinnabaric", "Voltaic"],
                      "vein_suffixes": [],
                      "region_suffixes": []
                    },
                    {
                      "item": "minecraft:diamond",
                      "prefixes": ["Adamantine", "Carboniferous", "Crystalline", "Allotropic", "Graphenic"],
                      "vein_suffixes": [],
                      "region_suffixes": []
                    },
                    {
                      "item": "minecraft:emerald",
                      "prefixes": ["Berylline", "Viridian", "Prasine", "Smaragdine", "Chromiferous"],
                      "vein_suffixes": [],
                      "region_suffixes": []
                    },
                    {
                      "item": "minecraft:quartz",
                      "prefixes": ["Quartziferous", "Silicic", "Rhyolitic", "Felsic", "Vitreous"],
                      "vein_suffixes": [],
                      "region_suffixes": []
                    },
                    {
                      "item": "minecraft:gold_nugget",
                      "prefixes": ["Disseminated", "Peppered", "Specular", "Interstitial"],
                      "vein_suffixes": [],
                      "region_suffixes": []
                    },
                    {
                      "item": "minecraft:ancient_debris",
                      "prefixes": ["Necrotic", "Abyssal", "Infernal", "Scoriaceous", "Pyroclastic"],
                      "vein_suffixes": [],
                      "region_suffixes": []
                    },
                    {
                      "item": "create_tectonic:phosphor",
                      "prefixes": ["Phosphoric", "Luminescent", "Glow", "Radiant", "Lucent"],
                      "vein_suffixes": [],
                      "region_suffixes": []
                    }
                  ]
                }
                """;
    }
}