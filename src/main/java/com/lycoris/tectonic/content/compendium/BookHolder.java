package com.lycoris.tectonic.content.compendium;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;

public interface BookHolder {
    ItemStack stack(Player player);

    default boolean inReach(Player player) {
        return true;
    }

    default void changed() {}

    static BookHolder held(InteractionHand hand) {
        return player -> player.getItemInHand(hand);
    }

    static BookHolder placed(BlockEntity machine, ItemStackHandler inventory, int slot, BlockPos clicked) {
        return new BookHolder() {
            @Override
            public ItemStack stack(Player player) {
                return machine.isRemoved() ? ItemStack.EMPTY : inventory.getStackInSlot(slot);
            }

            @Override
            public boolean inReach(Player player) {
                return player.level() == machine.getLevel() && player.canInteractWithBlock(clicked, 4.0);
            }

            @Override
            public void changed() {
                machine.setChanged();
            }
        };
    }
}
