package com.lycoris.tectonic.client.jei;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.head.HeadBranch;
import com.lycoris.tectonic.content.head.HeadItems;
import com.lycoris.tectonic.content.head.HeadSpec;
import com.lycoris.tectonic.content.head.HeadTier;
import com.lycoris.tectonic.content.ore.ClientOreTable;
import com.lycoris.tectonic.content.ore.OreDefinition;
import com.lycoris.tectonic.content.ore.OreOutput;
import com.lycoris.tectonic.content.ore.OreTableLoader;
import com.lycoris.tectonic.content.ore.gen.FluidBucketResolver;
import com.lycoris.tectonic.foundation.TextUtil;
import com.lycoris.tectonic.registry.ModBlocks;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.lycoris.tectonic.registry.ModItems;
import com.mojang.serialization.JsonOps;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Map;
import net.neoforged.neoforge.common.conditions.ICondition;

@JeiPlugin
public class TectonicJEIPlugin implements IModPlugin {
    private static final ResourceLocation PLUGIN_ID =
            ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "jei_plugin");

    public static final RecipeType<OreDefinition> VEIN_RECIPE_TYPE =
            RecipeType.create(CreateTectonic.MOD_ID, "reserve_veins", OreDefinition.class);

    private static List<OreDefinition> clientFallbackEntries;
    private static List<OreDefinition> shownVeins = List.of();
    private static List<OreDefinition> hiddenVeins = new ArrayList<>();
    private static List<ItemStack> shownReserves = List.of();
    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_ID;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ModItems.RESERVE_ITEM.get(), new ISubtypeInterpreter<ItemStack>() {
            @Override
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return stack.get(ModDataComponents.RESERVE_TARGET.get());
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                ResourceLocation target = stack.get(ModDataComponents.RESERVE_TARGET.get());
                return target != null ? target.toString() : "";
            }
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new VeinRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        shownVeins = getAvailableEntries();
        CreateTectonic.LOGGER.info("[Tectonic] JEI: Registering {} vein recipes", shownVeins.size());
        registration.addRecipes(VEIN_RECIPE_TYPE, shownVeins);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(
                new ItemStack(ModItems.TECTONIC_COMPENDIUM.get()), VEIN_RECIPE_TYPE);
        registration.addRecipeCatalyst(
                new ItemStack(ModBlocks.PORTABLE_DRILL_ITEM.get()), VEIN_RECIPE_TYPE);
        registration.addRecipeCatalyst(
                new ItemStack(ModBlocks.ORE_DRILL_ITEM.get()), VEIN_RECIPE_TYPE);
        registration.addRecipeCatalyst(
                new ItemStack(ModBlocks.FRACKING_DRILL_ITEM.get()), VEIN_RECIPE_TYPE);
    }

    @Override
    public void registerExtraIngredients(IExtraIngredientRegistration registration) {
        shownReserves = reserveStacks(getAvailableEntries());
        CreateTectonic.LOGGER.info("[Tectonic] JEI: Registering {} reserve items", shownReserves.size());
        registration.addExtraItemStacks(shownReserves);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        hiddenVeins = new ArrayList<>();
    }

    public static void refresh() {
        if (runtime == null) return;
        List<OreDefinition> veins = getAvailableEntries();
        if (veins.equals(shownVeins)) return;

        List<ItemStack> reserves = reserveStacks(veins);
        IIngredientManager ingredients = runtime.getIngredientManager();
        ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, shownReserves);
        ingredients.addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, reserves);
        shownReserves = reserves;

        IRecipeManager recipes = runtime.getRecipeManager();
        List<OreDefinition> gone = shownVeins.stream().filter(v -> !veins.contains(v)).toList();
        List<OreDefinition> returning = veins.stream().filter(hiddenVeins::contains).toList();
        List<OreDefinition> fresh = veins.stream()
                .filter(v -> !shownVeins.contains(v) && !hiddenVeins.contains(v)).toList();
        recipes.hideRecipes(VEIN_RECIPE_TYPE, gone);
        recipes.unhideRecipes(VEIN_RECIPE_TYPE, returning);
        recipes.addRecipes(VEIN_RECIPE_TYPE, fresh);
        hiddenVeins.addAll(gone);
        hiddenVeins.removeAll(returning);
        shownVeins = veins;
    }

    private static ItemStack reserveStack(OreDefinition entry) {
        ItemStack target = FluidBucketResolver.getDisplayStack(entry);
        if (target.isEmpty()) return ItemStack.EMPTY;
        ItemStack reserve = new ItemStack(ModItems.RESERVE_ITEM.get());
        reserve.set(ModDataComponents.RESERVE_TARGET.get(), BuiltInRegistries.ITEM.getKey(target.getItem()));
        return reserve;
    }

    private static List<ItemStack> reserveStacks(List<OreDefinition> entries) {
        return entries.stream().map(TectonicJEIPlugin::reserveStack).filter(s -> !s.isEmpty()).toList();
    }

    private static List<OreDefinition> getAvailableEntries() {
        List<OreDefinition> live = ClientOreTable.get().all();
        if (!live.isEmpty()) return live;

        if (clientFallbackEntries == null) {
            clientFallbackEntries = scanJarEntries();
        }
        return clientFallbackEntries;
    }

    private static List<OreDefinition> scanJarEntries() {
        List<OreDefinition> entries = new ArrayList<>();
        Gson gson = new Gson();

        try {
            var resourceManager = Minecraft.getInstance().getResourceManager();
            Map<ResourceLocation, Resource> resources =
                    resourceManager.listResources("tectonic_ores",
                            rl -> rl.getPath().endsWith(".json"));

            for (Map.Entry<ResourceLocation, Resource> resEntry : resources.entrySet()) {
                ResourceLocation id = resEntry.getKey();
                if (!id.getNamespace().equals(CreateTectonic.MOD_ID)) continue;

                try (var reader = new InputStreamReader(
                        resEntry.getValue().open(), StandardCharsets.UTF_8)) {
                    JsonObject obj = gson.fromJson(reader, JsonObject.class);
                    if (obj == null || (!obj.has("item") && !obj.has("fluid"))) continue;
                    if (OreTableLoader.CONDITION_KEYS.stream().anyMatch(obj::has)) continue;

                    OreDefinition parsed = OreTableLoader.parse(obj, id, ICondition.IContext.EMPTY, JsonOps.INSTANCE);
                    if (parsed != null) entries.add(parsed);
                } catch (Exception e) {
                    CreateTectonic.LOGGER.debug("[Tectonic] JEI fallback: skipping {}: {}",
                            id, e.getMessage());
                }
            }
        } catch (Exception e) {
            CreateTectonic.LOGGER.warn("[Tectonic] JEI fallback scan failed: {}", e.getMessage());
        }

        CreateTectonic.LOGGER.info("[Tectonic] JEI: Scanned {} fallback entries from mod JAR",
                entries.size());
        return entries;
    }

    private static class VeinRecipeCategory implements IRecipeCategory<OreDefinition> {
        private static final ResourceLocation OVERWORLD = ResourceLocation.withDefaultNamespace("overworld");
        private static final ResourceLocation NETHER = ResourceLocation.withDefaultNamespace("the_nether");
        private static final int WIDTH  = 160;
        private static final int HEIGHT = 100;

        private final IDrawable icon;

        public VeinRecipeCategory(IGuiHelper guiHelper) {
            this.icon = guiHelper.createDrawableIngredient(
                    VanillaTypes.ITEM_STACK,
                    new ItemStack(ModItems.TECTONIC_COMPENDIUM.get()));
        }

        @Override
        public RecipeType<OreDefinition> getRecipeType() { return VEIN_RECIPE_TYPE; }

        @Override
        public Component getTitle() {
            return Component.translatable("create_tectonic.jei.reserve_veins");
        }

        @Override public int getWidth()  { return WIDTH; }
        @Override public int getHeight() { return HEIGHT; }
        @Override public IDrawable getIcon() { return icon; }

        @Override
        public ResourceLocation getRegistryName(OreDefinition recipe) {
            String sanitized = recipe.key().toString().replace(":", "/");
            return ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "reserve_vein/" + sanitized);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, OreDefinition recipe,
                              IFocusGroup focuses) {
            ItemStack displayStack = FluidBucketResolver.getDisplayStack(recipe);
            if (displayStack.isEmpty()) return;

            builder.addSlot(RecipeIngredientRole.OUTPUT, 5, 5)
                    .addItemStack(reserveStack(recipe));

            builder.addSlot(RecipeIngredientRole.OUTPUT, 138, 5)
                    .addItemStacks(recipe.output() instanceof OreOutput.Item item ? item.stacks() : List.of(displayStack));

            ItemStack headStack = getHeadStack(recipe.requiredHead());
            builder.addSlot(RecipeIngredientRole.CATALYST, 5, 78)
                    .addItemStack(headStack)
                    .addRichTooltipCallback((slotView, tooltip) -> {
                        String tier = TextUtil.capitalize(recipe.requiredHead().getSerializedName());
                        tooltip.add(Component.translatable("create_tectonic.jei.min_head", tier));
                    });
        }

        private static Component dimensionLabel(List<ResourceLocation> dimensions) {
            if (dimensions.stream().allMatch(OVERWORLD::equals)) {
                return Component.translatable("create_tectonic.jei.dimension.overworld");
            }
            if (dimensions.stream().allMatch(NETHER::equals)) {
                return Component.translatable("create_tectonic.jei.dimension.nether");
            }
            if (dimensions.size() == 2 && dimensions.contains(OVERWORLD) && dimensions.contains(NETHER)) {
                return Component.translatable("create_tectonic.jei.dimension.both");
            }
            return Component.literal(dimensions.stream().map(ResourceLocation::toString).collect(Collectors.joining(", ")));
        }

        private static int dimensionColor(List<ResourceLocation> dimensions) {
            if (dimensions.stream().allMatch(OVERWORLD::equals)) return 0x1A7330;
            return dimensions.stream().allMatch(NETHER::equals) ? 0xAA3300 : 0x555555;
        }

        @Override
        public void draw(OreDefinition recipe, IRecipeSlotsView recipeSlotsView,
                         GuiGraphics guiGraphics, double mouseX, double mouseY) {
            var font = Minecraft.getInstance().font;

            ItemStack displayStack = FluidBucketResolver.getDisplayStack(recipe);
            String oreName = recipe.id().toString();
            if (!displayStack.isEmpty()) oreName = displayStack.getHoverName().getString();

            int nameWidth = font.width(oreName);
            int nameX = (WIDTH - nameWidth) / 2;
            guiGraphics.drawString(font, oreName, nameX, 9, 0x222222, false);

            guiGraphics.drawString(font,
                    Component.translatable("create_tectonic.jei.frequency", recipe.spawnWeight(), recipe.clusterSize()),
                    5, 26, 0x555555, false);

            guiGraphics.fill(5, 35, WIDTH - 5, 36, 0xFF999999);

            guiGraphics.drawString(font, dimensionLabel(recipe.dimensions()), 5, 41, dimensionColor(recipe.dimensions()), false);

            guiGraphics.drawString(font,
                    Component.translatable("create_tectonic.jei.reserve", recipe.minReserve(), recipe.maxReserve()),
                    5, 52, 0x444444, false);

            if (recipe.isFluid()) {
                guiGraphics.drawString(font,
                        Component.translatable("create_tectonic.jei.fluid_yield", recipe.mbPerOperation()),
                        5, 63, 0x2255AA, false);
            } else if (!recipe.biomeBonuses().isEmpty()) {
                OreDefinition.BiomeBonus top = recipe.biomeBonuses().get(0);
                for (OreDefinition.BiomeBonus bonus : recipe.biomeBonuses()) {
                    if (bonus.rarity() > top.rarity()) top = bonus;
                }
                String raw = top.tag() != null
                        ? top.tag().replaceAll("^[^:]+:is_", "").replaceAll("^[^:]+:", "")
                        : top.biome().replaceAll("^[^:]+:", "");
                String display = TextUtil.capitalize(raw.replace("_", " "));
                guiGraphics.drawString(font,
                        Component.translatable("create_tectonic.jei.best_in", display, String.format("%.1f", top.rarity())),
                        5, 63, 0x228B22, false);
            }

            Component drillLabel = Component.translatable("create_tectonic.jei.min_head_required");
            int labelWidth = font.width(drillLabel);
            int labelX = (WIDTH - labelWidth) / 2;
            guiGraphics.drawString(font, drillLabel, labelX, 82, 0x555555, false);
        }

        private ItemStack getHeadStack(HeadTier tier) {
            HeadTier shown = tier == HeadTier.CREATIVE ? HeadTier.IRON : tier;
            return new ItemStack(HeadItems.head(new HeadSpec(shown, HeadBranch.MAIN)));
        }
    }
}