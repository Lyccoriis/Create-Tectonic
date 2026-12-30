package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.content.compendium.book.BookDrill;
import com.lycoris.tectonic.content.compendium.book.BookKey;
import com.lycoris.tectonic.content.compendium.book.BookMapItem;
import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import com.lycoris.tectonic.content.compendium.book.ChunkFact;
import com.lycoris.tectonic.content.compendium.book.CompendiumBook;
import com.lycoris.tectonic.content.compendium.book.SquareKey;
import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.ore.OreDeposits;
import com.lycoris.tectonic.content.ore.gen.Placement;
import com.lycoris.tectonic.content.ore.gen.YieldCalculator;
import com.lycoris.tectonic.content.ore.names.VeinNameGenerator;
import com.lycoris.tectonic.content.survey.storage.SurveyChunkDataStorage;
import com.lycoris.tectonic.content.survey.storage.SurveyColorStorage;
import com.lycoris.tectonic.foundation.PacketGuards;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class CompendiumPackets {
    private CompendiumPackets() {}

    public static void action(ServerPlayer player, CompendiumActionPacket packet) {
        CompendiumMenu menu = openBook(player);
        if (menu == null || menu.containerId != packet.containerId() || !player.isAlive()) return;
        CompendiumBook book = menu.book();

        switch (packet.action()) {
            case SET_SAMPLE_TEXT -> {
                if (!book.has(BookUpgrade.FIELD_QUILL)) return;
                CompoundTag sample = book.setSampleText(packet.id(), clean(packet.name()),
                        StringUtil.filterText(packet.text(), true));
                if (sample != null) BookSync.sample(player.server, menu.bookId(), sample);
            }
            case DELETE_SAMPLE -> {
                if (book.removeSample(packet.id()))
                    BookSync.removedSample(player.server, menu.bookId(), packet.id());
            }
            case BOOKMARK -> bookmark(player, menu, packet);
            case TAPE_MAP -> tape(player, book, packet.id());
            case TAKE_MAP -> takeMap(player, book, packet.id());
            case RENAME_AREA -> book.renameArea(packet.id(), clean(packet.name()));
            case UNBIND_DRILL -> unbind(menu, packet);
            case REBIND_DRILL -> rebind(player, menu, packet);
            case CLOSE_CLAIM -> {
                ResourceLocation dimension = ResourceLocation.tryParse(packet.dimension());
                if (dimension != null) book.closeClaim(new BookKey(dimension, packet.x(), packet.z()));
            }
        }
        BookSync.view(player.server, menu.bookId(), book);
        menu.refreshSummary(player);
    }

    private static String clean(String name) {
        return StringUtil.filterText(name).strip();
    }

    private static void tape(ServerPlayer player, CompendiumBook book, int slot) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slot);
        if (!(stack.getItem() instanceof MapItem)) return;
        if (!book.has(BookUpgrade.CARTOGRAPHERS_MAP)) {
            refuse(player, "needs_cartographers_map");
            return;
        }
        MapItemSavedData map = MapItem.getSavedData(stack, player.level());
        if (map == null || map.scale < MapSquares.MIN_ZOOM) {
            refuse(player, "map_too_small");
            return;
        }
        List<SquareKey> squares = MapSquares.drawn(map).stream().filter(square -> !book.isOpen(square)).toList();
        if (squares.isEmpty()) {
            refuse(player, "map_nothing_new");
            return;
        }
        if (book.openSquareCount() + squares.size() > TConfigs.server().compendium.maxSquares.get()) {
            refuse(player, "book_full");
            return;
        }
        ItemStack taken = stack.split(1);
        book.addMap(taken, map.scale, map.dimension.location(), squares);
        player.inventoryMenu.broadcastChanges();
    }

    private static void refuse(ServerPlayer player, String reason) {
        player.displayClientMessage(Component.translatable("message.create_tectonic." + reason)
                .withStyle(ChatFormatting.RED), true);
    }

    private static void takeMap(ServerPlayer player, CompendiumBook book, int mapId) {
        BookMapItem map = book.takeMap(mapId);
        if (map == null) return;
        ItemStack stack = map.stack().copy();
        if (!player.getInventory().add(stack) || !stack.isEmpty()) player.drop(stack, false);
        player.inventoryMenu.broadcastChanges();
    }

    @Nullable
    private static GlobalPos drillPos(CompendiumActionPacket packet) {
        ResourceLocation dimension = ResourceLocation.tryParse(packet.dimension());
        if (dimension == null) return null;
        ResourceKey<Level> level = ResourceKey.create(Registries.DIMENSION, dimension);
        return GlobalPos.of(level, new BlockPos(packet.x(), packet.id(), packet.z()));
    }

    private static void unbind(CompendiumMenu menu, CompendiumActionPacket packet) {
        GlobalPos pos = drillPos(packet);
        if (pos == null) return;
        BookDrill removed = menu.book().removeDrill(pos);
        if (removed != null) menu.unbound().put(pos, removed);
    }

    private static void rebind(ServerPlayer player, CompendiumMenu menu, CompendiumActionPacket packet) {
        GlobalPos pos = drillPos(packet);
        BookDrill removed = pos == null ? null : menu.unbound().get(pos);
        if (removed == null || !menu.book().putDrill(removed)) return;
        menu.unbound().remove(pos);
        ClaimRefresh.refresh(player.server, menu.book());
    }

    private static void bookmark(ServerPlayer player, CompendiumMenu menu, CompendiumActionPacket packet) {
        ResourceLocation dimension = ResourceLocation.tryParse(packet.dimension());
        if (dimension == null || !PacketGuards.chunkInRange(packet.x(), packet.z())) return;
        ServerLevel level = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        if (level == null || !menu.book().isKnown(dimension, packet.x(), packet.z())) return;

        ChunkPos chunk = new ChunkPos(packet.x(), packet.z());
        SurveyChunkDataStorage.ChunkSurveyEntry survey = SurveyChunkDataStorage.get(level).read(chunk.x, chunk.z);
        if (survey == null || !OreDeposits.isKnown(level, chunk)) return;

        Placement placement = OreDeposits.placement(level, chunk);
        ChunkPos mother = placement.motherPos();
        if (mother == null) mother = chunk;
        String ore = placement.oreType();
        int reserve = Math.max(0, OreDeposits.reserve(level, placement));

        CompoundTag entry = new CompoundTag();
        entry.putInt("chunk_x", chunk.x);
        entry.putInt("chunk_z", chunk.z);
        entry.putString("ore_type", ore);
        entry.putInt("reserve", reserve);
        entry.putString("reserve_tier", TectonicCompendiumItem.calculateTier(reserve));
        entry.putBoolean("identified", true);
        if (!survey.biome().isEmpty()) entry.putString("biome", survey.biome());
        entry.putString("dimension", dimension.toString());
        long day = survey.timestamp() / 24000L;
        if (day > 0) entry.putLong("day_collected", day);
        entry.putInt("mother_chunk_x", mother.x);
        entry.putInt("mother_chunk_z", mother.z);
        entry.putString("vein_name", VeinNameGenerator.generate(ore, mother.x, mother.z));
        entry.putString("custom_name", "");
        entry.putString("notes", "");

        CompoundTag added = menu.book().add(entry);
        if (added == null) return;
        BookSync.sample(player.server, menu.bookId(), added);
        player.displayClientMessage(Component.translatable("message.create_tectonic.chunk_bookmarked", chunk.x, chunk.z)
                .withStyle(ChatFormatting.GREEN), true);
    }

    public static void claimsRequest(ServerPlayer player, ClaimsRequestPacket packet) {
        CompendiumMenu menu = openBook(player);
        if (menu == null || menu.containerId != packet.containerId()) return;
        CompendiumBook book = menu.book();
        if (book.startRefresh(player.server.overworld().getGameTime())) ClaimRefresh.refresh(player.server, book);
        BookSync.send(player, menu, book.viewTag());
        menu.refreshSummary(player);
    }

    public static void squareRequest(ServerPlayer player, BookSquareRequestPacket packet) {
        CompendiumMenu menu = openBook(player);
        if (menu == null || menu.containerId != packet.containerId()) return;
        CompoundTag data = squareData(player.server, menu.book(), packet.square(), packet.revision(),
                packet.colorsHeld());
        if (data != null) BookSync.send(player, menu, data);
    }

    @Nullable
    static CompoundTag squareData(MinecraftServer server, CompendiumBook book, SquareKey square, int held,
                                  long[] colorsHeld) {
        long now = server.overworld().getGameTime();
        if (!book.isOpen(square) || book.isCurrent(square, held, now)) return null;
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, square.dimension()));
        if (level == null) return null;

        long[] known = book.knownBits(square);
        long[] wanted = known.clone();
        String dimension = square.dimension().toString();
        for (CompoundTag sample : book.samples()) {
            int x = sample.getInt("chunk_x");
            int z = sample.getInt("chunk_z");
            if (!sample.getString("dimension").equals(dimension)
                    || !SquareKey.of(square.dimension(), x, z).equals(square)) continue;
            int index = square.index(x, z);
            wanted[index / Long.SIZE] |= 1L << (index % Long.SIZE);
        }

        SurveyChunkDataStorage surveys = SurveyChunkDataStorage.get(level);
        boolean measured = book.has(BookUpgrade.ASSAY_LEDGER);
        ListTag facts = new ListTag();
        for (int index = 0; index < CompendiumBook.SQUARE_WORDS * Long.SIZE; index++) {
            if (!CompendiumBook.isSet(known, index)) continue;
            ChunkPos chunk = chunkAt(square, index);
            ChunkFact fact = fact(level, surveys, chunk);
            facts.add((measured ? fact : fact.unmeasured()).save(chunk.x, chunk.z));
        }

        BookMapItem item = book.mapOf(square);
        MapItemSavedData map = item == null ? null : MapItem.getSavedData(item.stack(), level);
        byte[] land = map == null ? new byte[0] : MapSquares.land(map, square);
        int revision = book.revision(square, Objects.hash(facts, Arrays.hashCode(land), Arrays.hashCode(wanted)), now);
        if (revision == held) return null;

        SurveyColorStorage colorStorage = SurveyColorStorage.get(level);
        ListTag colors = new ListTag();
        for (int index = 0; index < CompendiumBook.SQUARE_WORDS * Long.SIZE; index++) {
            if (!CompendiumBook.isSet(wanted, index) || CompendiumBook.isSet(colorsHeld, index)) continue;
            ChunkPos chunk = chunkAt(square, index);
            byte[] sampled = colorStorage.read(chunk.x, chunk.z);
            if (sampled == null) continue;
            CompoundTag color = new CompoundTag();
            color.putInt("x", chunk.x);
            color.putInt("z", chunk.z);
            color.putByteArray("colors", sampled);
            colors.add(color);
        }

        CompoundTag answer = square.save();
        answer.putInt("revision", revision);
        answer.putByteArray("land", land);
        CompoundTag data = new CompoundTag();
        data.put("square", answer);
        data.putString("dimension", dimension);
        if (!facts.isEmpty()) data.put("facts", facts);
        if (!colors.isEmpty()) data.put("colors", colors);
        return data;
    }

    private static ChunkPos chunkAt(SquareKey square, int index) {
        return new ChunkPos(square.firstChunkX() + index % SquareKey.CHUNKS,
                square.firstChunkZ() + index / SquareKey.CHUNKS);
    }

    private static ChunkFact fact(ServerLevel level, SurveyChunkDataStorage surveys, ChunkPos chunk) {
        SurveyChunkDataStorage.ChunkSurveyEntry survey = surveys.read(chunk.x, chunk.z);
        Placement placement = OreDeposits.placement(level, chunk);
        ChunkPos mother = placement.motherPos();
        if (mother == null) mother = chunk;
        return new ChunkFact(placement.oreType(), OreDeposits.reserve(level, placement),
                survey != null ? survey.biome() : "unknown", placement.mother(),
                mother.x, mother.z, placement.dist(),
                YieldCalculator.chance(placement));
    }

    @Nullable
    public static CompendiumMenu openBook(ServerPlayer player) {
        return player.containerMenu instanceof CompendiumMenu menu && menu.stillValid(player) ? menu : null;
    }

    public static ItemStack carried(ServerPlayer player) {
        for (ItemStack held : player.getInventory().items) {
            if (held.getItem() instanceof TectonicCompendiumItem) return held;
        }
        ItemStack offhand = player.getOffhandItem();
        return offhand.getItem() instanceof TectonicCompendiumItem ? offhand : ItemStack.EMPTY;
    }
}
