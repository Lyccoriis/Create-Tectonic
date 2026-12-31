package com.lycoris.tectonic.content.ore.gen;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.ore.OreDefinition;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class ReserveSavedData extends SavedData {
    private static final String NAME = "create_tectonic_ore_reserves";
    private static final long TICKS_PER_DAY = 24000;

    private final Long2ObjectOpenHashMap<Used> used = new Long2ObjectOpenHashMap<>();

    private int generation;

    private record Used(String ore, int amount, long lastDrain) {}

    public static ReserveSavedData get(ServerLevel level) {
        Factory<ReserveSavedData> factory = new Factory<>(ReserveSavedData::new,
                (tag, provider) -> load(tag, level.getGameTime()), null);
        return level.getDataStorage().computeIfAbsent(factory, NAME);
    }

    public int used(long key, OreDefinition ore, int pool, long now) {
        Used entry = used.get(key);
        if (entry == null || !entry.ore.equals(ore.id().toString())) return 0;
        return pool - regrown(ore, Math.max(0, pool - entry.amount), pool, now - entry.lastDrain);
    }

    private static int regrown(OreDefinition ore, int stored, int pool, long elapsed) {
        int percent = ore.regrowthPercent() < 0 ? TConfigs.server().oreGen.regrowthPercent.get() : Math.min(100, ore.regrowthPercent());
        int days = ore.regrowthDays() < 0 ? TConfigs.server().oreGen.regrowthDays.get() : ore.regrowthDays();
        long floor = (long) pool * percent / 100;
        if (stored >= floor) return stored;
        long duration = days * TICKS_PER_DAY;
        long gained = floor * Math.clamp(elapsed, 0, duration) / duration;
        return (int) Math.min(floor, stored + gained);
    }

    public void setUsed(long key, OreDefinition ore, int amount, long now) {
        if (amount == 0) {
            used.remove(key);
        } else {
            used.put(key, new Used(ore.id().toString(), amount, now));
        }
        setDirty();
    }

    public int clearUsed() {
        int count = used.size();
        if (count > 0) {
            used.clear();
            setDirty();
        }
        return count;
    }

    public int generation() {
        return generation;
    }

    public void nextGeneration() {
        generation++;
        setDirty();
    }

    private static ReserveSavedData load(CompoundTag tag, long now) {
        ReserveSavedData data = new ReserveSavedData();
        data.generation = tag.getInt("generation");
        ListTag entries = tag.getList("entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            if (!entry.contains("k", Tag.TAG_LONG) || !entry.contains("o", Tag.TAG_STRING)
                    || !entry.contains("u", Tag.TAG_INT)) continue;
            boolean timed = entry.contains("t", Tag.TAG_LONG);
            if (!timed) data.setDirty();
            data.used.put(entry.getLong("k"), new Used(entry.getString("o"), entry.getInt("u"),
                    timed ? entry.getLong("t") : now));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag entries = new ListTag();
        used.long2ObjectEntrySet().forEach(e -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("k", e.getLongKey());
            entry.putString("o", e.getValue().ore);
            entry.putInt("u", e.getValue().amount);
            entry.putLong("t", e.getValue().lastDrain);
            entries.add(entry);
        });
        tag.put("entries", entries);
        tag.putInt("generation", generation);
        return tag;
    }
}
