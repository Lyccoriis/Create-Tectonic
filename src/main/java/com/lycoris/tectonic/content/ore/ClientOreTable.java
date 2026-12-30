package com.lycoris.tectonic.content.ore;

import java.util.List;

public final class ClientOreTable {
    private static volatile OreTable table = OreTable.EMPTY;

    private ClientOreTable() {}

    public static void receive(List<OreDefinition> defs) {
        table = new OreTable(defs);
    }

    public static void clear() {
        table = OreTable.EMPTY;
    }

    public static OreTable get() {
        return table.isEmpty() ? OreTable.server() : table;
    }
}
