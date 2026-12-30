package com.lycoris.tectonic.content.survey.sampling;

import com.lycoris.tectonic.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public class FieldSampleBagItem extends Item {
    private static final int SWEEP_TICKS = 5;

    public FieldSampleBagItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static BagContents contents(ItemStack bag) {
        return bag.getOrDefault(ModDataComponents.BAG_CONTENTS.get(), BagContents.EMPTY);
    }

    private static void store(ItemStack bag, BagContents contents) {
        if (contents.pockets().isEmpty()) bag.remove(ModDataComponents.BAG_CONTENTS.get());
        else bag.set(ModDataComponents.BAG_CONTENTS.get(), contents);
    }

    public static boolean insert(ItemStack bag, ItemStack source) {
        if (contents(bag).room(source) == 0) return false;
        store(bag, contents(bag).insert(source));
        return true;
    }

    public static ItemStack take(ItemStack bag, int pocket) {
        BagContents.Taken taken = contents(bag).take(pocket);
        store(bag, taken.rest());
        return taken.stack();
    }

    public static List<ItemStack> peekSamples(ItemStack bag) {
        return contents(bag).samples();
    }

    public static void removeFirstSample(ItemStack bag) {
        List<List<ItemStack>> pockets = contents(bag).pockets();
        for (int i = 0; i < pockets.size(); i++) {
            if (!(pockets.get(i).getFirst().getItem() instanceof RockSampleItem)) continue;
            List<ItemStack> pocket = pockets.get(i).stream().map(ItemStack::copy).toList();
            pocket.getFirst().shrink(1);
            List<List<ItemStack>> next = new ArrayList<>(pockets);
            next.set(i, pocket.stream().filter(stack -> !stack.isEmpty()).toList());
            next.removeIf(List::isEmpty);
            store(bag, new BagContents(next));
            return;
        }
    }

    @Override
    public void inventoryTick(ItemStack bag, Level level, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof ServerPlayer player) || player.tickCount % SWEEP_TICKS != 0) return;
        if (player.isSpectator() || !player.isAlive()) return;
        for (ItemStack held : player.getInventory().items) {
            if (BagContents.marksWhenTaken(held) && !held.has(ModDataComponents.KEPT_OUT.get())) insert(bag, held);
        }
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack bag, Slot slot, ClickAction action, Player player) {
        if (bag.getCount() != 1 || action != ClickAction.SECONDARY) return false;
        ItemStack other = slot.getItem();
        if (other.isEmpty()) {
            BagContents.Taken taken = contents(bag).takeLast();
            if (taken.stack().isEmpty() || !slot.mayPlace(taken.stack())) return true;
            store(bag, taken.rest());
            ItemStack rest = slot.safeInsert(taken.stack());
            insert(bag, rest);
            click(player, false);
            return true;
        }
        if (!BagContents.canStore(other)) return false;
        int room = contents(bag).room(other);
        if (room > 0) {
            insert(bag, slot.safeTake(other.getCount(), room, player));
            click(player, true);
        }
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack bag, ItemStack carried, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (bag.getCount() != 1 || action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;
        if (!BagContents.canStore(carried)) return false;
        if (insert(bag, carried)) click(player, true);
        return true;
    }

    private static void click(Player player, boolean in) {
        player.playSound(in ? SoundEvents.BUNDLE_INSERT : SoundEvents.BUNDLE_REMOVE_ONE, 0.8f,
                0.8f + player.level().getRandom().nextFloat() * 0.4f);
    }

    @Override
    public boolean canFitInsideContainerItems(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        int used = contents(stack).pockets().size();
        tooltip.add(Component.translatable("create_tectonic.tooltip.bag.accumulate").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("create_tectonic.tooltip.bag.stored", used, BagContents.POCKETS)
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.create_tectonic.field_sample_bag").withStyle(ChatFormatting.WHITE);
    }
}
