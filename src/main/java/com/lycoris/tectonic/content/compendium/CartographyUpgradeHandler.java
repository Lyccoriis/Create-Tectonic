package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.content.compendium.book.BookSummary;
import com.lycoris.tectonic.content.compendium.book.CompendiumBook;
import com.lycoris.tectonic.registry.ModDataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

import java.util.UUID;

public class CartographyUpgradeHandler {
    @SubscribeEvent
    public void onContainerOpen(PlayerContainerEvent.Open event) {
        MinecraftServer server = event.getEntity().getServer();
        if (server == null) return;
        if (!(event.getContainer() instanceof CartographyTableMenu menu)) return;

        menu.addSlotListener(new ContainerListener() {
            @Override
            public void slotChanged(AbstractContainerMenu container,
                                    int slotIndex, ItemStack stack) {
                if (slotIndex != 0 && slotIndex != 1) return;
                computeResult(menu, server);
            }

            @Override
            public void dataChanged(AbstractContainerMenu container,
                                    int dataSlotIndex, int value) {
            }
        });
    }

    private void computeResult(CartographyTableMenu menu, MinecraftServer server) {
        ItemStack slot0 = menu.getSlot(0).getItem();
        ItemStack slot1 = menu.getSlot(1).getItem();

        if (slot0.getItem() instanceof TectonicCompendiumItem || slot1.getItem() instanceof TectonicCompendiumItem) {
            menu.getSlot(2).set(copyResult(server, slot0, slot1));
            menu.broadcastChanges();
        }
    }

    private ItemStack copyResult(MinecraftServer server, ItemStack source, ItemStack blank) {
        if (!(source.getItem() instanceof TectonicCompendiumItem)
                || !(blank.getItem() instanceof TectonicCompendiumItem) || !isBlank(server, blank)) {
            return ItemStack.EMPTY;
        }
        UUID id = TectonicCompendiumItem.bookId(source);
        CompendiumBook book = CompendiumBook.get(server, id);
        if (book == null || id.equals(blank.get(ModDataComponents.BOOK_ID.get()))) return ItemStack.EMPTY;

        ItemStack result = blank.copyWithCount(1);
        result.set(ModDataComponents.BOOK_ID.get(), id);
        BookSummary summary = book.summary();
        result.set(ModDataComponents.BOOK_SUMMARY.get(), new BookSummary(summary.samples(), summary.squares(), summary.claims(),
                summary.upgrades(), true));
        return result;
    }

    private boolean isBlank(MinecraftServer server, ItemStack compendium) {
        UUID id = compendium.get(ModDataComponents.BOOK_ID.get());
        if (id == null) return true;
        CompendiumBook book = CompendiumBook.get(server, id);
        return book != null && book.isBlank();
    }

    public static void installSlots(CartographyTableMenu menu) {
        allowCompendium(menu, 0);
        allowCompendium(menu, 1);
        shareOnTake(menu);
    }

    private static void allowCompendium(CartographyTableMenu menu, int index) {
        Slot original = menu.slots.get(index);
        replace(menu, original, new Slot(original.container, original.getContainerSlot(), original.x, original.y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof TectonicCompendiumItem || original.mayPlace(stack);
            }

            @Override
            public boolean mayPickup(Player player) {
                return original.mayPickup(player);
            }

            @Override
            public int getMaxStackSize() {
                return original.getMaxStackSize();
            }
        });
    }

    private static void shareOnTake(CartographyTableMenu menu) {
        Slot original = menu.slots.get(2);
        replace(menu, original, new Slot(original.container, original.getContainerSlot(), original.x, original.y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                ItemStack source = menu.getSlot(0).getItem();
                if (source.getItem() instanceof TectonicCompendiumItem
                        && menu.getSlot(1).getItem().getItem() instanceof TectonicCompendiumItem) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        CompendiumBook book = CompendiumBook.get(serverPlayer.server, TectonicCompendiumItem.bookId(source));
                        if (book != null) book.markShared();
                    }
                    menu.getSlot(1).remove(1);
                } else {
                    original.onTake(player, stack);
                }
                menu.broadcastChanges();
            }
        });
    }

    private static void replace(CartographyTableMenu menu, Slot original, Slot slot) {
        slot.index = original.index;
        menu.slots.set(original.index, slot);
    }
}
