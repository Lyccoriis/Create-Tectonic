package com.lycoris.tectonic.content.ore;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.stream.Stream;

public sealed interface OreOutput permits OreOutput.Item, OreOutput.Fluid {
    ResourceLocation id();

    Component displayName();

    record Item(ResourceLocation id, int count, DataComponentPatch components, int weight,
                List<Item> alternatives) implements OreOutput {
        public static Item of(ResourceLocation id) {
            return new Item(id, 1, DataComponentPatch.EMPTY, 1, List.of());
        }

        public ItemStack stack() {
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id), count);
            stack.applyComponents(components);
            return stack;
        }

        public List<ItemStack> stacks() {
            return Stream.concat(Stream.of(this), alternatives.stream()).map(Item::stack).toList();
        }

        public Item pick(RandomSource random) {
            int total = weight + alternatives.stream().mapToInt(Item::weight).sum();
            if (alternatives.isEmpty() || total <= 0) return this;
            int roll = random.nextInt(total) - weight;
            for (Item other : alternatives) {
                if (roll < 0) break;
                roll -= other.weight;
                if (roll < 0) return other;
            }
            return this;
        }

        @Override
        public Component displayName() {
            return stack().getHoverName();
        }
    }

    record Fluid(ResourceLocation id, int mbPerOperation) implements OreOutput {
        @Override
        public Component displayName() {
            return BuiltInRegistries.FLUID.get(id).getFluidType().getDescription();
        }
    }
}
