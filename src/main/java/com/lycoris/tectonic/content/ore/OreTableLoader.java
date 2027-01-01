package com.lycoris.tectonic.content.ore;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.DynamicOps;
import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.head.HeadTier;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import net.neoforged.neoforge.common.conditions.ICondition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class OreTableLoader extends SimpleJsonResourceReloadListener {
    public static final String FOLDER = "tectonic_ores";

    public static final List<String> CONDITION_KEYS = List.of(ConditionalOps.DEFAULT_CONDITIONS_KEY, "conditions");

    private static final Gson GSON = new Gson();
    private static final int MAX_CLUSTER_SIZE = 64;
    private static final List<String> TAG_NAMESPACES = List.of("minecraft", "create");
    private static final Set<String> ORE_KEYS = Set.of("enabled", "conditions", ConditionalOps.DEFAULT_CONDITIONS_KEY,
            "item", "fluid", "mb_per_operation", "spawn_weight", "cluster_size", "min_reserve", "max_reserve",
            "depletion_rate", "required_head", "dimensions", "biome_bonuses", "biome_blacklist", "junk_drops",
            "name_prefixes", "infinite",
            "regrowth_percent", "regrowth_days",
            "count", "components", "weight", "alternatives");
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
        Map<ResourceLocation, String> skipped = new TreeMap<>();

        for (Map.Entry<ResourceLocation, JsonElement> entry : objects.entrySet()) {
            ResourceLocation id = entry.getKey();
            JsonElement element = entry.getValue();

            if (!element.isJsonObject()) {
                CreateTectonic.LOGGER.warn("[Tectonic] Skipping non-object ore entry: {}", id);
                skipped.put(id, "not a JSON object");
                continue;
            }

            JsonObject obj = element.getAsJsonObject();

            try {
                if (obj.has("enabled") && !obj.get("enabled").getAsBoolean()) {
                    CreateTectonic.LOGGER.debug("[Tectonic] Skipping {} (disabled)", id);
                    skipped.put(id, "disabled");
                    continue;
                }
                if (!conditionsMet(obj)) {
                    CreateTectonic.LOGGER.debug("[Tectonic] Skipping {} (conditions not met)", id);
                    skipped.put(id, "conditions not met");
                    continue;
                }

                OreDefinition parsed = parse(obj, id, getContext(), makeConditionalOps());

                list.add(parsed);
                CreateTectonic.LOGGER.debug("[Tectonic] Loaded ore entry: {}", parsed);
            } catch (Exception e) {
                CreateTectonic.LOGGER.error("[Tectonic] Skipping ore entry {}: {}", id, e.getMessage());
                skipped.put(id, String.valueOf(e.getMessage()));
            }
        }

        OreTable table = new OreTable(list, skipped);
        OreTable.setServer(table);

        long fluidCount = table.all().stream().filter(OreDefinition::isFluid).count();
        long itemCount  = table.all().stream().filter(OreDefinition::isItem).count();
        CreateTectonic.LOGGER.info("[Tectonic] Loaded {} ore entries ({} item, {} fluid)",
                table.all().size(), itemCount, fluidCount);
    }

    public static OreDefinition parse(JsonObject obj, ResourceLocation fileId, ICondition.IContext context,
                                      DynamicOps<JsonElement> ops) {
        boolean hasItem  = obj.has("item");
        boolean hasFluid = obj.has("fluid");

        if (hasItem == hasFluid) throw new JsonParseException("needs exactly one of 'item' and 'fluid'");
        for (String key : obj.keySet()) {
            if (!ORE_KEYS.contains(key))
                CreateTectonic.LOGGER.warn("[Tectonic] Ore entry {} has unknown key '{}'", fileId, key);
        }

        OreOutput output = hasFluid
                ? new OreOutput.Fluid(registered(obj.get("fluid").getAsString(), BuiltInRegistries.FLUID),
                        atLeast(obj, "mb_per_operation", 250, 1))
                : itemOutput(obj, alternatives(obj, context, ops), context, ops);

        int spawnWeight    = atLeast(obj, "spawn_weight", 10, 0);
        int clusterSize    = atLeast(obj, "cluster_size", 5, 1);
        int minReserve     = atLeast(obj, "min_reserve", 100, 0);
        int maxReserve     = atLeast(obj, "max_reserve", 500, 0);
        int depletionRate  = atLeast(obj, "depletion_rate", 1, 1);
        if (clusterSize > MAX_CLUSTER_SIZE) throw new JsonParseException("'cluster_size' is above " + MAX_CLUSTER_SIZE);
        HeadTier requiredHead = tier(getString(obj, "required_head", "iron"));

        List<ResourceLocation> dimensions = new ArrayList<>();
        if (obj.has("dimensions")) {
            for (JsonElement d : obj.getAsJsonArray("dimensions")) {
                String dimName = d.getAsString();
                ResourceLocation dimId = ResourceLocation.tryParse(dimName);
                if (dimId == null) throw new JsonParseException("invalid dimension '" + dimName + "'");
                dimensions.add(dimId);
            }
        }
        if (dimensions.isEmpty()) throw new JsonParseException("no dimensions");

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

        List<OreDefinition.JunkDrop> junkDrops = null;
        if (obj.has("junk_drops")) {
            junkDrops = new ArrayList<>();
            for (JsonElement j : obj.getAsJsonArray("junk_drops")) {
                JsonObject jo = j.getAsJsonObject();
                String jItem  = junkItem(jo.get("item").getAsString());
                int weight    = atLeast(jo, "weight", 10, 0);
                junkDrops.add(new OreDefinition.JunkDrop(jItem, weight));
            }
        }

        List<String> namePrefixes = new ArrayList<>();
        if (obj.has("name_prefixes")) {
            for (JsonElement n : obj.getAsJsonArray("name_prefixes")) namePrefixes.add(n.getAsString());
        }

        return new OreDefinition(fileId, output, spawnWeight, clusterSize,
                minReserve, maxReserve, depletionRate,
                requiredHead, dimensions, bonuses, blacklist, junkDrops, namePrefixes,
                GsonHelper.getAsBoolean(obj, "infinite", false),
                obj.has("regrowth_percent") ? atLeast(obj, "regrowth_percent", 0, 0) : -1,
                obj.has("regrowth_days") ? atLeast(obj, "regrowth_days", 1, 1) : -1);
    }

    private static List<OreOutput.Item> alternatives(JsonObject obj, ICondition.IContext context,
                                                     DynamicOps<JsonElement> ops) {
        List<OreOutput.Item> others = new ArrayList<>();
        if (obj.has("alternatives")) {
            for (JsonElement other : obj.getAsJsonArray("alternatives")) {
                others.add(itemOutput(other.getAsJsonObject(), List.of(), context, ops));
            }
        }
        return others;
    }

    private static OreOutput.Item itemOutput(JsonObject obj, List<OreOutput.Item> alternatives,
                                             ICondition.IContext context, DynamicOps<JsonElement> ops) {
        DataComponentPatch components = obj.has("components")
                ? DataComponentPatch.CODEC.parse(ops, obj.get("components")).getOrThrow(JsonParseException::new)
                : DataComponentPatch.EMPTY;
        int count = atLeast(obj, "count", 1, 1);
        if (count > Item.ABSOLUTE_MAX_STACK_SIZE) throw new JsonParseException("'count' is above " + Item.ABSOLUTE_MAX_STACK_SIZE);
        return new OreOutput.Item(item(obj.get("item").getAsString(), context), count, components,
                atLeast(obj, "weight", 1, 0), alternatives);
    }

    private static ResourceLocation item(String name, ICondition.IContext context) {
        if (!name.startsWith("#")) return registered(name, BuiltInRegistries.ITEM);
        ResourceLocation tag = ResourceLocation.tryParse(name.substring(1));
        if (tag == null) throw new JsonParseException("invalid tag '" + name + "'");
        return context.getTag(TagKey.create(Registries.ITEM, tag)).stream()
                .map(holder -> BuiltInRegistries.ITEM.getKey(holder.value()))
                .min(Comparator.comparingInt(OreTableLoader::tagRank).thenComparing(Comparator.naturalOrder()))
                .orElseThrow(() -> new JsonParseException("empty item tag '" + name + "'"));
    }

    private static int tagRank(ResourceLocation id) {
        int rank = TAG_NAMESPACES.indexOf(id.getNamespace());
        return rank < 0 ? TAG_NAMESPACES.size() : rank;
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

    private static ResourceLocation registered(String name, Registry<?> registry) {
        ResourceLocation id = ResourceLocation.tryParse(name);
        if (id == null || !registry.containsKey(id))
            throw new JsonParseException("unknown " + registry.key().location().getPath() + " '" + name + "'");
        return id;
    }

    private static String junkItem(String name) {
        if (!name.startsWith("#")) return registered(name, BuiltInRegistries.ITEM).toString();
        if (ResourceLocation.tryParse(name.substring(1)) == null)
            throw new JsonParseException("invalid tag '" + name + "'");
        return name;
    }

    private static HeadTier tier(String name) {
        for (HeadTier tier : HeadTier.values()) {
            if (tier.getSerializedName().equalsIgnoreCase(name)) return tier;
        }
        throw new JsonParseException("unknown head tier '" + name + "'");
    }

    private static int atLeast(JsonObject obj, String key, int def, int min) {
        int value = getInt(obj, key, def);
        if (value < min) throw new JsonParseException("'" + key + "' is below " + min);
        return value;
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
