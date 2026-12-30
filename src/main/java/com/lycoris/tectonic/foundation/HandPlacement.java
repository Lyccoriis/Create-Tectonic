package com.lycoris.tectonic.foundation;

import com.lycoris.tectonic.registry.ModDataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class HandPlacement {
    private HandPlacement() {}

    public static ItemStack takeOne(ItemStack held) {
        ItemStack taken = held.split(1);
        taken.remove(ModDataComponents.KEPT_OUT.get());
        return taken;
    }

    public static void insert(ItemStackHandler inventory, int slot, Player player, ItemStack held) {
        ItemStack previous = inventory.getStackInSlot(slot).copy();
        inventory.setStackInSlot(slot, takeOne(held));
        player.getInventory().placeItemBackInInventory(previous);
    }
}
