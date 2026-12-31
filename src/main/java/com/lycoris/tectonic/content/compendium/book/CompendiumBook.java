package com.lycoris.tectonic.content.compendium.book;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.drill.DrillStatus;
import com.lycoris.tectonic.content.ore.gen.ReserveSavedData;
import com.lycoris.tectonic.content.ore.names.VeinNameGenerator;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.minecraft.world.level.storage.LevelResource;

import javax.annotation.Nullable;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class CompendiumBook extends SavedData {
    public static final int SQUARE_WORDS = SquareKey.CHUNKS * SquareKey.CHUNKS / Long.SIZE;
    private static final int VERSION = 2;
    private static final int MAX_CLAIMS = 1024;
    private static final int REFRESH_TICKS = 20;
    private static final int REVISION_TICKS = 100;
    private static final String PREFIX = "tectonic_book_";
    private static final Factory<CompendiumBook> FACTORY =
            new Factory<>(CompendiumBook::new, CompendiumBook::load, null);

    private static final class Known {
        private final long[] bits = new long[SQUARE_WORDS];
        private final long[] waiting = new long[SQUARE_WORDS];
        private long surveyedAt;
    }

    private record Revision(int number, int stamp, long checkedAt) {}

    private final Map<Integer, CompoundTag> samples = new LinkedHashMap<>();
    private final Map<Integer, BookMapItem> maps = new LinkedHashMap<>();
    private final Map<Integer, BookArea> areas = new LinkedHashMap<>();
    private final Map<SquareKey, Integer> squareAreas = new HashMap<>();
    private final Map<SquareKey, Known> known = new LinkedHashMap<>();
    private final Map<GlobalPos, BookDrill> drills = new LinkedHashMap<>();
    private final Map<BookKey, BookClaim> claims = new LinkedHashMap<>();
    private final Map<SquareKey, Revision> revisions = new HashMap<>();
    private final Set<BookUpgrade> upgrades = EnumSet.noneOf(BookUpgrade.class);
    private int nextId = 1;
    private int oreGeneration;
    private boolean shared;
    private int mapRevision;
    private long refreshedAt = -REFRESH_TICKS;

    @Nullable
    public static CompendiumBook get(MinecraftServer server, UUID id) {
        DimensionDataStorage storage = server.overworld().getDataStorage();
        String name = PREFIX + id;
        CompendiumBook book = storage.get(FACTORY, name);
        if (book == null) {
            if (Files.exists(server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(name + ".dat")))
                return null;
            book = storage.computeIfAbsent(FACTORY, name);
        }
        book.catchUpWithOres(server);
        return book;
    }

    private void catchUpWithOres(MinecraftServer server) {
        int generation = ReserveSavedData.get(server.overworld()).generation();
        if (oreGeneration == generation) return;
        oreGeneration = generation;
        samples.values().forEach(sample -> SampleRefresh.apply(server, sample));
        drills.replaceAll((pos, drill) -> new BookDrill(pos, DrillState.UNLOADED, DrillStatus.IDLE, "",
                pos.pos().getX() >> 4, pos.pos().getZ() >> 4, 0, 0, drill.lastSeen()));
        claims.clear();
        setDirty();
    }

    public BookSummary summary() {
        int open = (int) claims.values().stream().filter(claim -> !claim.closed()).count();
        return new BookSummary(samples.size(), squareAreas.size(), open, upgrades.size(), shared);
    }

    public boolean isBlank() {
        return !shared && samples.isEmpty() && maps.isEmpty() && drills.isEmpty() && known.isEmpty()
                && claims.isEmpty() && upgrades.isEmpty();
    }

    public boolean has(BookUpgrade upgrade) {
        return upgrades.contains(upgrade);
    }

    public void research(BookUpgrade upgrade) {
        if (upgrades.add(upgrade)) setDirty();
    }

    public void markShared() {
        if (shared) return;
        shared = true;
        setDirty();
    }

    public Collection<CompoundTag> samples() {
        return Collections.unmodifiableCollection(samples.values());
    }

    @Nullable
    public CompoundTag sample(int id) {
        return samples.get(id);
    }

    @Nullable
    public CompoundTag sampleAt(String dimension, int x, int z) {
        for (CompoundTag sample : samples.values()) {
            if (sample.getInt("chunk_x") == x && sample.getInt("chunk_z") == z
                    && sample.getString("dimension").equals(dimension)) return sample;
        }
        return null;
    }

    @Nullable
    public Component veinName(String dimension, int x, int z) {
        List<CompoundTag> found = samples.values().stream()
                .filter(sample -> sample.getInt("chunk_x") == x && sample.getInt("chunk_z") == z
                        && sample.getString("dimension").equals(dimension))
                .sorted(Comparator.comparingLong((CompoundTag sample) -> sample.getLong("day_collected")).reversed())
                .toList();
        for (CompoundTag sample : found) {
            String custom = sample.getString("custom_name");
            if (!custom.isEmpty()) return Component.literal(custom);
        }
        return found.isEmpty() ? null : VeinNameGenerator.ofSample(found.getFirst());
    }

    public boolean canArchive(CompoundTag incoming) {
        return existing(incoming) != null || samples.size() < TConfigs.server().compendium.maxSamples.get();
    }

    @Nullable
    public CompoundTag archive(CompoundTag incoming) {
        CompoundTag old = existing(incoming);
        if (old == null) return add(incoming);
        CompoundTag updated = incoming.copy();
        updated.putInt("id", old.getInt("id"));
        for (String kept : List.of("custom_name", "notes")) {
            if (old.contains(kept)) updated.putString(kept, old.getString(kept));
        }
        updated.putBoolean("identified", incoming.getBoolean("identified") || old.getBoolean("identified"));
        samples.put(old.getInt("id"), updated);
        setDirty();
        return updated;
    }

    @Nullable
    public CompoundTag add(CompoundTag incoming) {
        if (existing(incoming) != null || samples.size() >= TConfigs.server().compendium.maxSamples.get()) return null;
        CompoundTag stored = incoming.copy();
        stored.putInt("id", nextId);
        samples.put(nextId++, stored);
        setDirty();
        return stored;
    }

    @Nullable
    private CompoundTag existing(CompoundTag incoming) {
        return sampleAt(incoming.getString("dimension"), incoming.getInt("chunk_x"), incoming.getInt("chunk_z"));
    }

    @Nullable
    public CompoundTag setSampleText(int id, String name, String notes) {
        CompoundTag sample = samples.get(id);
        if (sample == null) return null;
        sample.putString("custom_name", name);
        sample.putString("notes", notes);
        setDirty();
        return sample;
    }

    public boolean removeSample(int id) {
        if (samples.remove(id) == null) return false;
        setDirty();
        return true;
    }

    public boolean isOpen(SquareKey key) {
        return squareAreas.containsKey(key);
    }

    public int openSquareCount() {
        return squareAreas.size();
    }

    public int mapRevision() {
        return mapRevision;
    }

    public void addMap(ItemStack stack, int zoom, ResourceLocation dimension, List<SquareKey> squares) {
        maps.put(nextId, new BookMapItem(nextId, stack, zoom, dimension, List.copyOf(squares)));
        nextId++;
        mapsChanged();
    }

    public Collection<BookMapItem> maps() {
        return List.copyOf(maps.values());
    }

    public void openSquares(BookMapItem map, List<SquareKey> more) {
        List<SquareKey> squares = new ArrayList<>(map.squares());
        squares.addAll(more);
        maps.put(map.id(), new BookMapItem(map.id(), map.stack(), map.zoom(), map.dimension(), List.copyOf(squares)));
        mapsChanged();
    }

    @Nullable
    public BookMapItem takeMap(int id) {
        BookMapItem map = maps.remove(id);
        if (map != null) mapsChanged();
        return map;
    }

    @Nullable
    public BookMapItem mapOf(SquareKey key) {
        for (BookMapItem map : maps.values()) {
            if (map.squares().contains(key)) return map;
        }
        return null;
    }

    private void mapsChanged() {
        rebuildAreas();
        mapRevision++;
        setDirty();
    }

    private void rebuildAreas() {
        Set<SquareKey> open = new HashSet<>();
        maps.values().forEach(map -> open.addAll(map.squares()));
        List<List<SquareKey>> parts = touching(open);
        parts.sort(Comparator.comparingInt((List<SquareKey> part) -> part.size()).reversed());

        Map<Integer, BookArea> kept = new LinkedHashMap<>();
        Map<SquareKey, Integer> assigned = new HashMap<>();
        int order = areas.values().stream().mapToInt(BookArea::order).max().orElse(0);
        for (List<SquareKey> part : parts) {
            BookArea area = null;
            for (SquareKey key : part) {
                Integer id = squareAreas.get(key);
                BookArea old = id == null || kept.containsKey(id) ? null : areas.get(id);
                if (old != null && (area == null || old.order() < area.order())) area = old;
            }
            if (area == null) area = new BookArea(nextId++, part.getFirst().dimension(), "", ++order);
            kept.put(area.id(), area);
            for (SquareKey key : part) assigned.put(key, area.id());
        }
        areas.clear();
        areas.putAll(kept);
        squareAreas.clear();
        squareAreas.putAll(assigned);
    }

    private static List<List<SquareKey>> touching(Set<SquareKey> open) {
        Set<SquareKey> left = new HashSet<>(open);
        List<List<SquareKey>> parts = new ArrayList<>();
        while (!left.isEmpty()) {
            Iterator<SquareKey> first = left.iterator();
            List<SquareKey> part = new ArrayList<>();
            part.add(first.next());
            first.remove();
            for (int i = 0; i < part.size(); i++) {
                SquareKey at = part.get(i);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        SquareKey next = new SquareKey(at.dimension(), at.x() + dx, at.z() + dz);
                        if (left.remove(next)) part.add(next);
                    }
                }
            }
            parts.add(part);
        }
        return parts;
    }

    public List<BookSquare> squares() {
        Map<SquareKey, BookSquare> squares = new LinkedHashMap<>();
        maps.values().forEach(map -> map.squares().forEach(key -> {
            Known entry = known.get(key);
            squares.put(key, new BookSquare(key, map.id(), entry == null ? 0 : count(entry.bits),
                    entry == null ? 0 : count(entry.waiting), squareAreas.get(key)));
        }));
        return List.copyOf(squares.values());
    }

    public Collection<BookArea> areas() {
        return Collections.unmodifiableCollection(areas.values());
    }

    public boolean renameArea(int id, String name) {
        BookArea area = areas.get(id);
        if (area == null) return false;
        areas.put(id, new BookArea(id, area.dimension(), name, area.order()));
        setDirty();
        return true;
    }

    public boolean markKnown(ResourceLocation dimension, ChunkPos chunk, long gameTime) {
        SquareKey key = SquareKey.of(dimension, chunk.x, chunk.z);
        Known entry = entry(key);
        if (entry == null) return false;
        entry.surveyedAt = gameTime;
        int index = key.index(chunk.x, chunk.z);
        long bit = 1L << (index % Long.SIZE);
        entry.bits[index / Long.SIZE] |= bit;
        entry.waiting[index / Long.SIZE] &= ~bit;
        setDirty();
        return true;
    }

    public void markWaiting(ResourceLocation dimension, ChunkPos chunk) {
        SquareKey key = SquareKey.of(dimension, chunk.x, chunk.z);
        Known entry = entry(key);
        if (entry == null) return;
        int index = key.index(chunk.x, chunk.z);
        if (isSet(entry.bits, index) || isSet(entry.waiting, index)) return;
        entry.waiting[index / Long.SIZE] |= 1L << (index % Long.SIZE);
        setDirty();
    }

    @Nullable
    private Known entry(SquareKey key) {
        Known entry = known.get(key);
        if (entry != null) return entry;
        if (known.size() >= TConfigs.server().compendium.maxKnownSquares.get() && !dropOldestClosed()) return null;
        entry = new Known();
        known.put(key, entry);
        return entry;
    }

    private boolean dropOldestClosed() {
        SquareKey oldest = null;
        long time = Long.MAX_VALUE;
        for (Map.Entry<SquareKey, Known> entry : known.entrySet()) {
            if (isOpen(entry.getKey()) || entry.getValue().surveyedAt >= time) continue;
            oldest = entry.getKey();
            time = entry.getValue().surveyedAt;
        }
        return oldest != null && known.remove(oldest) != null;
    }

    public boolean isKnown(ResourceLocation dimension, int x, int z) {
        SquareKey key = SquareKey.of(dimension, x, z);
        Known entry = known.get(key);
        return entry != null && isSet(entry.bits, key.index(x, z));
    }

    public long[] knownBits(SquareKey key) {
        Known entry = known.get(key);
        return entry == null ? new long[SQUARE_WORDS] : entry.bits.clone();
    }

    public boolean isCurrent(SquareKey key, int held, long gameTime) {
        Revision last = revisions.get(key);
        return last != null && last.number() == held && gameTime - last.checkedAt() < REVISION_TICKS;
    }

    public int revision(SquareKey key, int stamp, long gameTime) {
        Revision old = revisions.get(key);
        int number = old == null ? 1 : old.stamp() == stamp ? old.number() : old.number() + 1;
        revisions.put(key, new Revision(number, stamp, gameTime));
        return number;
    }

    public static boolean isSet(long[] bits, int index) {
        return (bits[index / Long.SIZE] & 1L << (index % Long.SIZE)) != 0;
    }

    private static int count(long[] bits) {
        int count = 0;
        for (long word : bits) count += Long.bitCount(word);
        return count;
    }

    public Collection<BookDrill> drills() {
        return Collections.unmodifiableCollection(drills.values());
    }

    @Nullable
    public BookDrill drill(GlobalPos pos) {
        return drills.get(pos);
    }

    public boolean putDrill(BookDrill drill) {
        if (!drills.containsKey(drill.pos()) && drills.size() >= TConfigs.server().compendium.maxDrills.get())
            return false;
        if (!drill.equals(drills.put(drill.pos(), drill))) setDirty();
        return true;
    }

    @Nullable
    public BookDrill removeDrill(GlobalPos pos) {
        BookDrill drill = drills.remove(pos);
        if (drill != null) setDirty();
        return drill;
    }

    public Collection<BookClaim> claims() {
        return Collections.unmodifiableCollection(claims.values());
    }

    @Nullable
    public BookClaim claim(BookKey key) {
        return claims.get(key);
    }

    public void putClaim(BookClaim claim) {
        if (claim.equals(claims.put(claim.key(), claim))) return;
        Iterator<BookClaim> all = claims.values().iterator();
        while (claims.size() > MAX_CLAIMS && all.hasNext()) {
            if (all.next().closed()) all.remove();
        }
        setDirty();
    }

    public boolean closeClaim(BookKey key) {
        BookClaim claim = claims.get(key);
        if (claim == null || claim.closed() || drills.values().stream().anyMatch(drill -> drill.claim().equals(key)))
            return false;
        claims.put(key, claim.withClosed(true));
        setDirty();
        return true;
    }

    public boolean startRefresh(long gameTime) {
        if (gameTime - refreshedAt < REFRESH_TICKS) return false;
        refreshedAt = gameTime;
        return true;
    }

    public CompoundTag viewTag() {
        CompoundTag tag = new CompoundTag();
        tag.put("upgrades", BookUpgrade.save(upgrades));
        tag.put("squares", BookTags.list(squares().stream().map(BookSquare::save).toList()));
        tag.put("areas", BookTags.list(areas.values().stream().map(BookArea::save).toList()));
        tag.put("drills", BookTags.list(drills.values().stream().map(BookDrill::save).toList()));
        tag.put("claims", BookTags.list(claims.values().stream().map(BookClaim::save).toList()));
        return tag;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt("version", VERSION);
        tag.putInt("next_id", nextId);
        tag.putInt("ore_generation", oreGeneration);
        tag.putBoolean("shared", shared);
        tag.put("upgrades", BookUpgrade.save(upgrades));
        tag.put("samples", BookTags.list(samples.values()));
        tag.put("maps", BookTags.list(maps.values().stream().map(map -> map.save(provider)).toList()));
        tag.put("areas", BookTags.list(areas.values().stream().map(BookArea::save).toList()));
        List<CompoundTag> assigned = new ArrayList<>();
        squareAreas.forEach((key, area) -> {
            CompoundTag square = key.save();
            square.putInt("area", area);
            assigned.add(square);
        });
        tag.put("square_areas", BookTags.list(assigned));
        List<CompoundTag> squares = new ArrayList<>();
        known.forEach((key, entry) -> {
            CompoundTag square = key.save();
            square.putLongArray("bits", entry.bits.clone());
            square.putLongArray("waiting", entry.waiting.clone());
            square.putLong("surveyed_at", entry.surveyedAt);
            squares.add(square);
        });
        tag.put("known", BookTags.list(squares));
        tag.put("drills", BookTags.list(drills.values().stream().map(BookDrill::save).toList()));
        tag.put("claims", BookTags.list(claims.values().stream().map(BookClaim::save).toList()));
        return tag;
    }

    private static CompendiumBook load(CompoundTag tag, HolderLookup.Provider provider) {
        if (tag.getInt("version") != VERSION) {
            throw new IllegalStateException("Compendium book was written by another version");
        }
        CompendiumBook book = new CompendiumBook();
        book.nextId = Math.max(1, tag.getInt("next_id"));
        book.shared = tag.getBoolean("shared");
        book.upgrades.addAll(BookUpgrade.load(tag));
        book.oreGeneration = tag.getInt("ore_generation");
        BookTags.forEach(tag, "samples", sample -> book.samples.put(sample.getInt("id"), sample));
        BookTags.forEach(tag, "maps", saved -> {
            BookMapItem map = BookMapItem.load(provider, saved);
            book.maps.put(map.id(), map);
        });
        BookTags.forEach(tag, "areas", saved -> {
            BookArea area = BookArea.load(saved);
            book.areas.put(area.id(), area);
        });
        BookTags.forEach(tag, "square_areas", square ->
                book.squareAreas.put(SquareKey.load(square), square.getInt("area")));
        BookTags.forEach(tag, "known", square -> {
            Known entry = new Known();
            copy(square.getLongArray("bits"), entry.bits);
            copy(square.getLongArray("waiting"), entry.waiting);
            entry.surveyedAt = square.getLong("surveyed_at");
            book.known.put(SquareKey.load(square), entry);
        });
        BookTags.forEach(tag, "drills", saved -> {
            BookDrill drill = BookDrill.load(saved);
            book.drills.put(drill.pos(), drill);
        });
        BookTags.forEach(tag, "claims", saved -> {
            BookClaim claim = BookClaim.load(saved);
            book.claims.put(claim.key(), claim);
        });
        return book;
    }

    private static void copy(long[] saved, long[] into) {
        System.arraycopy(saved, 0, into, 0, Math.min(saved.length, into.length));
    }
}
