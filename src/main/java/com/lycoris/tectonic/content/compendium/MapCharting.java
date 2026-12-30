package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.compendium.book.BookMapItem;
import com.lycoris.tectonic.content.compendium.book.CompendiumBook;
import com.lycoris.tectonic.content.compendium.book.SquareKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.List;

final class MapCharting {
    private MapCharting() {}

    static void chart(ServerPlayer player, CompendiumBook book, boolean openNew) {
        for (BookMapItem map : book.maps()) {
            if (!(map.stack().getItem() instanceof MapItem item)) continue;
            MapItemSavedData data = MapItem.getSavedData(map.stack(), player.level());
            if (data == null || data.locked || data.dimension != player.level().dimension()) continue;
            item.update(player.level(), player, data);
            if (!openNew) continue;
            List<SquareKey> more = MapSquares.drawn(data).stream().filter(square -> !book.isOpen(square)).toList();
            if (more.isEmpty()
                    || book.openSquareCount() + more.size() > TConfigs.server().compendium.maxSquares.get()) continue;
            book.openSquares(map, more);
        }
    }
}
