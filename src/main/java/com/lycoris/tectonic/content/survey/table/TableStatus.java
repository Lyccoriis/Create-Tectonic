package com.lycoris.tectonic.content.survey.table;

import java.util.Locale;

public enum TableStatus {
    NO_BOOK, NO_SAMPLE, EMPTY_BAG, BOOK_FULL, UPGRADE_KNOWN, UNREADABLE, READY;

    public String stepKey() {
        return "gui.goggles.table_step_" + name().toLowerCase(Locale.ROOT);
    }
}
