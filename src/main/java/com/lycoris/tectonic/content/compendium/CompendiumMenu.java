package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.content.compendium.book.BookDrill;
import com.lycoris.tectonic.content.compendium.book.BookKey;
import com.lycoris.tectonic.content.compendium.book.BookView;
import com.lycoris.tectonic.content.compendium.book.CompendiumBook;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.lycoris.tectonic.registry.ModMenuTypes;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CompendiumMenu extends AbstractContainerMenu {
    private final BookHolder holder;
    private final UUID bookId;
    private final CompendiumBook book;
    private final BookView view;
    private final BookKey openAt;
    private final Map<GlobalPos, BookDrill> unbound = new HashMap<>();

    public CompendiumMenu(int containerId, BookHolder holder, UUID bookId, CompendiumBook book,
                          @Nullable BookKey openAt) {
        super(ModMenuTypes.COMPENDIUM.get(), containerId);
        this.holder = holder;
        this.bookId = bookId;
        this.book = book;
        this.view = null;
        this.openAt = openAt;
    }

    public CompendiumMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(ModMenuTypes.COMPENDIUM.get(), containerId);
        this.holder = null;
        this.bookId = buf.readUUID();
        this.book = null;
        this.view = new BookView();
        this.openAt = buf.readBoolean()
                ? new BookKey(buf.readResourceLocation(), buf.readInt(), buf.readInt()) : null;
    }

    public static void writeHeader(RegistryFriendlyByteBuf buf, UUID bookId,
                                   @Nullable BookKey openAt) {
        buf.writeUUID(bookId);
        buf.writeBoolean(openAt != null);
        if (openAt == null) return;
        buf.writeResourceLocation(openAt.dimension());
        buf.writeInt(openAt.x());
        buf.writeInt(openAt.z());
    }

    void refreshSummary(Player player) {
        TectonicCompendiumItem.refreshSummary(holder.stack(player), book);
        holder.changed();
    }

    public UUID bookId() {
        return bookId;
    }

    @Nullable
    public CompendiumBook book() {
        return book;
    }

    @Nullable
    public BookView view() {
        return view;
    }

    @Nullable
    public BookKey openAt() {
        return openAt;
    }

    Map<GlobalPos, BookDrill> unbound() {
        return unbound;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (holder == null) return true;
        ItemStack stack = holder.stack(player);
        return stack.getItem() instanceof TectonicCompendiumItem
                && bookId.equals(stack.get(ModDataComponents.BOOK_ID.get()))
                && holder.inReach(player);
    }
}
