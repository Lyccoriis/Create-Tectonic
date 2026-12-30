package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.book.BookKey;

import javax.annotation.Nullable;

record Loc(Kind kind, int index, @Nullable BookKey vein) {
    enum Kind { INDEX, NOTES, VEIN, ATLAS, MAP, CLAIMS }

    static Loc of(Kind kind, int index) {
        return new Loc(kind, index, null);
    }

    static Loc vein(BookKey key) {
        return new Loc(Kind.VEIN, 0, key);
    }

    Kind chapter() {
        if (kind == Kind.VEIN) return Kind.NOTES;
        return kind == Kind.ATLAS ? Kind.MAP : kind;
    }
}
