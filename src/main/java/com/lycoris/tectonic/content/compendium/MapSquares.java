package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.content.compendium.book.SquareKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.ArrayList;
import java.util.List;

final class MapSquares {
    static final int MIN_ZOOM = 2;
    private static final int MAP_PIXELS = 128;
    private static final int LAND_PIXELS = 64;
    private static final int DRAWN_PART = 8;
    private static final int FIRST_DRAWN_COLOR = 4;

    private MapSquares() {}

    static List<SquareKey> drawn(MapItemSavedData map) {
        ResourceLocation dimension = map.dimension.location();
        int across = 1 << (map.scale - MIN_ZOOM);
        int side = MAP_PIXELS / across;
        int left = map.centerX - (MAP_PIXELS / 2 << map.scale) >> 4;
        int top = map.centerZ - (MAP_PIXELS / 2 << map.scale) >> 4;
        List<SquareKey> squares = new ArrayList<>();
        for (int i = 0; i < across; i++) {
            for (int j = 0; j < across; j++) {
                int drawn = 0;
                for (int x = i * side; x < (i + 1) * side; x++) {
                    for (int z = j * side; z < (j + 1) * side; z++) {
                        if ((map.colors[x + z * MAP_PIXELS] & 0xFF) >= FIRST_DRAWN_COLOR) drawn++;
                    }
                }
                if (drawn * DRAWN_PART >= side * side) squares.add(SquareKey.of(dimension,
                        left + i * SquareKey.CHUNKS, top + j * SquareKey.CHUNKS));
            }
        }
        return squares;
    }

    static byte[] land(MapItemSavedData map, SquareKey square) {
        int side = MAP_PIXELS >> (map.scale - MIN_ZOOM);
        int offsetX = (square.firstChunkX() << 4) - (map.centerX - (MAP_PIXELS / 2 << map.scale)) >> map.scale;
        int offsetZ = (square.firstChunkZ() << 4) - (map.centerZ - (MAP_PIXELS / 2 << map.scale)) >> map.scale;
        byte[] land = new byte[LAND_PIXELS * LAND_PIXELS];
        for (int u = 0; u < LAND_PIXELS; u++) {
            for (int v = 0; v < LAND_PIXELS; v++) {
                int x = offsetX + u * side / LAND_PIXELS;
                int z = offsetZ + v * side / LAND_PIXELS;
                if (x >= 0 && x < MAP_PIXELS && z >= 0 && z < MAP_PIXELS)
                    land[u + v * LAND_PIXELS] = map.colors[x + z * MAP_PIXELS];
            }
        }
        return land;
    }
}
