package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.book.BookArea;
import com.lycoris.tectonic.content.compendium.book.BookKey;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class Pages {
    static final int INDEX_ROWS = 8;
    static final int NOTES_ROWS = 14;
    static final int ATLAS_ROWS = 6;
    static final int CLAIM_ROWS = 6;

    private final CompendiumScreen screen;

    Pages(CompendiumScreen screen) {
        this.screen = screen;
    }

    static int count(int items, int perPage) {
        return Math.max(1, (items + perPage - 1) / perPage);
    }

    List<BookArea> areas() {
        List<BookArea> areas = new ArrayList<>(screen.view().areas().values());
        areas.sort(Comparator.comparingInt(BookArea::order).thenComparingInt(BookArea::id));
        return areas;
    }

    private int indexPages() {
        int extra = screen.data().ores.size() - INDEX_ROWS;
        return extra <= 0 ? 1 : 1 + count(extra, INDEX_ROWS * 2);
    }

    List<Loc> spreads() {
        List<Loc> spreads = new ArrayList<>();
        add(spreads, Loc.Kind.INDEX, indexPages());
        if (screen.hasNotes()) {
            add(spreads, Loc.Kind.NOTES, count(NotesSpread.list(screen).size(), NOTES_ROWS));
            screen.data().veins.keySet().forEach(key -> spreads.add(Loc.vein(key)));
        }
        List<BookArea> areas = areas();
        add(spreads, Loc.Kind.ATLAS, count(areas.size(), ATLAS_ROWS));
        areas.forEach(area -> spreads.add(Loc.of(Loc.Kind.MAP, area.id())));
        if (screen.hasClaims()) {
            add(spreads, Loc.Kind.CLAIMS, count(ClaimsSpread.list(screen).size(), CLAIM_ROWS));
        }
        return spreads;
    }

    private static void add(List<Loc> spreads, Loc.Kind kind, int pages) {
        for (int i = 0; i < pages; i++) spreads.add(Loc.of(kind, i));
    }

    int number(Loc loc) {
        int spread = 0;
        if (loc.kind() == Loc.Kind.INDEX) return loc.index() * 2 + 1;
        spread += indexPages();
        if (loc.kind() == Loc.Kind.NOTES) return (spread + loc.index()) * 2 + 1;
        BookData data = screen.data();
        if (screen.hasNotes()) {
            spread += count(data.veins.size(), NOTES_ROWS);
            if (loc.kind() == Loc.Kind.VEIN) {
                int at = 0;
                for (BookKey key : data.veins.keySet()) {
                    if (key.equals(loc.vein())) break;
                    at++;
                }
                return (spread + at) * 2 + 1;
            }
            spread += data.veins.size();
        }
        if (loc.kind() == Loc.Kind.ATLAS) return (spread + loc.index()) * 2 + 1;
        List<BookArea> areas = areas();
        spread += count(areas.size(), ATLAS_ROWS);
        if (loc.kind() == Loc.Kind.MAP) {
            int at = 0;
            while (at < areas.size() && areas.get(at).id() != loc.index()) at++;
            return (spread + at) * 2 + 1;
        }
        spread += areas.size();
        return (spread + loc.index()) * 2 + 1;
    }
}
