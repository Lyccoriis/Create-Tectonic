package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.compendium.book.BookClaim;
import com.lycoris.tectonic.content.compendium.book.BookKey;
import com.lycoris.tectonic.content.compendium.book.BookView;
import com.lycoris.tectonic.content.compendium.book.ChunkFact;
import com.lycoris.tectonic.content.compendium.book.SquareData;
import com.lycoris.tectonic.content.compendium.book.SquareKey;
import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.material.MapColor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

final class SquareTextures {
    static final int SIZE = 128;
    static final int TOP = 0;
    static final int BOTTOM = 1;
    static final int WEST = 2;
    static final int EAST = 3;
    private static final int PIXELS = 4;
    private static final int PAINTS_PER_FRAME = 2;
    private static final int KEPT_TICKS = 200;
    private static final int PALE = 0xFFE8D6A8;
    private static final int[] SHADES = {180, 220, 255, 135};

    record Edge(int chunkX, int chunkZ, int side, long vein) {}

    static final class Tile {
        private final ResourceLocation id;
        private final DynamicTexture texture = new DynamicTexture(SIZE, SIZE, false);
        private int stamp;
        private boolean painted;
        private int used;
        final List<Edge> edges = new ArrayList<>();

        private Tile(ResourceLocation id) {
            this.id = id;
        }

        ResourceLocation id() {
            return id;
        }

        boolean painted() {
            return painted;
        }

        NativeImage pixels() {
            return texture.getPixels();
        }
    }

    private static int made;

    private final Supplier<BookView> view;
    private final IntSupplier mode;
    private final Map<SquareKey, Tile> tiles = new HashMap<>();
    private int ticks;
    private int budget;

    SquareTextures(Supplier<BookView> view, IntSupplier mode) {
        this.view = view;
        this.mode = mode;
    }

    void frame() {
        budget = PAINTS_PER_FRAME;
    }

