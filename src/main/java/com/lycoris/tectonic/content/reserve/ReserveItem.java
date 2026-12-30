package com.lycoris.tectonic.content.reserve;

import com.lycoris.tectonic.registry.ModDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

public class ReserveItem extends Item {
    public ReserveItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceLocation target = stack.get(ModDataComponents.RESERVE_TARGET.get());
        if (target == null) return super.getName(stack);
        MutableComponent name = BuiltInRegistries.ITEM.getOptional(target)
                .filter(item -> item != this)
                .map(item -> Component.translatable("create_tectonic.reserve.name", item.getName(new ItemStack(item))))
                .orElseGet(() -> Component.translatable("create_tectonic.reserve.unknown"));
        return name.withStyle(Style.EMPTY.withItalic(false));
    }
}
