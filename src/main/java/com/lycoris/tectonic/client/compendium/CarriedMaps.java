package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.book.SquareKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

final class CarriedMaps {
    private static final int MIN_ZOOM = 2;
    private static final int MAP_PIXELS = 128;
    private static final int DRAWN_PART = 8;
    private static final int FIRST_DRAWN_COLOR = 4;

    record Carried(int slot, String where, boolean tooSmall, int opens, List<SquareKey> squares) {}

    private final CompendiumScreen screen;
    private final List<Carried> list = new ArrayList<>();

    CarriedMaps(CompendiumScreen screen) {
        this.screen = screen;
    }

    List<Carried> list() {
        return list;
    }

    @Nullable
    Carried covering(SquareKey square) {
        Carried small = null;
        for (Carried map : list) {
            if (!map.squares.contains(square)) continue;
            if (!map.tooSmall) return map;
            small = map;
        }
        return small;
    }

    void scan() {
        list.clear();
        LocalPlayer player = Minecraft.getInstance().player;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!(stack.getItem() instanceof MapItem)) continue;
            MapItemSavedData map = MapItem.getSavedData(stack, player.level());
            if (map != null) list.add(carried(slot, map, player));
        }
    }

    private Carried carried(int slot, MapItemSavedData map, LocalPlayer player) {
        boolean tooSmall = map.scale < MIN_ZOOM;
        MapDecoration marker = marker(map);
        if (marker == null) return new Carried(slot, Lang.tr("atlas.elsewhere"), tooSmall, -1, List.of());
        int size = MAP_PIXELS << map.scale;
        int centerX = snap(player.getX() - marker.x() / 2.0 * (1 << map.scale), size);
        int centerZ = snap(player.getZ() - marker.y() / 2.0 * (1 << map.scale), size);
        String where = Math.abs(player.getX() - centerX) <= size / 2.0 && Math.abs(player.getZ() - centerZ) <= size / 2.0
                ? Lang.tr("atlas.standing") : Lang.distance(centerX - player.getX(), centerZ - player.getZ());
        if (tooSmall) return new Carried(slot, where, true, 0, List.of());
        List<SquareKey> squares = drawn(map, centerX, centerZ, player.level().dimension().location());
        int opens = (int) squares.stream().filter(square -> !screen.view().squares().containsKey(square)).count();
        return new Carried(slot, where, false, opens, squares);
    }

    @Nullable
    private static MapDecoration marker(MapItemSavedData map) {
        MapDecoration found = null;
        for (MapDecoration decoration : map.getDecorations()) {
            if (!decoration.type().equals(MapDecorationTypes.PLAYER)) continue;
            if (found != null) return null;
            found = decoration;
        }
        return found;
    }

    private static int snap(double guess, int size) {
        return (int) Math.round((guess + 64 - size / 2) / size) * size + size / 2 - 64;
    }

    private static List<SquareKey> drawn(MapItemSavedData map, int centerX, int centerZ, ResourceLocation dimension) {
        int across = 1 << (map.scale - MIN_ZOOM);
        int side = MAP_PIXELS / across;
        int left = centerX - (MAP_PIXELS / 2 << map.scale) >> 4;
        int top = centerZ - (MAP_PIXELS / 2 << map.scale) >> 4;
        List<SquareKey> squares = new ArrayList<>();
        for (int i = 0; i < across; i++) {
            for (int j = 0; j < across; j++) {
                int drawn = 0;
                for (int x = i * side; x < (i + 1) * side; x++) {
                    for (int z = j * side; z < (j + 1) * side; z++) {
                        if ((map.colors[x + z * MAP_PIXELS] & 0xFF) >= FIRST_DRAWN_COLOR) drawn++;
                    }
                }
                if (drawn * DRAWN_PART >= side * side) {
                    squares.add(SquareKey.of(dimension, left + i * SquareKey.CHUNKS, top + j * SquareKey.CHUNKS));
                }
            }
        }
        return squares;
    }
}
