package com.lycoris.tectonic.content.compendium.book;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class BookView {
    private final Map<Integer, CompoundTag> samples = new LinkedHashMap<>();
    private final Map<SquareKey, BookSquare> squares = new LinkedHashMap<>();
    private final Map<Integer, BookArea> areas = new LinkedHashMap<>();
    private final Map<GlobalPos, BookDrill> drills = new LinkedHashMap<>();
    private final Map<BookKey, BookClaim> claims = new LinkedHashMap<>();
    private final Map<SquareKey, SquareData> squareData = new HashMap<>();
    private final Map<ResourceLocation, Long2ObjectOpenHashMap<ChunkFact>> facts = new HashMap<>();
    private Set<BookUpgrade> upgrades = EnumSet.noneOf(BookUpgrade.class);
    private int maxSquares = 256;
    private int maxDrills = 256;
    private int maxSamples = 512;
    private int revision;

    public List<CompoundTag> samples() {
        return new ArrayList<>(samples.values());
    }

    public Map<SquareKey, BookSquare> squares() {
        return squares;
    }

    public Map<Integer, BookArea> areas() {
        return areas;
    }

    public Map<GlobalPos, BookDrill> drills() {
        return drills;
    }

    public Map<BookKey, BookClaim> claims() {
        return claims;
    }

    public boolean has(BookUpgrade upgrade) {
        return upgrades.contains(upgrade);
    }

    public SquareData square(SquareKey key) {
        return squareData.get(key);
    }

    public Long2ObjectMap<ChunkFact> facts(ResourceLocation dimension) {
        return facts.computeIfAbsent(dimension, d -> new Long2ObjectOpenHashMap<>());
    }

    public int maxSquares() {
        return maxSquares;
    }

    public int maxDrills() {
        return maxDrills;
    }

    public int maxSamples() {
        return maxSamples;
    }

    public int revision() {
        return revision;
    }

    public void apply(CompoundTag data) {
        revision++;
        if (data.getBoolean("reset")) {
            samples.clear();
            squareData.clear();
            facts.clear();
        }
        if (data.contains("max_squares")) {
            maxSquares = data.getInt("max_squares");
            maxDrills = data.getInt("max_drills");
            maxSamples = data.getInt("max_samples");
        }
        if (data.contains("upgrades")) upgrades = BookUpgrade.load(data);
        BookTags.forEach(data, "samples", sample -> samples.put(sample.getInt("id"), sample));
        if (data.contains("removed_sample")) samples.remove(data.getInt("removed_sample"));
        if (data.contains("squares")) {
            squares.clear();
            BookTags.forEach(data, "squares", tag -> {
                BookSquare square = BookSquare.load(tag);
                squares.put(square.key(), square);
            });
            squareData.keySet().retainAll(squares.keySet());
        }
        if (data.contains("areas")) {
            areas.clear();
            BookTags.forEach(data, "areas", tag -> {
                BookArea area = BookArea.load(tag);
                areas.put(area.id(), area);
            });
        }
        if (data.contains("drills")) {
            drills.clear();
            BookTags.forEach(data, "drills", tag -> {
                BookDrill drill = BookDrill.load(tag);
                drills.put(drill.pos(), drill);
            });
        }
        if (data.contains("claims")) {
            claims.clear();
            BookTags.forEach(data, "claims", tag -> {
                BookClaim claim = BookClaim.load(tag);
                claims.put(claim.key(), claim);
            });
        }
        if (data.contains("square")) {
            CompoundTag square = data.getCompound("square");
            squareData.put(SquareKey.load(square),
                    new SquareData(square.getInt("revision"), square.getByteArray("land")));
        }
        if (data.contains("facts")) {
            Long2ObjectMap<ChunkFact> known = facts(ResourceLocation.parse(data.getString("dimension")));
            BookTags.forEach(data, "facts", fact ->
                    known.put(ChunkPos.asLong(fact.getInt("x"), fact.getInt("z")), ChunkFact.load(fact)));
        }
    }
}
