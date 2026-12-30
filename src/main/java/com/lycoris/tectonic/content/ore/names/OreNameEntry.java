package com.lycoris.tectonic.content.ore.names;

import java.util.List;

public class OreNameEntry {
    public final String item;
    public final List<String> prefixes;
    public final List<String> veinSuffixes;
    public final List<String> regionSuffixes;

    public OreNameEntry(String item,
                        List<String> prefixes,
                        List<String> veinSuffixes,
                        List<String> regionSuffixes) {
        this.item          = item;
        this.prefixes      = prefixes;
        this.veinSuffixes  = veinSuffixes;
        this.regionSuffixes = regionSuffixes;
    }
}