package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.BookSquareRequestPacket;
import com.lycoris.tectonic.content.compendium.CompendiumActionPacket;
import com.lycoris.tectonic.content.compendium.book.BookArea;
import com.lycoris.tectonic.content.compendium.book.BookDrill;
import com.lycoris.tectonic.content.compendium.book.BookKey;
import com.lycoris.tectonic.content.compendium.book.BookSquare;
import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import com.lycoris.tectonic.content.compendium.book.ChunkFact;
import com.lycoris.tectonic.content.compendium.book.SquareData;
import com.lycoris.tectonic.content.compendium.book.SquareKey;
import com.lycoris.tectonic.content.drill.DrillStatus;
import com.lycoris.tectonic.content.ore.names.VeinNameGenerator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

final class AreaMap {
    private static final int[] RAMP = {0xFFB22D23, 0xFFE28C28, 0xFFF0D650, 0xFF58A83E};
    private static final int REQUEST_TICKS = 100;
    private static final int REQUESTS_PER_TICK = 4;
    private static final int MARGIN = 24;
    private static final int MAX_ZOOM = 16;
    private static final int CLICK_SLOP = 2;
    private static final int MINI_ZOOM = 4;

    private record View(ResourceLocation dimension, double centerX, double centerZ, int zoom, int x, int y, int w,
                        int h, boolean mini) {
        int screenX(double chunk) {
            return (int) Math.round(x + w / 2.0 + (chunk - centerX) * zoom);
        }

        int screenZ(double chunk) {
            return (int) Math.round(y + h / 2.0 + (chunk - centerZ) * zoom);
        }

        int chunkX(int screen) {
            return (int) Math.floor((screen - x - w / 2.0) / zoom + centerX);
        }

        int chunkZ(int screen) {
            return (int) Math.floor((screen - y - h / 2.0) / zoom + centerZ);
        }

        boolean contains(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final CompendiumScreen screen;
    private final CarriedMaps carried;
    private final SquareTextures textures;
    private final Set<SquareKey> shown = new HashSet<>();
    private final Map<SquareKey, Integer> nextRequest = new HashMap<>();
    private final ItemStack mapIcon = new ItemStack(Items.FILLED_MAP);
    @Nullable private View full;
    @Nullable private ChunkPos selected;
    private boolean pressed;
    private double moved;
    private int mouseX;
    private int mouseY;
    private int ticks;

    AreaMap(CompendiumScreen screen) {
        this.screen = screen;
        this.carried = new CarriedMaps(screen);
        this.textures = new SquareTextures(screen::view, screen::mapMode);
        carried.scan();
    }

    static int ramp(float value) {
        float at = Math.clamp(value, 0, 1) * (RAMP.length - 1);
        int low = Math.min(RAMP.length - 2, (int) at);
        return SquareTextures.mix(RAMP[low], RAMP[low + 1], at - low);
    }

    CarriedMaps carried() {
        return carried;
    }

    void scanInventory() {
        carried.scan();
    }

    void tape(CarriedMaps.Carried map) {
        screen.send(CompendiumActionPacket.tapeMap(screen.containerId(), map.slot()));
    }

    void writeNote(ChunkPos chunk) {
        screen.send(CompendiumActionPacket.bookmark(screen.containerId(), dimension().toString(), chunk.x, chunk.z));
    }

    ResourceLocation dimension() {
        BookArea area = screen.view().areas().get(screen.state.area);
        return area != null ? area.dimension() : Minecraft.getInstance().player.level().dimension().location();
    }

    @Nullable
    ChunkPos selected() {
        return selected;
    }

    @Nullable
    BookSquare selectedSquare() {
        return selected == null ? null
                : screen.view().squares().get(SquareKey.of(dimension(), selected.x, selected.z));
    }

    void leave() {
        selected = null;
        pressed = false;
        full = null;
    }

    Optional<Integer> areaHere() {
        LocalPlayer player = Minecraft.getInstance().player;
        BookSquare square = screen.view().squares().get(SquareKey.of(player.level().dimension().location(),
                player.chunkPosition().x, player.chunkPosition().z));
        return Optional.ofNullable(square).map(BookSquare::area);
    }

    void home() {
        LocalPlayer player = Minecraft.getInstance().player;
        areaHere().ifPresent(area -> screen.state.cameras.put(area,
                new double[]{player.getX() / 16, player.getZ() / 16}));
    }

    void show(ResourceLocation dimension, int chunkX, int chunkZ) {
        BookSquare square = screen.view().squares().get(SquareKey.of(dimension, chunkX, chunkZ));
        if (square == null) {
            screen.say(Lang.tr("toast.no_map"));
            return;
        }
        screen.state.cameras.put(square.area(), new double[]{chunkX + 0.5, chunkZ + 0.5});
        screen.turn(Loc.of(Loc.Kind.MAP, square.area()));
    }

    void zoom(boolean closer) {
        screen.state.zoom = Math.clamp(closer ? screen.state.zoom * 2 : screen.state.zoom / 2, 1, MAX_ZOOM);
    }

    boolean wheel(int x, int y, boolean closer) {
        if (screen.state.loc.kind() != Loc.Kind.MAP || full == null || !full.contains(x, y)) return false;
        zoom(closer);
        return true;
    }

    boolean drag(double x, double y) {
        if (!pressed || full == null) return false;
        moved += Math.abs(x) + Math.abs(y);
        double[] camera = camera(screen.state.loc.index());
        camera[0] -= x / screen.state.zoom;
        camera[1] -= y / screen.state.zoom;
        clamp(screen.state.loc.index(), camera);
        return true;
    }

    boolean release(int x, int y) {
        if (!pressed) return false;
        pressed = false;
        if (moved > CLICK_SLOP || full == null || !full.contains(x, y)) return false;
        View view = view(screen.state.loc.index(), full.x, full.y, full.w, full.h);
        selected = new ChunkPos(view.chunkX(x), view.chunkZ(y));
        ChunkFact fact = screen.view().facts(view.dimension).get(selected.toLong());
        if (fact != null && !fact.ore().isEmpty()) {
            screen.state.vein = new BookKey(view.dimension, fact.motherX(), fact.motherZ());
            if (Screen.hasControlDown()) writeNote(selected);
        }
        return true;
    }

    void full(Sheet sheet, int area, int x, int y, int w, int h) {
        full = view(area, x, y, w, h);
        if (selected == null) selected = firstSelection(area);
        sheet.live(x, y, w, h, () -> {
            pressed = true;
            moved = 0;
        }, () -> moved > CLICK_SLOP && pressed ? null : tooltip(view(area, x, y, w, h)), (g, over) -> {
            textures.frame();
            View view = view(area, x, y, w, h);
            draw(g, view);
        });
    }

    void mini(Sheet sheet, BookKey vein, int x, int y, int w, int h) {
        View view = new View(vein.dimension(), vein.x() + 0.5, vein.z() + 0.5, MINI_ZOOM, x, y, w, h, true);
        sheet.area(x, y, w, h, () -> {
            screen.state.zoom = MINI_ZOOM;
            show(vein.dimension(), vein.x(), vein.z());
        }, Lang.tr("vein.open_map"), (g, over) -> {
            textures.frame();
            draw(g, view);
        });
    }

    void tick() {
        ticks++;
        textures.tick();
        int sent = 0;
        for (SquareKey square : shown) {
            if (sent == REQUESTS_PER_TICK) break;
            if (ticks < nextRequest.getOrDefault(square, 0)) continue;
            nextRequest.put(square, ticks + REQUEST_TICKS);
            request(square);
            sent++;
        }
        shown.clear();
    }

    void close() {
        textures.close();
    }

    private void request(SquareKey square) {
        long[] held = new long[BookSquareRequestPacket.COLOR_WORDS];
        for (int index = 0; index < held.length * Long.SIZE; index++) {
            int x = square.firstChunkX() + index % SquareKey.CHUNKS;
            int z = square.firstChunkZ() + index / SquareKey.CHUNKS;
            if (SurveyColorCache.get(square.dimension(), x, z) != null) {
                held[index / Long.SIZE] |= 1L << (index % Long.SIZE);
            }
        }
        SquareData data = screen.view().square(square);
        screen.send(new BookSquareRequestPacket(screen.containerId(), square,
                data == null ? -1 : data.revision(), held));
    }

    private View view(int area, int x, int y, int w, int h) {
        BookArea known = screen.view().areas().get(area);
        ResourceLocation dimension = known != null ? known.dimension()
                : Minecraft.getInstance().player.level().dimension().location();
        double[] camera = camera(area);
        return new View(dimension, camera[0], camera[1], screen.state.zoom, x, y, w, h, false);
    }

    private double[] camera(int area) {
        double[] camera = screen.state.cameras.get(area);
        if (camera != null) return camera;
        LocalPlayer player = Minecraft.getInstance().player;
        if (areaHere().filter(here -> here == area).isPresent()) {
            camera = new double[]{player.getX() / 16, player.getZ() / 16};
        } else {
            double x = 0;
            double z = 0;
            int count = 0;
            for (BookSquare square : screen.view().squares().values()) {
                if (square.area() != area) continue;
                x += square.key().firstChunkX() + SquareKey.CHUNKS / 2;
                z += square.key().firstChunkZ() + SquareKey.CHUNKS / 2;
                count++;
            }
            if (count == 0) return new double[]{player.getX() / 16, player.getZ() / 16};
            camera = new double[]{x / count, z / count};
        }
        screen.state.cameras.put(area, camera);
        return camera;
    }

    private void clamp(int area, double[] camera) {
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BookSquare square : screen.view().squares().values()) {
            if (square.area() != area) continue;
            minX = Math.min(minX, square.key().firstChunkX());
            minZ = Math.min(minZ, square.key().firstChunkZ());
            maxX = Math.max(maxX, square.key().firstChunkX() + SquareKey.CHUNKS);
            maxZ = Math.max(maxZ, square.key().firstChunkZ() + SquareKey.CHUNKS);
        }
        if (minX > maxX) return;
        camera[0] = Math.clamp(camera[0], minX - MARGIN, maxX + MARGIN);
        camera[1] = Math.clamp(camera[1], minZ - MARGIN, maxZ + MARGIN);
    }

    @Nullable
    private ChunkPos firstSelection(int area) {
        LocalPlayer player = Minecraft.getInstance().player;
        BookKey vein = screen.state.vein;
        if (vein != null && inArea(area, vein.dimension(), vein.x(), vein.z())) return new ChunkPos(vein.x(), vein.z());
        if (areaHere().filter(here -> here == area).isPresent()) return player.chunkPosition();
        for (BookSquare square : screen.view().squares().values()) {
            if (square.area() != area) continue;
            return new ChunkPos(square.key().firstChunkX() + SquareKey.CHUNKS / 2,
                    square.key().firstChunkZ() + SquareKey.CHUNKS / 2);
        }
        return null;
    }

    private boolean inArea(int area, ResourceLocation dimension, int chunkX, int chunkZ) {
        BookSquare square = screen.view().squares().get(SquareKey.of(dimension, chunkX, chunkZ));
        return square != null && square.area() == area;
    }

    @Nullable
    private String tooltip(View view) {
        if (!view.contains(mouseX, mouseY)) return null;
        int x = view.chunkX(mouseX);
        int z = view.chunkZ(mouseY);
        SquareKey square = SquareKey.of(view.dimension, x, z);
        if (!screen.view().squares().containsKey(square)) {
            CarriedMaps.Carried map = carried.covering(square);
            if (map == null) return Lang.tr("map.tip.no_map");
            return Lang.tr(map.tooSmall() ? "map.tip.small" : "map.tip.carried");
        }
        ChunkFact fact = screen.view().facts(view.dimension).get(ChunkPos.asLong(x, z));
        if (fact == null) return Lang.tr("map.tip.unsurveyed");
        if (fact.ore().isEmpty()) return Lang.tr("map.tip.no_ore", x, z);
        BookData.Vein vein = screen.data().vein(new BookKey(view.dimension, fact.motherX(), fact.motherZ()));
        String name = vein != null ? vein.name()
                : VeinNameGenerator.generate(fact.ore(), fact.motherX(), fact.motherZ()).getString();
        if (!screen.has(BookUpgrade.ASSAY_LEDGER)) return name;
        return Lang.tr("map.tip.vein", name, Math.round(fact.yieldChance() * 100));
    }

    private void draw(GuiGraphics g, View view) {
        if (!view.mini) {
            Minecraft minecraft = Minecraft.getInstance();
            mouseX = screen.bookX(minecraft.mouseHandler.xpos() * minecraft.getWindow().getGuiScaledWidth()
                    / minecraft.getWindow().getScreenWidth());
            mouseY = screen.bookY(minecraft.mouseHandler.ypos() * minecraft.getWindow().getGuiScaledHeight()
                    / minecraft.getWindow().getScreenHeight());
        }
        screen.clip(g, view.x, view.y, view.w, view.h);
        g.drawManaged(() -> {
            g.fill(view.x, view.y, view.x + view.w, view.y + view.h, 0xFF6B6B4F);
            for (int i = 0; i < view.w; i += 8) {
                for (int j = 0; j < view.h; j += 8) {
                    if ((i + j) / 8 % 2 == 1) g.fill(view.x + i, view.y + j, view.x + i + 8, view.y + j + 8, 0xFF666648);
                }
            }
        });
        squares(g, view);
        marks(g, view);
        g.disableScissor();
    }

    private void squares(GuiGraphics g, View view) {
        ResourceLocation dimension = view.dimension;
        SquareKey first = SquareKey.of(dimension, view.chunkX(view.x), view.chunkZ(view.y));
        SquareKey last = SquareKey.of(dimension, view.chunkX(view.x + view.w), view.chunkZ(view.y + view.h));
        int stamp = Objects.hash(screen.mapMode(), SurveyColorCache.version(), screen.view().facts(dimension).size(),
                screen.view().claims().hashCode());
        for (int sx = first.x(); sx <= last.x(); sx++) {
            for (int sz = first.z(); sz <= last.z(); sz++) {
                SquareKey key = new SquareKey(dimension, sx, sz);
                int x = view.screenX(key.firstChunkX());
                int y = view.screenZ(key.firstChunkZ());
                int side = SquareKey.CHUNKS * view.zoom;
                if (screen.view().squares().containsKey(key)) {
                    open(g, view, key, stamp, x, y, side);
                } else {
                    blank(g, view, key, x, y, side);
                }
            }
        }
    }

    private void open(GuiGraphics g, View view, SquareKey key, int stamp, int x, int y, int side) {
        shown.add(key);
        SquareTextures.Tile tile = textures.get(key, stamp);
        if (tile.painted()) {
            g.blit(tile.id(), x, y, side, side, 0, 0, SquareTextures.SIZE, SquareTextures.SIZE, SquareTextures.SIZE,
                    SquareTextures.SIZE);
            RenderSystem.enableBlend();
        } else {
            g.fill(x, y, x + side, y + side, 0xFFE8D6A8);
        }
        BookKey picked = screen.state.vein;
        long white = picked != null && picked.dimension().equals(view.dimension)
                ? ChunkPos.asLong(picked.x(), picked.z()) : ChunkPos.INVALID_CHUNK_POS;
        g.drawManaged(() -> {
            for (int i = 0; i < side; i += 4) {
                g.fill(x + i, y, x + i + 2, y + 1, 0x663B2413);
                g.fill(x, y + i, x + 1, y + i + 2, 0x663B2413);
            }
            if (!screen.state.borders || view.zoom == 1) return;
            for (SquareTextures.Edge edge : tile.edges) {
                edge(g, view, edge, edge.vein() == white ? 0xFFFFFFFF : 0xFF2B1A06);
            }
        });
    }

    private static void edge(GuiGraphics g, View view, SquareTextures.Edge edge, int color) {
        int x = view.screenX(edge.chunkX());
        int y = view.screenZ(edge.chunkZ());
        int z = view.zoom;
        switch (edge.side()) {
            case SquareTextures.TOP -> g.fill(x, y, x + z, y + 1, color);
            case SquareTextures.BOTTOM -> g.fill(x, y + z - 1, x + z, y + z, color);
            case SquareTextures.WEST -> g.fill(x, y, x + 1, y + z, color);
            default -> g.fill(x + z - 1, y, x + z, y + z, color);
        }
    }

    private void blank(GuiGraphics g, View view, SquareKey key, int x, int y, int side) {
        CarriedMaps.Carried map = carried.covering(key);
        boolean usable = map != null && !map.tooSmall();
        boolean over = !view.mini && view.contains(mouseX, mouseY) && mouseX >= x && mouseX < x + side
                && mouseY >= y && mouseY < y + side;
        g.drawManaged(() -> {
            g.fill(x, y, x + side, y + side, 0xFFCDB684);
            g.fill(x + 1, y + 1, x + side, y + side, over ? 0xFFF6EACA : 0xFFEDDFB8);
            int firstI = 6 + Math.max(0, (view.x - x - 6) / 6) * 6;
            int firstQ = 4 + Math.max(0, (view.y - y - 4) / 6) * 6;
            int lastI = Math.min(side - 4, view.x + view.w - x);
            int lastQ = Math.min(side - 3, view.y + view.h - y);
            for (int i = firstI; i < lastI; i += 6) {
                for (int q = firstQ; q < lastQ; q += 6) g.fill(x + i, y + q, x + i + 1, y + q + 1, 0xFFDCC896);
            }
            int color = usable ? 0xFFA8660F : 0xFFBFA873;
            for (int i = 3; i < side - 4; i += 5) {
                g.fill(x + i, y + 3, x + i + 3, y + 4, color);
                g.fill(x + i, y + side - 3, x + i + 3, y + side - 2, color);
                g.fill(x + 3, y + i, x + 4, y + i + 3, color);
                g.fill(x + side - 3, y + i, x + side - 2, y + i + 3, color);
            }
        });
        if (view.zoom == 1) return;
        if (usable) {
            int at = side / 2;
            g.fill(x + at - 10, y + at - 10, x + at + 10, y + at + 10, 0xFFA8660F);
            g.fill(x + at - 9, y + at - 9, x + at + 9, y + at + 9, Sheet.CREAM);
            g.renderItem(mapIcon, x + at - 8, y + at - 8);
            RenderSystem.enableBlend();
        } else if (!view.mini) {
            String text = Lang.tr("map.no_map");
            g.drawString(Minecraft.getInstance().font, text,
                    x + side / 2 - Minecraft.getInstance().font.width(text) / 2, y + side / 2 - 4, Sheet.FADE, false);
        }
    }

    private void marks(GuiGraphics g, View view) {
        CompendiumViewState state = screen.state;
        int z = view.zoom;
        g.pose().pushPose();
        g.pose().translate(0, 0, 5);
        if (state.reads && !view.mini) {
            for (BookData.Vein vein : screen.data().veins.values()) {
                if (!vein.key().dimension().equals(view.dimension)) continue;
                for (BookData.Reading reading : vein.readings()) {
                    int x = view.screenX(reading.x()) + z / 2 - 1;
                    int y = view.screenZ(reading.z()) + z / 2 - 1;
                    g.fill(x, y, x + 2, y + 2, 0xFFFFFFFF);
                }
            }
        }
        if (screen.mapMode() == 0 && z >= 4 && !view.mini) ores(g, view);
        g.pose().translate(0, 0, 175);
        if (state.drills && screen.hasClaims()) drills(g, view);
        for (BookKey pin : state.bookmarks) pin(g, view, pin);
        if (state.compass != null && !state.bookmarks.contains(state.compass)) pin(g, view, state.compass);
        player(g, view);
        if (!view.mini) {
            if (selected != null) {
                SquareKey square = SquareKey.of(view.dimension, selected.x, selected.z);
                int side = SquareKey.CHUNKS * z;
                g.renderOutline(view.screenX(square.firstChunkX()), view.screenZ(square.firstChunkZ()), side, side,
                        0xFFE0B45C);
            }
            if (view.contains(mouseX, mouseY)) {
                g.renderOutline(view.screenX(view.chunkX(mouseX)), view.screenZ(view.chunkZ(mouseY)), z, z,
                        0xFFFFFFFF);
            }
        }
        g.pose().popPose();
    }

    private static void player(GuiGraphics g, View view) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!player.level().dimension().location().equals(view.dimension)) return;
        double dx = player.getX() / 16 - view.centerX;
        double dz = player.getZ() / 16 - view.centerZ;
        PlayerMark mark = PlayerMark.of(dx * view.zoom / (view.w / 2.0), dz * view.zoom / (view.h / 2.0));
        int edge = PlayerMark.SIZE / 2;
        g.pose().pushPose();
        g.pose().translate(Math.clamp(view.screenX(player.getX() / 16), view.x + edge, view.x + view.w - edge),
                Math.clamp(view.screenZ(player.getZ() / 16), view.y + edge, view.y + view.h - edge), 0);
        if (mark == PlayerMark.HERE) g.pose().mulPose(Axis.ZP.rotationDegrees(player.getYRot()));
        RenderSystem.enableBlend();
        g.blit(mark.texture, -edge, -edge, 0, 0, PlayerMark.SIZE, PlayerMark.SIZE, PlayerMark.SIZE, PlayerMark.SIZE);
        g.pose().popPose();
    }

    private void ores(GuiGraphics g, View view) {
        for (BookData.Vein vein : screen.data().veins.values()) {
            BookKey key = vein.key();
            if (!key.dimension().equals(view.dimension)
                    || screen.view().facts(view.dimension).get(ChunkPos.asLong(key.x(), key.z())) == null) continue;
            int x = view.screenX(key.x()) + view.zoom / 2 - 8;
            int y = view.screenZ(key.z()) + view.zoom / 2 - 8;
            if (x + 16 < view.x || y + 16 < view.y || x > view.x + view.w || y > view.y + view.h) continue;
            ItemStack stack = OreLook.of(vein.ore()).stack();
            if (stack.isEmpty()) {
                Art.UNKNOWN.draw(g, x, y);
            } else {
                g.renderItem(stack, x, y);
                RenderSystem.enableBlend();
            }
        }
    }

    private void drills(GuiGraphics g, View view) {
        int size = view.zoom >= 8 ? 6 : view.zoom >= 4 ? 4 : 2;
        int inner = size > 2 ? size - 2 : size;
        for (BookData.Claim claim : screen.data().claims.values()) {
            for (BookDrill drill : claim.drills()) {
                if (!drill.pos().dimension().location().equals(view.dimension)) continue;
                int x = view.screenX(drill.pos().pos().getX() >> 4) + view.zoom / 2;
                int y = view.screenZ(drill.pos().pos().getZ() >> 4) + view.zoom / 2;
                int color = BookData.isBad(drill.status()) ? 0xFFFF4040
                        : drill.status() == DrillStatus.WORKING ? 0xFF7DFF5A : 0xFFFFD24A;
                g.fill(x - size / 2, y - size / 2, x + size / 2, y + size / 2, 0xFF1C1206);
                g.fill(x - inner / 2, y - inner / 2, x + inner / 2, y + inner / 2, color);
            }
        }
    }

    private static void pin(GuiGraphics g, View view, BookKey pin) {
        if (view.mini || !pin.dimension().equals(view.dimension)) return;
        int x = view.screenX(pin.x());
        int y = view.screenZ(pin.z());
        g.fill(x - 3, y - 9, x + 4, y, 0xFF3B1009);
        g.fill(x - 2, y - 8, x + 3, y - 2, 0xFFC23A28);
        g.fill(x - 2, y - 2, x, y - 1, 0xFFC23A28);
        g.fill(x + 1, y - 2, x + 3, y - 1, 0xFFC23A28);
    }
}
