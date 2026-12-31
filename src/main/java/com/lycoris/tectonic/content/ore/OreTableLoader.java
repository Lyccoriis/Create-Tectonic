package com.lycoris.tectonic.content.ore;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.head.HeadTier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import net.neoforged.neoforge.common.conditions.ICondition;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class OreTableLoader extends SimpleJsonResourceReloadListener {
    public static final String FOLDER = "tectonic_ores";

    public static final List<String> CONDITION_KEYS = List.of(ConditionalOps.DEFAULT_CONDITIONS_KEY, "conditions");

    private static final Gson GSON = new Gson();
    private static final Set<String> BONUS_KEYS =
            Set.of("tag", "biome", "rarity", "size", "reserve", "dominance", "multiplier");

    public OreTableLoader() {
        super(GSON, FOLDER);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects,
                         ResourceManager manager,
                         ProfilerFiller profiler) {
        List<OreDefinition> list = new ArrayList<>();

        for (Map.Entry<ResourceLocation, JsonElement> entry : objects.entrySet()) {
            ResourceLocation id = entry.getKey();
            JsonElement element = entry.getValue();

            if (!element.isJsonObject()) {
                CreateTectonic.LOGGER.warn("[Tectonic] Skipping non-object ore entry: {}", id);
                continue;
            }

            JsonObject obj = element.getAsJsonObject();

            try {
                if (obj.has("enabled") && !obj.get("enabled").getAsBoolean()) {
                    CreateTectonic.LOGGER.debug("[Tectonic] Skipping {} (disabled)", id);
                    continue;
                }
                if (!conditionsMet(obj)) {
                    CreateTectonic.LOGGER.debug("[Tectonic] Skipping {} (conditions not met)", id);
                    continue;
                }

                OreDefinition parsed = parse(obj, id);
                if (parsed == null) continue;

                list.add(parsed);
                CreateTectonic.LOGGER.debug("[Tectonic] Loaded ore entry: {}", parsed);
            } catch (Exception e) {
                CreateTectonic.LOGGER.error("[Tectonic] Failed to parse ore entry {}: {}",
                        id, e.getMessage());
            }
        }

        OreTable table = new OreTable(list);
        OreTable.setServer(table);

        long fluidCount = table.all().stream().filter(OreDefinition::isFluid).count();
        long itemCount  = table.all().stream().filter(OreDefinition::isItem).count();
        CreateTectonic.LOGGER.info("[Tectonic] Loaded {} ore entries ({} item, {} fluid)",
                table.all().size(), itemCount, fluidCount);
    }

    public static OreDefinition parse(JsonObject obj, ResourceLocation fileId) {
        boolean hasItem  = obj.has("item");
        boolean hasFluid = obj.has("fluid");

        if (!hasItem && !hasFluid) {
            CreateTectonic.LOGGER.warn("[Tectonic] Ore entry {} missing both 'item' and 'fluid' fields, skipping", fileId);
            return null;
        }

        if (hasItem && hasFluid) {
            CreateTectonic.LOGGER.warn("[Tectonic] Ore entry {} has both 'item' and 'fluid' fields, preferring 'fluid'", fileId);
        }

        OreOutput output;
        if (hasFluid) {
            String fluidName = obj.get("fluid").getAsString();
            ResourceLocation fluidId = ResourceLocation.tryParse(fluidName);
            if (fluidId == null) {
                CreateTectonic.LOGGER.warn("[Tectonic] Ore entry {} has invalid fluid id '{}', skipping", fileId, fluidName);
                return null;
            }
            output = new OreOutput.Fluid(fluidId, getInt(obj, "mb_per_operation", 250));
        } else {
            String itemName = obj.get("item").getAsString();
            ResourceLocation itemId = ResourceLocation.tryParse(itemName);
            if (itemId == null) {
                CreateTectonic.LOGGER.warn("[Tectonic] Ore entry {} has invalid item id '{}', skipping", fileId, itemName);
                return null;
            }
            output = new OreOutput.Item(itemId);
        }

        int spawnWeight    = getInt(obj, "spawn_weight", 10);
        int clusterSize    = getInt(obj, "cluster_size", 5);
        int minReserve     = getInt(obj, "min_reserve", 100);
        int maxReserve     = getInt(obj, "max_reserve", 500);
        int depletionRate  = getInt(obj, "depletion_rate", 1);
        HeadTier requiredHead = HeadTier.lenient(getString(obj, "required_head", "iron"));

        List<ResourceLocation> dimensions = new ArrayList<>();
        if (obj.has("dimensions")) {
            for (JsonElement d : obj.getAsJsonArray("dimensions")) {
                String dimName = d.getAsString();
                ResourceLocation dimId = ResourceLocation.tryParse(dimName);
                if (dimId == null) {
                    CreateTectonic.LOGGER.warn("[Tectonic] Ore entry {} has invalid dimension '{}', skipping", fileId, dimName);
                    return null;
                }
                dimensions.add(dimId);
            }
        }
        if (dimensions.isEmpty()) {
            CreateTectonic.LOGGER.warn("[Tectonic] Ore entry {} has no dimensions, skipping", fileId);
            return null;
        }

        List<OreDefinition.BiomeBonus> bonuses = new ArrayList<>();
        if (obj.has("biome_bonuses")) {
            for (JsonElement b : obj.getAsJsonArray("biome_bonuses")) {
                OreDefinition.BiomeBonus bonus = parseBonus(b.getAsJsonObject(), fileId);
                if (bonus != null) bonuses.add(bonus);
            }
        }

        List<OreDefinition.BiomeFilter> blacklist = new ArrayList<>();
        if (obj.has("biome_blacklist")) {
            for (JsonElement b : obj.getAsJsonArray("biome_blacklist")) {
                JsonObject bo = b.getAsJsonObject();
                String tag   = bo.has("tag")   ? bo.get("tag").getAsString()   : null;
                String biome = bo.has("biome") ? bo.get("biome").getAsString() : null;
                if (tag != null || biome != null)
                    blacklist.add(new OreDefinition.BiomeFilter(tag, biome));
            }
        }

        List<OreDefinition.JunkDrop> junkDrops = new ArrayList<>();
        if (obj.has("junk_drops")) {
            for (JsonElement j : obj.getAsJsonArray("junk_drops")) {
                JsonObject jo = j.getAsJsonObject();
                String jItem  = jo.get("item").getAsString();
                int weight    = getInt(jo, "weight", 10);
                junkDrops.add(new OreDefinition.JunkDrop(jItem, weight));
            }
        }

        List<String> namePrefixes = new ArrayList<>();
        if (obj.has("name_prefixes")) {
            for (JsonElement n : obj.getAsJsonArray("name_prefixes")) namePrefixes.add(n.getAsString());
        }

        return new OreDefinition(output, spawnWeight, clusterSize,
                minReserve, maxReserve, depletionRate,
                requiredHead, dimensions, bonuses, blacklist, junkDrops, namePrefixes);
    }

    private static OreDefinition.BiomeBonus parseBonus(JsonObject bo, ResourceLocation fileId) {
        for (String key : bo.keySet()) {
            if (!BONUS_KEYS.contains(key))
                CreateTectonic.LOGGER.warn("[Tectonic] Ore entry {} has unknown key '{}' in a biome bonus", fileId, key);
        }
        String tag    = bo.has("tag")   ? bo.get("tag").getAsString()   : null;
        String biome  = bo.has("biome") ? bo.get("biome").getAsString() : null;
        if (tag == null && biome == null) {
            CreateTectonic.LOGGER.warn("[Tectonic] Ore entry {} has a biome bonus with no tag or biome, skipping it", fileId);
            return null;
        }
        String dominanceKey = bo.has("dominance") ? "dominance" : "multiplier";
        float rarity    = getFloat(bo, "rarity", 1f);
        float size      = getFloat(bo, "size", 1f);
        float reserve   = getFloat(bo, "reserve", 1f);
        float dominance = getFloat(bo, dominanceKey, 1f);
        if (rarity < 0f || size < 0f || reserve < 0f || dominance < 0f) {
            CreateTectonic.LOGGER.warn("[Tectonic] Ore entry {} has a negative value in the biome bonus for '{}', skipping it",
                    fileId, tag != null ? tag : biome);
            return null;
        }
        return new OreDefinition.BiomeBonus(tag, biome, rarity, size, reserve, dominance);
    }

    private boolean conditionsMet(JsonObject obj) {
        ConditionalOps<JsonElement> ops = makeConditionalOps();
        for (String key : CONDITION_KEYS) {
            if (!obj.has(key)) continue;
            List<ICondition> conditions = ICondition.LIST_CODEC.parse(ops, obj.get(key)).getOrThrow(JsonParseException::new);
            if (!conditions.stream().allMatch(condition -> condition.test(getContext()))) return false;
        }
        return true;
    }

    private static int getInt(JsonObject obj, String key, int def) {
        return obj.has(key) ? obj.get(key).getAsInt() : def;
    }

    private static float getFloat(JsonObject obj, String key, float def) {
        return obj.has(key) ? obj.get(key).getAsFloat() : def;
    }

    private static String getString(JsonObject obj, String key, String def) {
        return obj.has(key) ? obj.get(key).getAsString() : def;
    }
}
