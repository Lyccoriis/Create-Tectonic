package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.book.BookClaim;
import com.lycoris.tectonic.content.compendium.book.BookDrill;
import com.lycoris.tectonic.content.compendium.book.BookKey;
import com.lycoris.tectonic.content.compendium.book.BookView;
import com.lycoris.tectonic.content.compendium.book.DrillState;
import com.lycoris.tectonic.content.drill.DrillStatus;
import com.lycoris.tectonic.content.ore.Grade;
import com.lycoris.tectonic.content.ore.names.VeinNameGenerator;
import net.minecraft.nbt.CompoundTag;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class BookData {
    record Reading(int x, int z, long day, String who, Grade grade, int yield) {}

    record Vein(BookKey key, String ore, String name, String biome, Grade best, int bestYield, int reserve,
                List<Reading> readings, List<CompoundTag> samples, CompoundTag noted) {
        String notes() {
            return noted.getString("notes");
        }

        long day() {
            return readings.getFirst().day();
        }

        int blockX() {
            return key.x() * 16 + 8;
        }

        int blockZ() {
            return key.z() * 16 + 8;
        }
    }

    static final int EMPTY_VEIN = 0;
    static final int BAD = 1;
    static final int DRY_SOON = 2;
    static final int RUNNING = 3;
    static final int IDLE = 4;
    static final int SPENT = 5;

    record Claim(BookClaim claim, String name, List<BookDrill> drills, int rank, String state, int color,
                 double perHour) {
        BookKey key() {
            return claim.key();
        }
    }

    final Map<BookKey, Vein> veins = new LinkedHashMap<>();
    final Map<BookKey, Claim> claims = new LinkedHashMap<>();
    final List<String> ores = new ArrayList<>();
    final Map<String, Integer> oreCounts = new HashMap<>();

    static boolean isBad(DrillStatus status) {
        return switch (status) {
            case BROKEN, FULL, DEPLETED, NO_HEAD, WRONG_TIER, WRONG_OUTPUT -> true;
            default -> false;
        };
    }

    static String oreOf(CompoundTag sample) {
        return sample.getString(sample.contains("ore_type") ? "ore_type" : "ore_type_prospected");
    }

    void rebuild(BookView view) {
        veins.clear();
        claims.clear();
        ores.clear();
        oreCounts.clear();
        Map<BookKey, List<CompoundTag>> groups = new HashMap<>();
        for (CompoundTag sample : view.samples()) {
            groups.computeIfAbsent(BookKey.groupOf(sample), key -> new ArrayList<>()).add(sample);
        }
        List<Vein> sorted = new ArrayList<>();
        groups.forEach((key, samples) -> sorted.add(vein(key, samples)));
        sorted.sort(Comparator.comparingLong(Vein::day).reversed().thenComparing(Vein::name));
        for (Vein vein : sorted) {
            veins.put(vein.key, vein);
            oreCounts.merge(vein.ore, 1, Integer::sum);
        }
        ores.addAll(oreCounts.keySet());
        ores.sort(Comparator.<String>comparingInt(oreCounts::get).reversed()
                .thenComparing(ore -> OreLook.of(ore).name()));

        Map<BookKey, List<BookDrill>> drills = new HashMap<>();
        for (BookDrill drill : view.drills().values()) {
            drills.computeIfAbsent(drill.claim(), key -> new ArrayList<>()).add(drill);
        }
        List<Claim> found = new ArrayList<>();
        for (BookClaim claim : view.claims().values()) {
            if (!claim.closed()) found.add(claim(claim, drills.getOrDefault(claim.key(), List.of())));
        }
        found.sort(Comparator.comparingInt(Claim::rank).thenComparing(Claim::name));
        found.forEach(claim -> claims.put(claim.key(), claim));
    }

    private Vein vein(BookKey key, List<CompoundTag> samples) {
        samples.sort(Comparator.comparingLong((CompoundTag sample) -> sample.getLong("day_collected")).reversed());
        List<Reading> readings = new ArrayList<>();
        CompoundTag noted = samples.getFirst();
        String name = "";
        Grade best = Grade.BARREN;
        int yield = -1;
        int reserve = 0;
        for (CompoundTag sample : samples) {
            Grade grade = Grade.byName(sample.getString("grade"));
            int percent = sample.contains("yield") ? sample.getInt("yield") : -1;
            readings.add(new Reading(sample.getInt("chunk_x"), sample.getInt("chunk_z"),
                    sample.getLong("day_collected"), sample.getString("collector"), grade, percent));
            if (grade.compareTo(best) > 0) best = grade;
            yield = Math.max(yield, percent);
            reserve = Math.max(reserve, sample.getInt("reserve"));
            if (name.isEmpty()) name = sample.getString("custom_name");
            if (noted.getString("notes").isEmpty() && !sample.getString("notes").isEmpty()) noted = sample;
        }
        CompoundTag newest = samples.getFirst();
        String ore = oreOf(newest);
        if (name.isEmpty()) name = newest.getString("vein_name");
        if (name.isEmpty()) name = VeinNameGenerator.generate(ore, key.x(), key.z());
        return new Vein(key, ore, name, newest.getString("biome"), best, yield, reserve, readings, samples, noted);
    }

    private Claim claim(BookClaim claim, List<BookDrill> drills) {
        Vein vein = veins.get(claim.key());
        String name = vein != null ? vein.name
                : VeinNameGenerator.generate(claim.ore(), claim.motherX(), claim.motherZ());
        double perHour = 0;
        BookDrill bad = null;
        for (BookDrill drill : drills) {
            if (drill.state() != DrillState.GONE) perHour += drill.perHour();
            if (bad == null && drill.state() != DrillState.GONE && isBad(drill.status())) bad = drill;
        }
        int left = claim.reserve();
        if (left <= 0) {
            return drills.isEmpty()
                    ? new Claim(claim, name, drills, SPENT, Lang.tr("claim.used_up"), Sheet.FADE, perHour)
                    : new Claim(claim, name, drills, EMPTY_VEIN, Lang.tr("claim.vein_empty"), Sheet.RED, perHour);
        }
        if (bad != null) return new Claim(claim, name, drills, BAD, status(bad.status()), Sheet.RED, perHour);
        if (drills.isEmpty()) {
            return new Claim(claim, name, drills, IDLE, Lang.tr("claim.no_drills"), Sheet.FADE, perHour);
        }
        if (perHour > 0 && left / perHour < 24) {
            return new Claim(claim, name, drills, DRY_SOON, Lang.tr("claim.left", Lang.hours(left / perHour)),
                    Sheet.AMBER, perHour);
        }
        return new Claim(claim, name, drills, RUNNING, Lang.tr("claim.left", Lang.number(left)), Sheet.GREEN,
                perHour);
    }

    static String status(DrillStatus status) {
        return Lang.tr("status." + status.name().toLowerCase(Locale.ROOT));
    }

    @Nullable
    Vein vein(@Nullable BookKey key) {
        return key == null ? null : veins.get(key);
    }
}