    Tile get(SquareKey key, int stamp) {
        Tile tile = tiles.computeIfAbsent(key, square -> {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID,
                    "compendium_square/" + made++);
            Tile fresh = new Tile(id);
            Minecraft.getInstance().getTextureManager().register(id, fresh.texture);
            return fresh;
        });
        tile.used = ticks;
        SquareData data = view.get().square(key);
        int wanted = Objects.hash(stamp, data == null ? -1 : data.revision());
        if ((!tile.painted || tile.stamp != wanted) && budget > 0) {
            budget--;
            paint(key, tile, data);
            tile.stamp = wanted;
            tile.painted = true;
        }
        return tile;
    }

    void tick() {
        ticks++;
        tiles.values().removeIf(tile -> {
            if (ticks - tile.used < KEPT_TICKS) return false;
            Minecraft.getInstance().getTextureManager().release(tile.id);
            return true;
        });
    }

    void close() {
        tiles.values().forEach(tile -> Minecraft.getInstance().getTextureManager().release(tile.id));
        tiles.clear();
    }

    private void paint(SquareKey key, Tile tile, @Nullable SquareData data) {
        tile.edges.clear();
        Long2ObjectMap<ChunkFact> facts = view.get().facts(key.dimension());
        NativeImage image = tile.texture.getPixels();
        byte[] land = data == null ? new byte[0] : data.land();
        for (int cz = 0; cz < SquareKey.CHUNKS; cz++) {
            for (int cx = 0; cx < SquareKey.CHUNKS; cx++) {
                int chunkX = key.firstChunkX() + cx;
                int chunkZ = key.firstChunkZ() + cz;
                ChunkFact fact = facts.get(ChunkPos.asLong(chunkX, chunkZ));
                if (mode.getAsInt() == 1) {
                    paintHeat(image, key, facts, cx, cz);
                } else {
                    paintChunk(image, key, land, fact, cx, cz);
                }
                if (fact == null || fact.ore().isEmpty()) continue;
                long vein = ChunkPos.asLong(fact.motherX(), fact.motherZ());
                edge(tile, facts, chunkX, chunkZ, TOP, ChunkPos.asLong(chunkX, chunkZ - 1), vein);
                edge(tile, facts, chunkX, chunkZ, BOTTOM, ChunkPos.asLong(chunkX, chunkZ + 1), vein);
                edge(tile, facts, chunkX, chunkZ, WEST, ChunkPos.asLong(chunkX - 1, chunkZ), vein);
                edge(tile, facts, chunkX, chunkZ, EAST, ChunkPos.asLong(chunkX + 1, chunkZ), vein);
            }
        }
        tile.texture.upload();
    }

    private static void edge(Tile tile, Long2ObjectMap<ChunkFact> facts, int chunkX, int chunkZ, int side,
                             long neighbor, long vein) {
        ChunkFact other = facts.get(neighbor);
        if (other != null && !other.ore().isEmpty()
                && ChunkPos.asLong(other.motherX(), other.motherZ()) == vein) return;
        tile.edges.add(new Edge(chunkX, chunkZ, side, vein));
    }

    private void paintChunk(NativeImage image, SquareKey key, byte[] land, @Nullable ChunkFact fact, int cx, int cz) {
        byte[] survey = fact == null ? null
                : SurveyColorCache.get(key.dimension(), key.firstChunkX() + cx, key.firstChunkZ() + cz);
        boolean plain = mode.getAsInt() == CompendiumViewState.NO_VIEW;
        int ore = plain || fact == null || fact.ore().isEmpty() ? 0 : oreColor(key, fact);
        for (int j = 0; j < PIXELS; j++) {
            for (int i = 0; i < PIXELS; i++) {
                int x = cx * PIXELS + i;
                int y = cz * PIXELS + j;
                int color = 0;
                if (survey != null && survey.length >= 256) color = mapColor(survey[(j * 4 + 2) * 16 + i * 4 + 2]);
                if (color == 0 && land.length >= 4096) color = mapColor(land[y / 2 * 64 + x / 2]);
                if (color == 0) color = PALE;
                if (fact == null && !plain) color = mix(color, PALE, 0.62f);
                if (ore != 0) color = mix(color, ore, 0.72f);
                put(image, x, y, color);
            }
        }
    }

    private static void paintHeat(NativeImage image, SquareKey key, Long2ObjectMap<ChunkFact> facts, int cx, int cz) {
        float noise = TConfigs.client().fullscreenMap.heatmapNoiseStrength.get().floatValue();
        for (int j = 0; j < PIXELS; j++) {
            for (int i = 0; i < PIXELS; i++) {
                double chunkX = key.firstChunkX() + cx + (i + 0.5) / PIXELS;
                double chunkZ = key.firstChunkZ() + cz + (j + 0.5) / PIXELS;
                put(image, cx * PIXELS + i, cz * PIXELS + j, HeatColors.sample(facts, chunkX, chunkZ, noise));
            }
        }
    }

    static void put(NativeImage image, int x, int y, int color) {
        image.setPixelRGBA(x, y, color & 0xFF00FF00 | (color & 0xFF) << 16 | color >> 16 & 0xFF);
    }

    private int oreColor(SquareKey key, ChunkFact fact) {
        return switch (mode.getAsInt()) {
            case 0 -> OreLook.of(fact.ore()).color();
            default -> {
                BookKey vein = new BookKey(key.dimension(), fact.motherX(), fact.motherZ());
                BookClaim claim = view.get().claims().get(vein);
                float left = fact.reserve() > 0 ? 1 : 0;
                if (claim != null && claim.capacity() > 0) left = claim.reserve() / (float) claim.capacity();
                yield AreaMap.ramp(left);
            }
        };
    }

    private static int mapColor(byte raw) {
        int packed = raw & 0xFF;
        if (packed >> 2 == 0) return 0;
        MapColor color = MapColor.byId(packed >> 2);
        if (color == MapColor.NONE) return 0;
        int shade = SHADES[packed & 3];
        return 0xFF000000 | (color.col >> 16 & 0xFF) * shade / 255 << 16 | (color.col >> 8 & 0xFF) * shade / 255 << 8
                | (color.col & 0xFF) * shade / 255;
    }

    static int mix(int from, int to, float amount) {
        int red = (int) ((from >> 16 & 0xFF) * (1 - amount) + (to >> 16 & 0xFF) * amount);
        int green = (int) ((from >> 8 & 0xFF) * (1 - amount) + (to >> 8 & 0xFF) * amount);
        int blue = (int) ((from & 0xFF) * (1 - amount) + (to & 0xFF) * amount);
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }
}
