package com.lycoris.tectonic.client.ponder;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.ore.names.VeinNameGenerator;
import com.lycoris.tectonic.registry.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class BookGui extends GuiPanel {
    enum Page { INDEX, VEIN, MAP, CLAIMS }

    enum Spot {
        NONE(0, 0, 0, 0),
        ORES(173, 16, 132, 72),
        UPGRADES(41, 101, 106, 22),
        FACTS(30, 17, 130, 82),
        NOTES(174, 99, 130, 76),
        COMPASS_TAG(1, 61, 30, 19),
        SQUARES(29, 17, 276, 163),
        MAP_INFO(32, 124, 118, 56),
        CLAIM_FACTS(174, 37, 130, 38),
        DRILLS(174, 75, 130, 42);

        private final int x;
        private final int y;
        private final int w;
        private final int h;

        Spot(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }

    private static final int WIDTH = 350;
    private static final int HEIGHT = 228;
    private static final int LEFT = 33;
    private static final int RIGHT = 177;
    private static final int COLUMN = 124;
    private static final int TOP = 21;
    private static final int INK = 0xFF3B2413;
    private static final int FADE = 0xFF8B7757;
    private static final int RED = 0xFFA5301F;
    private static final int GREEN = 0xFF4C7030;
    private static final int BLUE = 0xFF2C5B88;
    private static final int CREAM = 0xFFFBF3DC;
    private static final int FRAME = 0xFF5B4326;
    private static final int PAPER = 0xFFEFE2BD;
    private static final int[] ORE_COLORS = {0xFFC07A4B, 0xFF4A4A4A, 0xFFE0B83C};
    private static final int[][] BLOBS = {{1, 1, 0}, {2, 1, 0}, {2, 2, 0}, {8, 2, 1}, {9, 2, 1}, {9, 3, 1},
            {5, 5, 2}, {6, 5, 2}};
    private static final int CELL = 23;
    private static final int ALL_UPGRADES = 15;

    private Page page = Page.INDEX;
    private Spot spot = Spot.NONE;
    private int known;
    private final int startKnown;

    private BookGui(int startKnown) {
        this.startKnown = startKnown;
        clear();
    }

    static BookGui complete() {
        return new BookGui(ALL_UPGRADES);
    }

    static BookGui blank() {
        return new BookGui(0);
    }

    void turn(SceneBuilder scene, Page next, Spot marked) {
        scene.addInstruction(ponder -> {
            page = next;
            spot = marked;
        });
    }

    void learn(SceneBuilder scene, int upgrade) {
        scene.addInstruction(ponder -> known |= 1 << upgrade);
    }

    @Override
    protected void clear() {
        page = Page.INDEX;
        spot = Spot.NONE;
        known = startKnown;
    }

    private boolean knows(int upgrade) {
        return (known & 1 << upgrade) != 0;
    }

    @Override
    protected void draw(GuiGraphics g, int width, int height) {
        int room = width * 2 / 3 - 8;
        float scale = Math.min(1, Math.min(room / (float) WIDTH, (height - 100) / (float) HEIGHT));
        g.pose().pushPose();
        g.pose().translate((room - WIDTH * scale) / 2 + 4, (height - HEIGHT * scale) / 2 - 10, 0);
        g.pose().scale(scale, scale, 1);
        g.pose().translate(5, 0, 0);
        blit(g, "cover_black", 14, 5, 306, 198);
        blit(g, "pages", 25, 12, 284, 184);
        tabs(g);
        switch (page) {
            case INDEX -> index(g);
            case VEIN -> vein(g);
            case MAP -> map(g);
            case CLAIMS -> claims(g);
        }
        if (spot != Spot.NONE) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            g.renderOutline(spot.x, spot.y, spot.w, spot.h, MARK_COLOR);
            g.renderOutline(spot.x + 1, spot.y + 1, spot.w - 2, spot.h - 2, MARK_COLOR);
            g.pose().popPose();
        }
        g.pose().popPose();
    }

    private static void blit(GuiGraphics g, String name, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        g.blit(ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "textures/gui/compendium/" + name + ".png"),
                x, y, 0, 0, w, h, w, h);
    }

    private static String tr(String key, Object... args) {
        return Component.translatable("gui.create_tectonic.compendium." + key, args).getString();
    }

    private static void text(GuiGraphics g, String text, int x, int y, int color) {
        g.drawString(Minecraft.getInstance().font, text, x, y, color, false);
    }

    private static void textRight(GuiGraphics g, String text, int right, int y, int color) {
        text(g, text, right - Minecraft.getInstance().font.width(text), y, color);
    }

    private static void head(GuiGraphics g, String text, int x) {
        text(g, Minecraft.getInstance().font.plainSubstrByWidth(text, COLUMN - 18), x, TOP, RED);
        blit(g, "rule", x, TOP + 10, 124, 5);
    }

    private static void entry(GuiGraphics g, int x, int y, String label, String value, int color) {
        Font font = Minecraft.getInstance().font;
        text(g, label, x, y, INK);
        for (int dot = x + font.width(label) + 3; dot < x + COLUMN - font.width(value) - 3; dot += 3) {
            g.fill(dot, y + 6, dot + 1, y + 7, 0xFFB9A274);
        }
        textRight(g, value, x + COLUMN, y, color);
    }

    private static void item(GuiGraphics g, ItemStack stack, int x, int y) {
        g.renderItem(stack, x, y);
        RenderSystem.enableBlend();
    }

    private static String veinName() {
        return VeinNameGenerator.generate("create_tectonic:iron", 120, 344).getString();
    }

    private static String iron() {
        return Items.IRON_INGOT.getDescription().getString().replace(" Ingot", "");
    }

    private void tabs(GuiGraphics g) {
        tab(g, 22, page == Page.INDEX, "ochre", "index");
        tab(g, 42, page == Page.VEIN, "red", "notes");
        tab(g, 62, page == Page.MAP, "green", "map");
        if (knows(3)) tab(g, 82, page == Page.CLAIMS, "violet", "claims");
    }

    private static void tab(GuiGraphics g, int y, boolean on, String color, String icon) {
        int x = on ? 309 : 305;
        blit(g, "tab_" + color, x, y, 24, 17);
        blit(g, "icon_" + icon, x + 9, y + 3, 12, 12);
    }

    private static void tag(GuiGraphics g, int index, String icon) {
        int y = 22 + index * 20;
        blit(g, "tag_black", 5, y, 24, 17);
        blit(g, "icon_" + icon, 9, y + 3, 12, 12);
    }

    private void index(GuiGraphics g) {
        blit(g, "title", 95 - 55, TOP, 111, 18);
        blit(g, "rule", LEFT, TOP + 22, 124, 5);
        entry(g, LEFT, TOP + 33, tr("tab.notes"), "3", INK);
        entry(g, LEFT, TOP + 46, tr("tab.map"), "5", INK);
        if (knows(3)) entry(g, LEFT, TOP + 59, tr("tab.claims"), "7", INK);
        ItemStack[] upgrades = {ModItems.CARTOGRAPHERS_MAP.asItem().getDefaultInstance(),
                ModItems.FIELD_QUILL.asItem().getDefaultInstance(),
                ModItems.ASSAY_LEDGER.asItem().getDefaultInstance(),
                ModItems.DRILL_MANIFEST.asItem().getDefaultInstance()};
        for (int i = 0; i < upgrades.length; i++) {
            int x = LEFT + 12 + i * 28;
            item(g, upgrades[i], x, TOP + 83);
            if (knows(i)) continue;
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, TOP + 83, x + 16, TOP + 99, 0xB4000000 | CREAM & 0xFFFFFF);
            g.pose().popPose();
        }
        head(g, tr("index.ores"), RIGHT);
        textRight(g, tr("index.veins"), RIGHT + COLUMN, TOP, FADE);
        ItemStack[] ores = {new ItemStack(Items.RAW_IRON), new ItemStack(Items.COAL), new ItemStack(Items.RAW_GOLD)};
        String[] counts = {"3", "2", "1"};
        for (int i = 0; i < ores.length; i++) {
            int y = TOP + 21 + i * 18;
            item(g, ores[i], RIGHT, y - 4);
            text(g, ores[i].getHoverName().getString(), RIGHT + 20, y, INK);
            textRight(g, counts[i], RIGHT + COLUMN, y, INK);
        }
    }

    private void vein(GuiGraphics g) {
        tag(g, 0, "find");
        tag(g, 1, "mark");
        tag(g, 2, "compass");
        tag(g, 3, "tear");
        head(g, veinName(), LEFT);
        item(g, new ItemStack(Items.RAW_IRON), LEFT + COLUMN - 14, TOP - 5);
        entry(g, LEFT, TOP + 19, tr("vein.ore"), iron(), INK);
        entry(g, LEFT, TOP + 31, tr("vein.grade"), Component.translatable("grade.create_tectonic.good").getString(),
                GREEN);
        entry(g, LEFT, TOP + 43, tr("vein.middle"), tr("vein.position", 1928, 5512), INK);
        entry(g, LEFT, TOP + 55, tr("vein.pool"), tr("vein.about", "12000"), INK);
        text(g, tr("vein.readings"), LEFT, TOP + 72, INK);
        text(g, tr("vein.day", 12), LEFT, TOP + 84, FADE);
        g.fill(RIGHT - 1, TOP + 2, RIGHT + COLUMN + 1, TOP + 74, FRAME);
        if (knows(0)) {
            ground(g, RIGHT, TOP + 3, COLUMN, 70);
            g.fill(RIGHT + 50, TOP + 28, RIGHT + 74, TOP + 48, ORE_COLORS[0]);
        } else {
            g.fill(RIGHT, TOP + 3, RIGHT + COLUMN, TOP + 73, PAPER);
        }
        blit(g, "tape", RIGHT - 5, TOP - 1, 20, 8);
        blit(g, "tape", RIGHT + COLUMN - 13, TOP - 1, 20, 8);
        text(g, tr("vein.notes"), RIGHT, TOP + 82, INK);
        for (int i = 0; i < 5; i++) g.fill(RIGHT, TOP + 103 + i * 12, RIGHT + COLUMN, TOP + 104 + i * 12, 0xFFCFDCD6);
        if (knows(1)) text(g, "...", RIGHT + 1, TOP + 95, BLUE);
    }

    private static void ground(GuiGraphics g, int x, int y, int w, int h) {
        for (int i = 0; i < w; i += 8) {
            for (int j = 0; j < h; j += 8) {
                int shade = (i * 7 + j * 13) % 24 < 12 ? 0xFF8FA66A : 0xFF7E9860;
                g.fill(x + i, y + j, x + Math.min(w, i + 8), y + Math.min(h, j + 8), shade);
            }
        }
    }

    private void map(GuiGraphics g) {
        tag(g, 0, "plus");
        tag(g, 1, "minus");
        tag(g, 2, "home");
        tag(g, 3, "atlas");
        g.fill(28, 16, 306, 181, FRAME);
        g.fill(29, 17, 305, 180, PAPER);
        if (knows(0)) {
            ground(g, 29, 17, 276, 161);
            for (int[] blob : BLOBS) {
                int x = 29 + blob[0] * CELL;
                int y = 17 + blob[1] * CELL;
                g.fill(x, y, x + CELL, y + CELL, ORE_COLORS[blob[2]]);
                if (knows(2)) text(g, "74", x + 6, y + 8, CREAM);
            }
        }
        if (knows(2)) info(g);
        String[] layers = knows(2) ? new String[] {"ore", "yield", "pool", "edges", "reads"}
                : new String[] {"ore", "edges", "reads"};
        for (int i = 0; i < layers.length; i++) {
            int x = 36 + i * 19;
            blit(g, i == 0 ? "divider_dark_on" : "divider_dark", x, i == 0 ? 195 : 191, 18, 28);
            blit(g, "layer_" + layers[i], x + 3, (i == 0 ? 195 : 191) + 12, 13, 13);
        }
    }

    private static void info(GuiGraphics g) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(34, 126, 148, 178, CREAM);
        g.renderOutline(34, 126, 114, 52, RED);
        text(g, Minecraft.getInstance().font.plainSubstrByWidth(veinName(), 104), 38, 131, RED);
        text(g, tr("map.yield_here"), 38, 144, INK);
        textRight(g, Component.translatable("gui.create_tectonic.compendium.percent", 74).getString(), 144, 144, INK);
        text(g, tr("vein.pool"), 38, 156, INK);
        textRight(g, "11200", 144, 156, INK);
        g.pose().popPose();
    }

    private void claims(GuiGraphics g) {
        tag(g, 0, "find");
        head(g, tr("tab.claims"), LEFT);
        text(g, Component.translatable("gui.create_tectonic.compendium.claims.count.one", 1).getString(),
                LEFT, TOP + 17, FADE);
        item(g, new ItemStack(Items.RAW_IRON), LEFT, TOP + 31);
        text(g, Minecraft.getInstance().font.plainSubstrByWidth(veinName(), COLUMN - 20), LEFT + 20, TOP + 31, RED);
        text(g, tr("status.working"), LEFT + 20, TOP + 41, GREEN);
        head(g, veinName(), RIGHT);
        entry(g, RIGHT, TOP + 19, tr("claims.left_label"), "11200", INK);
        entry(g, RIGHT, TOP + 31, tr("claims.per_hour"), "640", INK);
        entry(g, RIGHT, TOP + 43, tr("claims.dry_in"), tr("time.hours", 17), INK);
        text(g, tr("claims.drills"), RIGHT, TOP + 60, INK);
        g.fill(RIGHT + 1, TOP + 74, RIGHT + 5, TOP + 78, GREEN);
        text(g, tr("status.working"), RIGHT + 9, TOP + 72, INK);
        textRight(g, "x", RIGHT + COLUMN, TOP + 71, FADE);
    }
}
