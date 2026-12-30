package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.content.compendium.book.CompendiumBook;
import com.lycoris.tectonic.config.TConfigs;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.UUID;

public final class BookSync {
    private static final int SAMPLES_PER_PACKET = 64;

    private BookSync() {}

    public static void sendAll(ServerPlayer player, CompendiumMenu menu) {
        CompendiumBook book = menu.book();
        CompoundTag head = book.viewTag();
        head.putBoolean("reset", true);
        head.putInt("max_squares", TConfigs.server().compendium.maxSquares.get());
        head.putInt("max_drills", TConfigs.server().compendium.maxDrills.get());
        head.putInt("max_samples", TConfigs.server().compendium.maxSamples.get());
        send(player, menu, head);

        List<CompoundTag> samples = List.copyOf(book.samples());
        for (int from = 0; from < samples.size(); from += SAMPLES_PER_PACKET) {
            ListTag batch = new ListTag();
            samples.subList(from, Math.min(samples.size(), from + SAMPLES_PER_PACKET))
                    .forEach(sample -> batch.add(sample.copy()));
            CompoundTag data = new CompoundTag();
            data.put("samples", batch);
            send(player, menu, data);
        }
    }

    public static void send(ServerPlayer player, CompendiumMenu menu, CompoundTag data) {
        PacketDistributor.sendToPlayer(player, new BookSyncPacket(menu.containerId, data));
    }

    public static void sample(MinecraftServer server, UUID bookId, CompoundTag sample) {
        ListTag list = new ListTag();
        list.add(sample.copy());
        CompoundTag data = new CompoundTag();
        data.put("samples", list);
        toViewers(server, bookId, data);
    }

    public static void removedSample(MinecraftServer server, UUID bookId, int sampleId) {
        CompoundTag data = new CompoundTag();
        data.putInt("removed_sample", sampleId);
        toViewers(server, bookId, data);
    }

    public static void view(MinecraftServer server, UUID bookId, CompendiumBook book) {
        if (!isViewed(server, bookId)) return;
        toViewers(server, bookId, book.viewTag());
    }

    private static boolean isViewed(MinecraftServer server, UUID bookId) {
        return server.getPlayerList().getPlayers().stream().anyMatch(player ->
                player.containerMenu instanceof CompendiumMenu menu && menu.bookId().equals(bookId));
    }

    public static void toViewers(MinecraftServer server, UUID bookId, CompoundTag data) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof CompendiumMenu menu && menu.bookId().equals(bookId)) {
                send(player, menu, data);
            }
        }
    }
}
