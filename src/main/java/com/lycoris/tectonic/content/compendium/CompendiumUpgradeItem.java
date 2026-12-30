package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import net.minecraft.world.item.Item;

public class CompendiumUpgradeItem extends Item {
    private final BookUpgrade upgrade;

    public CompendiumUpgradeItem(Properties properties, BookUpgrade upgrade) {
        super(properties);
        this.upgrade = upgrade;
    }

    public BookUpgrade upgrade() {
        return upgrade;
    }
}
