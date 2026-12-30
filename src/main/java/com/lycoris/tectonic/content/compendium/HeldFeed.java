package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.content.compendium.book.BookSquare;
import com.lycoris.tectonic.content.compendium.book.CompendiumBook;
import com.lycoris.tectonic.content.compendium.book.SquareKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class HeldFeed {
    public static final int CONTAINER = -1;
    public static final String BOOK = "held_book";
    private static final int SQUARE_TICKS = 4;
    private static final int VIEW_TICKS = 20;
    private static final Map<ServerPlayer, Feed> FEEDS = new WeakHashMap<>();

    private static final class Feed {
        private UUID book;
        private long tick;
        private int view;
        private int next;
        private final Map<SquareKey, Integer> sent = new HashMap<>();
    }

    private HeldFeed() {}

    static void tick(ServerPlayer player, UUID bookId, CompendiumBook book) {
        if (player.containerMenu instanceof CompendiumMenu) return;
        Feed feed = FEEDS.computeIfAbsent(player, key -> new Feed());
        long now = player.server.overworld().getGameTime();
        boolean fresh = !bookId.equals(feed.book) || now - feed.tick > 1;
        feed.tick = now;
        if (fresh) {
            feed.book = bookId;
            feed.next = 0;
            feed.sent.clear();
        }
        if (fresh || now % VIEW_TICKS == 0) {
            CompoundTag view = book.viewTag();
            if (fresh || view.hashCode() != feed.view) {
                feed.view = view.hashCode();
                send(player, bookId, view);
            }
        }
        if (now % SQUARE_TICKS == 0) square(player, book, feed);
    }

    private static void square(ServerPlayer player, CompendiumBook book, Feed feed) {
        List<SquareKey> here = new ArrayList<>();
        for (BookSquare square : book.squares()) {
            if (square.key().dimension().equals(player.level().dimension().location())) here.add(square.key());
        }
        if (here.isEmpty()) return;
        int x = player.chunkPosition().x;
        int z = player.chunkPosition().z;
        here.sort(Comparator.comparingInt(key -> Math.abs(key.firstChunkX() + SquareKey.CHUNKS / 2 - x)
                + Math.abs(key.firstChunkZ() + SquareKey.CHUNKS / 2 - z)));
        SquareKey key = here.get(Math.floorMod(feed.next++, here.size()));
        CompoundTag data = CompendiumPackets.squareData(player.server, book, key, feed.sent.getOrDefault(key, 0),
                new long[BookSquareRequestPacket.COLOR_WORDS]);
        if (data == null) return;
        feed.sent.put(key, data.getCompound("square").getInt("revision"));
        send(player, feed.book, data);
    }

    private static void send(ServerPlayer player, UUID bookId, CompoundTag data) {
        data.putUUID(BOOK, bookId);
        PacketDistributor.sendToPlayer(player, new BookSyncPacket(CONTAINER, data));
    }
}
