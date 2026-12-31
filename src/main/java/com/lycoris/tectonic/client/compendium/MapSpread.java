package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.book.BookKey;
import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import com.lycoris.tectonic.content.compendium.book.ChunkFact;
import com.lycoris.tectonic.content.compendium.book.SquareKey;
import com.lycoris.tectonic.content.ore.names.VeinNameGenerator;
import net.minecraft.world.level.ChunkPos;

final class MapSpread {
    private static final int X = 29;
    private static final int Y = 17;
    private static final int WIDTH = 276;
    private static final int HEIGHT = 163;

    private MapSpread() {}

    static void build(Sheet sheet, CompendiumScreen screen) {
        AreaMap map = screen.map();
        int area = screen.state.loc.index();
        screen.state.area = area;
        sheet.rect(X - 1, Y - 1, WIDTH + 2, HEIGHT + 2, Sheet.FRAME);
        map.full(sheet, area, X, Y, WIDTH, HEIGHT);
        sheet.raise(200);
        info(sheet, screen, map);
        if (screen.mapMode() != CompendiumViewState.NO_VIEW) legend(sheet, screen.mapMode());
        sheet.raise(-200);
    }

    private static void info(Sheet sheet, CompendiumScreen screen, AreaMap map) {
        ChunkPos chunk = map.selected();
        if (chunk == null) return;
        SquareKey square = SquareKey.of(map.dimension(), chunk.x, chunk.z);
        boolean blank = !screen.view().squares().containsKey(square);
        int x = X + 4;
        int w = blank ? 128 : 112;
        int h = blank ? 62 : 52;
        int y = Y + HEIGHT - h - 3;
        sheet.hit(x, y, w, h, () -> {}, null);
        sheet.paint((g, over) -> Sheet.stitched(g, x, y, w, h));
        if (blank) {
            blank(sheet, screen, square, x, y, w);
            return;
        }
        ChunkFact fact = screen.view().facts(map.dimension()).get(chunk.toLong());
        if (fact == null || fact.ore().isEmpty()) {
            sheet.bold(Lang.tr("map.chunk", chunk.x, chunk.z), x + 5, y + 5, Sheet.RED);
            sheet.text(Lang.tr(fact == null ? "map.not_surveyed" : "map.no_ore"), x + 5, y + 18, Sheet.FADE);
            return;
        }
        BookKey key = new BookKey(map.dimension(), fact.motherX(), fact.motherZ());
        BookData.Vein vein = screen.data().vein(key);
        BookData.Claim claim = screen.data().claims.get(key);
        String name = vein != null ? vein.name()
                : VeinNameGenerator.generate(fact.ore(), fact.motherX(), fact.motherZ()).getString();
        sheet.bold(sheet.cutBold(name, w - 10), x + 5, y + 5, Sheet.RED);
        if (screen.has(BookUpgrade.ASSAY_LEDGER)) {
            sheet.entry(x + 5, y + 17, w - 10, Lang.tr("map.yield_here"),
                    Lang.tr("percent", Math.round(fact.yieldChance() * 100)), Sheet.INK, null, null);
            int pool = claim != null ? claim.claim().reserve() : fact.reserve();
            sheet.entry(x + 5, y + 28, w - 10, Lang.tr("vein.pool"), Lang.number(pool),
                    pool > 0 ? Sheet.INK : Sheet.RED, null, null);
        } else {
            sheet.paragraph(Lang.tr("map.needs_ledger"), x + 5, y + 17, w - 10, 10, Sheet.FADE);
        }
        if (vein != null) {
            sheet.link(Lang.tr("map.read", screen.number(Loc.vein(key))), x + 5, y + 39,
                    () -> screen.turn(Loc.vein(key)), null);
        } else {
            sheet.link(Lang.tr("map.write"), x + 5, y + 39, () -> map.writeNote(chunk), Lang.tr("map.write_tip"));
        }
    }

    private static void blank(Sheet sheet, CompendiumScreen screen, SquareKey square, int x, int y, int w) {
        CarriedMaps.Carried carried = screen.map().carried().covering(square);
        sheet.bold(Lang.tr("map.blank"), x + 5, y + 5, Sheet.RED);
        String text;
        if (carried == null) {
            text = Lang.tr("map.blank.bring");
        } else if (carried.tooSmall()) {
            text = Lang.tr("map.blank.small");
        } else if (carried.opens() > 1) {
            text = Lang.tr("map.blank.big", carried.opens());
        } else {
            text = Lang.tr("map.blank.carried");
        }
        sheet.paragraph(text, x + 5, y + 18, w - 10, 10, Sheet.INK);
        if (carried != null && !carried.tooSmall()) {
            sheet.link(Lang.tr("map.tape"), x + 5, y + 49, () -> screen.map().tape(carried), null);
        }
    }

    private static void legend(Sheet sheet, int mode) {
        int x = X + WIDTH - 76;
        int y = Y + HEIGHT - 19;
        sheet.paint((g, over) -> Sheet.stitched(g, x, y, 72, 17));
        if (mode == 0) {
            sheet.textCenter(Lang.tr("legend.ore"), x + 36, y + 5, Sheet.INK);
            return;
        }
        sheet.paint((g, over) -> {
            for (int i = 0; i < 30; i++) {
                int color = mode == 1 ? HeatColors.color(i / 29f) : AreaMap.ramp(i / 30f);
                g.fill(x + 20 + i, y + 6, x + 21 + i, y + 11, color);
            }
        });
        sheet.text("0", x + 11, y + 5, Sheet.INK);
        sheet.text(mode == 1 ? "100" : Lang.tr("legend.full"), x + 52, y + 5, Sheet.INK);
    }
}
