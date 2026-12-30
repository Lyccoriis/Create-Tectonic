package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.ore.ClientOreTable;
import com.lycoris.tectonic.content.ore.OreDefinition;
import com.lycoris.tectonic.content.ore.gen.FluidBucketResolver;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.HashMap;
import java.util.Map;

record OreLook(String name, ItemStack stack, int color, boolean gone) {
    private static final int FALLBACK_COLOR = 0xFF8B7757;
    private static final Map<String, OreLook> CACHE = new HashMap<>();

    static void clear() {
        CACHE.clear();
    }

    static OreLook of(String id) {
        return CACHE.computeIfAbsent(id, OreLook::load);
    }

    private static OreLook load(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        OreDefinition definition = ClientOreTable.get().get(id);
        boolean fluid = definition != null ? definition.isFluid()
                : key != null && !BuiltInRegistries.ITEM.containsKey(key) && BuiltInRegistries.FLUID.containsKey(key);
        ItemStack stack = ItemStack.EMPTY;
        if (key != null && fluid) {
            stack = FluidBucketResolver.getBucketStack(id);
        } else if (key != null) {
            Item item = BuiltInRegistries.ITEM.get(key);
            if (item != Items.AIR) stack = new ItemStack(item);
        }
        if (stack.isEmpty()) return new OreLook("? " + id, stack, FALLBACK_COLOR, true);
        String name = definition != null ? definition.output().displayName().getString()
                : stack.getHoverName().getString();
        return new OreLook(name, stack, fluid ? fluidColor(BuiltInRegistries.FLUID.get(key)) : itemColor(stack), false);
    }

    private static int itemColor(ItemStack stack) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getItemRenderer()
                .getModel(stack, null, null, 0).getParticleIcon(ModelData.EMPTY);
        return average(sprite, 0xFFFFFF);
    }

    private static int fluidColor(Fluid fluid) {
        IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(fluid);
        ResourceLocation still = look.getStillTexture();
        if (still == null) return FALLBACK_COLOR;
        return average(Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(still),
                look.getTintColor());
    }

    private static int average(TextureAtlasSprite sprite, int tint) {
        long red = 0;
        long green = 0;
        long blue = 0;
        int count = 0;
        for (int x = 0; x < sprite.contents().width(); x++) {
            for (int y = 0; y < sprite.contents().height(); y++) {
                int abgr = sprite.getPixelRGBA(0, x, y);
                if (abgr >>> 24 < 128) continue;
                red += abgr & 0xFF;
                green += abgr >> 8 & 0xFF;
                blue += abgr >> 16 & 0xFF;
                count++;
            }
        }
        if (count == 0) return FALLBACK_COLOR;
        int r = (int) (red / count) * (tint >> 16 & 0xFF) / 255;
        int g = (int) (green / count) * (tint >> 8 & 0xFF) / 255;
        int b = (int) (blue / count) * (tint & 0xFF) / 255;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
