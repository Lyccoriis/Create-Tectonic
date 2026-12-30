package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import com.lycoris.tectonic.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

final class IndexSpread {
    private static final int LEFT = 33;
    private static final int RIGHT = 177;
    private static final int WIDTH = 124;
    private static final int TOP = 21;
    private static final int CENTER = 95;
    private static final int URGENT_SHOWN = 4;
    private static final int FADED = 0xB4000000 | Sheet.CREAM & 0xFFFFFF;

    private IndexSpread() {}

    static void build(Sheet sheet, CompendiumScreen screen) {
        int page = screen.state.loc.index();
        if (page == 0) {
            flyLeaf(sheet, screen);
            sheet.head(Lang.tr("index.ores"), RIGHT, TOP, WIDTH);
            sheet.textRight(Lang.tr("index.veins"), RIGHT + WIDTH, TOP, Sheet.FADE);
            rows(sheet, screen, 0, RIGHT, TOP + 21);
            return;
        }
        int first = Pages.INDEX_ROWS + (page - 1) * Pages.INDEX_ROWS * 2;
        sheet.head(Lang.tr("index.ores_more"), LEFT, TOP, WIDTH);
        rows(sheet, screen, first, LEFT, TOP + 21);
        sheet.head(Lang.tr("index.ores_more"), RIGHT, TOP, WIDTH);
        rows(sheet, screen, first + Pages.INDEX_ROWS, RIGHT, TOP + 21);
    }

    private static void rows(Sheet sheet, CompendiumScreen screen, int first, int x, int y) {
        BookData data = screen.data();
        for (int i = first; i < Math.min(data.ores.size(), first + Pages.INDEX_ROWS); i++) {
            String id = data.ores.get(i);
            OreLook ore = OreLook.of(id);
            sheet.item(ore.stack(), x, y - 4);
            sheet.entry(x + 20, y, WIDTH - 20, ore.name(), Integer.toString(data.oreCounts.get(id)), Sheet.INK, () -> {
                screen.state.ore = id;
                screen.state.query = "";
                screen.turn(Loc.of(Loc.Kind.NOTES, 0));
            }, ore.gone() ? Lang.tr("index.gone", id) : null);
            y += 18;
        }
    }

    private static void flyLeaf(Sheet sheet, CompendiumScreen screen) {
        sheet.sprite(Art.TITLE, CENTER - Art.TITLE.w() / 2, TOP);
        sheet.sprite(Art.RULE, LEFT, TOP + 22);
        int y = TOP + 33;
        if (screen.hasNotes()) y = chapter(sheet, screen, "tab.notes", Loc.of(Loc.Kind.NOTES, 0), y);
        y = chapter(sheet, screen, "tab.map", Loc.of(Loc.Kind.ATLAS, 0), y);
        if (screen.hasClaims()) y = chapter(sheet, screen, "tab.claims", Loc.of(Loc.Kind.CLAIMS, 0), y);
        upgrades(sheet, screen);
        List<BookData.Claim> urgent = screen.data().claims.values().stream()
                .filter(claim -> claim.rank() < BookData.RUNNING).limit(URGENT_SHOWN).toList();
        if (!urgent.isEmpty()) {
            y = Math.max(y + 8, TOP + 104);
            sheet.bold(Lang.tr("index.needs_a_look"), LEFT, y, Sheet.RED);
            y += 12;
            for (BookData.Claim claim : urgent) {
                String state = claim.rank() == BookData.DRY_SOON
                        ? Lang.hours(claim.claim().reserve() / claim.perHour()) : claim.state();
                sheet.entry(LEFT, y, WIDTH, claim.name(), state, claim.color(),
                        () -> screen.openClaim(claim.key()), null);
                y += 11;
            }
        } else if (!screen.has(BookUpgrade.CARTOGRAPHERS_MAP)) {
            sheet.paragraph(Lang.tr("index.no_upgrade"), LEFT, TOP + 116, WIDTH, 10, Sheet.FADE);
        } else if (screen.view().squares().isEmpty()) {
            sheet.paragraph(Lang.tr("index.no_map"), LEFT, TOP + 116, WIDTH, 10, Sheet.FADE);
        } else if (!screen.hasClaims()) {
            sheet.paragraph(Lang.tr("index.no_drill"), LEFT, TOP + 116, WIDTH, 10, Sheet.FADE);
        }
    }

    private static void upgrades(Sheet sheet, CompendiumScreen screen) {
        int x = LEFT + 12;
        int y = TOP + 83;
        for (BookUpgrade upgrade : BookUpgrade.values()) {
            boolean known = screen.has(upgrade);
            sheet.item(icon(upgrade), x, y);
            if (!known) {
                sheet.raise(200);
                sheet.rect(x, y, 16, 16, FADED);
                sheet.raise(-200);
            }
            sheet.tip(x, y, 16, 16, Lang.tr(known ? "upgrade.known" : "upgrade.missing",
                    Component.translatable(upgrade.nameKey()), Lang.tr("upgrade." + upgrade.id())));
            x += 28;
        }
    }

    private static ItemStack icon(BookUpgrade upgrade) {
        return new ItemStack(switch (upgrade) {
            case CARTOGRAPHERS_MAP -> ModItems.CARTOGRAPHERS_MAP.get();
            case FIELD_QUILL -> ModItems.FIELD_QUILL.get();
            case ASSAY_LEDGER -> ModItems.ASSAY_LEDGER.get();
            case DRILL_MANIFEST -> ModItems.DRILL_MANIFEST.get();
        });
    }

    private static int chapter(Sheet sheet, CompendiumScreen screen, String name, Loc target, int y) {
        sheet.entry(LEFT, y, WIDTH, Lang.tr(name), Integer.toString(screen.number(target)), Sheet.INK,
                () -> screen.turn(target), null);
        return y + 13;
    }
}
