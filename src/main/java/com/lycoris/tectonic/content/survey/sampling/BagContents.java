package com.lycoris.tectonic.content.survey.sampling;

import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public record BagContents(List<List<ItemStack>> pockets) {
    public static final int POCKETS = 8;
    private static final int STACKS_PER_POCKET = 64;
    private static final int SAMPLE_STACK = 8;
    private static final int MAX_ENTRIES = STACKS_PER_POCKET * SAMPLE_STACK;

    public static final BagContents EMPTY = new BagContents(List.of());

    public static final Codec<BagContents> CODEC = ItemStack.CODEC.sizeLimitedListOf(MAX_ENTRIES)
            .sizeLimitedListOf(POCKETS)
            .xmap(BagContents::new, BagContents::pockets);

    public static final StreamCodec<RegistryFriendlyByteBuf, BagContents> STREAM_CODEC = ItemStack.STREAM_CODEC
            .apply(ByteBufCodecs.list(MAX_ENTRIES))
            .apply(ByteBufCodecs.list(POCKETS))
            .map(BagContents::new, BagContents::pockets);

    public static boolean canStore(ItemStack stack) {
        return !stack.isEmpty() && stack.canFitInsideContainerItems();
    }

    public static boolean marksWhenTaken(ItemStack stack) {
        return stack.getItem() instanceof RockSampleItem;
    }

    public int count(int pocket) {
        return pockets.get(pocket).stream().mapToInt(ItemStack::getCount).sum();
    }

    public ItemStack face(int pocket) {
        return pockets.get(pocket).get(next(pockets.get(pocket))).copy();
    }

    public List<ItemStack> samples() {
        return pockets.stream()
                .flatMap(List::stream)
                .filter(stack -> stack.getItem() instanceof RockSampleItem)
                .map(ItemStack::copy)
                .toList();
    }

    public int room(ItemStack stack) {
        if (!canStore(stack)) return 0;
        ItemStack plain = plain(stack);
        int room = (POCKETS - pockets.size()) * capacity(plain);
        for (int i = 0; i < pockets.size(); i++) {
            if (sameKind(pockets.get(i).getFirst(), plain)) room += capacity(plain) - count(i);
        }
        return room;
    }

    public BagContents insert(ItemStack source) {
        if (!canStore(source)) return this;
        List<List<ItemStack>> next = copy();
        ItemStack plain = plain(source);
        while (!source.isEmpty()) {
            int index = pocketFor(next, plain);
            if (index < 0) break;
            List<ItemStack> pocket = index < next.size() ? next.remove(index) : new ArrayList<>();
            int held = pocket.stream().mapToInt(ItemStack::getCount).sum();
            int moved = Math.min(source.getCount(), capacity(plain) - held);
            source.shrink(moved);
            add(pocket, plain, moved);
            next.add(pocket);
        }
        return new BagContents(next);
    }

    public Taken take(int index) {
        if (index < 0 || index >= pockets.size()) return new Taken(this, ItemStack.EMPTY);
        List<List<ItemStack>> next = copy();
        List<ItemStack> pocket = next.get(index);
        ItemStack out = pocket.remove(next(pocket));
        if (pocket.isEmpty()) next.remove(index);
        if (marksWhenTaken(out)) out.set(ModDataComponents.KEPT_OUT.get(), Unit.INSTANCE);
        return new Taken(new BagContents(next), out);
    }

    public Taken takeLast() {
        return take(pockets.size() - 1);
    }

    public record Taken(BagContents rest, ItemStack stack) {
    }

    private static int next(List<ItemStack> pocket) {
        int last = pocket.size() - 1;
        if (!(pocket.getFirst().getItem() instanceof DrillHeadItem)) return last;
        return pocket.indexOf(pocket.stream().min(Comparator.comparingInt(ItemStack::getDamageValue)).orElseThrow());
    }

    private static ItemStack plain(ItemStack stack) {
        ItemStack plain = stack.copy();
        plain.remove(ModDataComponents.KEPT_OUT.get());
        return plain;
    }

    private static int capacity(ItemStack stack) {
        int size = stack.getItem() instanceof RockSampleItem ? SAMPLE_STACK : stack.getMaxStackSize();
        return STACKS_PER_POCKET * size;
    }

    private static boolean sameKind(ItemStack held, ItemStack added) {
        if (added.getItem() instanceof RockSampleItem) return held.getItem() instanceof RockSampleItem;
        if (added.getItem() instanceof DrillHeadItem) return held.is(added.getItem());
        return ItemStack.isSameItemSameComponents(held, added);
    }

    private static int pocketFor(List<List<ItemStack>> pockets, ItemStack stack) {
        for (int i = pockets.size() - 1; i >= 0; i--) {
            List<ItemStack> pocket = pockets.get(i);
            if (sameKind(pocket.getFirst(), stack)
                    && pocket.stream().mapToInt(ItemStack::getCount).sum() < capacity(stack)) return i;
        }
        return pockets.size() < POCKETS ? pockets.size() : -1;
    }

    private static void add(List<ItemStack> pocket, ItemStack stack, int amount) {
        int left = amount;
        if (!pocket.isEmpty()) {
            ItemStack top = pocket.getLast();
            if (ItemStack.isSameItemSameComponents(top, stack)) {
                int merged = Math.min(left, top.getMaxStackSize() - top.getCount());
                top.grow(merged);
                left -= merged;
            }
        }
        while (left > 0) {
            int size = Math.min(left, stack.getMaxStackSize());
            pocket.add(stack.copyWithCount(size));
            left -= size;
        }
    }

    private List<List<ItemStack>> copy() {
        List<List<ItemStack>> copy = new ArrayList<>();
        for (List<ItemStack> pocket : pockets) {
            copy.add(new ArrayList<>(pocket.stream().map(ItemStack::copy).toList()));
        }
        return copy;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BagContents contents) || contents.pockets.size() != pockets.size()) return false;
        for (int i = 0; i < pockets.size(); i++) {
            if (!ItemStack.listMatches(pockets.get(i), contents.pockets.get(i))) return false;
        }
        return true;
    }

    @Override
    public int hashCode() {
        int hash = 0;
        for (List<ItemStack> pocket : pockets) {
            hash = 31 * hash + ItemStack.hashStackList(pocket);
        }
        return hash;
    }
}
