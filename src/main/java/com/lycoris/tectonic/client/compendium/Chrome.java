package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.CompendiumActionPacket;
import com.lycoris.tectonic.content.compendium.book.BookKey;
import com.lycoris.tectonic.content.compendium.book.BookSquare;
import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import com.lycoris.tectonic.content.compass.BindCompassPacket;
import com.mojang.blaze3d.systems.RenderSystem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class Chrome {
    private static final int DIVIDERS = 14;
    private static final int MAX_RIBBONS = 14;
    private static int part;
    private static String partKey = "";

    private record Divider(@Nullable Art icon, @Nullable OreLook ore, boolean on, boolean gap, String tip,
                           Runnable click) {
        static Divider of(String icon, boolean on, String tip, Runnable click) {
            return new Divider(Art.mini(icon), null, on, false, tip, click);
        }

        static Divider layer(String icon, boolean on, String tip, Runnable click) {
            return new Divider(Art.layer(icon), null, on, false, tip, click);
        }

        boolean dark() {
            return icon != null && icon.w() == Art.LAYER_SIZE;
        }
    }

    private Chrome() {}

    static void under(Sheet sheet, CompendiumScreen screen) {
        sheet.sprite(Art.COVER, 14, 5);
        chapters(sheet, screen);
        tags(sheet, screen);
        if (screen.state.loc.kind() == Loc.Kind.INDEX) {
            ribbons(sheet, screen);
        } else {
            dividers(sheet, screen);
        }
        pages(sheet, screen);
    }

    private static void pages(Sheet sheet, CompendiumScreen screen) {
        List<Loc> spreads = screen.pages().spreads();
        float at = spreads.size() < 2 ? 0 : Math.max(0, spreads.indexOf(screen.state.loc)) / (float) (spreads.size() - 1);
        int read = 1 + Math.round(at * 4);
        int unread = 1 + Math.round((1 - at) * 4);
        sheet.paint((g, over) -> {
            g.blit(Art.STACK.texture(), 25 - read, 12, read, 184, read, 0, -read, 184, 6, 184);
            g.blit(Art.STACK.texture(), 309, 12, 0, 0, unread, 184, 6, 184);
        });
        sheet.sprite(Art.PAGES, 25, 12);
    }

    private static void tab(Sheet sheet, int y, boolean on, String color, String icon, String tip, Runnable click) {
        Art tab = Art.tab(color);
        Art glyph = Art.icon(icon);
        sheet.area(309, y, 24, 17, click, tip, (g, over) -> {
            int x = on ? 309 : over ? 307 : 305;
            tab.draw(g, x, y);
            glyph.draw(g, x + 9, y + 3);
        });
    }

    private static void chapters(Sheet sheet, CompendiumScreen screen) {
        Loc.Kind here = screen.state.loc.chapter();
        int y = 22;
        tab(sheet, y, here == Loc.Kind.INDEX, "ochre", "index", Lang.tr("tab.index"),
                () -> open(screen, Loc.Kind.INDEX));
        if (screen.hasNotes()) {
            y += 20;
            tab(sheet, y, here == Loc.Kind.NOTES, "red", "notes", Lang.tr("tab.notes"),
                    () -> open(screen, Loc.Kind.NOTES));
        }
        y += 20;
        tab(sheet, y, here == Loc.Kind.MAP, "green", "map", Lang.tr("tab.map"), () -> open(screen, Loc.Kind.MAP));
        if (screen.hasClaims()) {
            y += 20;
            tab(sheet, y, here == Loc.Kind.CLAIMS, "violet", "claims", Lang.tr("tab.claims"),
                    () -> open(screen, Loc.Kind.CLAIMS));
            if (screen.data().claims.values().stream().anyMatch(claim -> claim.rank() < BookData.RUNNING)) {
                sheet.sprite(Art.ALERT, 325, y - 1);
            }
        }
    }

    static void open(CompendiumScreen screen, Loc.Kind chapter) {
        CompendiumViewState state = screen.state;
        state.ore = null;
        state.group = 0;
        state.query = "";
        if (chapter != Loc.Kind.MAP) {
            screen.turn(Loc.of(chapter, 0));
            return;
        }
        screen.turn(screen.map().areaHere().map(area -> Loc.of(Loc.Kind.MAP, area))
                .orElse(Loc.of(Loc.Kind.ATLAS, 0)));
    }

    private static void tag(Sheet sheet, int index, String icon, boolean on, String tip, Runnable click) {
        int y = 22 + index * 20;
        Art glyph = Art.icon(icon);
        sheet.area(1, y, 24, 17, click, tip, (g, over) -> {
            int x = on ? 1 : over ? 3 : 5;
            (on ? Art.TAG_ON : Art.TAG).draw(g, x, y);
            glyph.draw(g, x + 4, y + 3);
        });
    }

    private static void tags(Sheet sheet, CompendiumScreen screen) {
        CompendiumViewState state = screen.state;
        boolean claims = state.loc.kind() == Loc.Kind.CLAIMS;
        int index = 0;
        if (screen.hasNotes() || claims) {
            tag(sheet, index++, "find", screen.focus() == CompendiumScreen.Focus.FIND,
                    Lang.tr(claims ? "tag.find_claim" : "tag.find_note"), () -> find(screen));
        }
        BookData.Vein vein = state.loc.kind() == Loc.Kind.VEIN ? screen.data().vein(state.loc.vein()) : null;
        if (vein != null) {
            BookKey key = vein.key();
            boolean pinned = state.bookmarks.contains(key);
            tag(sheet, index++, "mark", pinned, Lang.tr(pinned ? "tag.unmark" : "tag.mark"), () -> {
                if (!state.bookmarks.remove(key)) state.bookmarks.add(key);
            });
            tag(sheet, index++, "compass", key.equals(state.compass), Lang.tr("tag.compass"), () -> {
                state.compass = key;
                screen.send(new BindCompassPacket(key.x(), key.z(), key.dimension().toString()));
                screen.say(Lang.tr("toast.compass", vein.name()));
            });
            tag(sheet, index, "tear", screen.confirmTear, Lang.tr("tag.tear"), () -> screen.confirmTear = true);
        }
        if (state.loc.kind() == Loc.Kind.MAP) mapTags(sheet, screen, index);
    }

    private static void find(CompendiumScreen screen) {
        CompendiumViewState state = screen.state;
        if (state.loc.kind() == Loc.Kind.CLAIMS) {
            state.group = 0;
            screen.turn(Loc.of(Loc.Kind.CLAIMS, 0));
        } else {
            state.ore = null;
            if (state.loc.kind() != Loc.Kind.NOTES) screen.turn(Loc.of(Loc.Kind.NOTES, 0));
        }
        screen.focus(CompendiumScreen.Focus.FIND, state.query, 18);
    }

    private static void mapTags(Sheet sheet, CompendiumScreen screen, int index) {
        AreaMap map = screen.map();
        tag(sheet, index++, "plus", false, Lang.tr("tag.closer"), () -> map.zoom(true));
        tag(sheet, index++, "minus", false, Lang.tr("tag.farther"), () -> map.zoom(false));
        tag(sheet, index++, "home", false, Lang.tr("tag.home"), () -> {
            open(screen, Loc.Kind.MAP);
            map.home();
        });
        tag(sheet, index++, "atlas", false, Lang.tr("tag.atlas"), () -> screen.turn(Loc.of(Loc.Kind.ATLAS, 0)));
        BookSquare square = map.selectedSquare();
        fillTag(sheet, screen.state, index + 1);
        tag(sheet, index, "out", false, Lang.tr(square != null ? "tag.take" : "tag.take_select"), () -> {
            if (square == null) {
                screen.say(Lang.tr("toast.select_square"));
                return;
            }
            screen.send(CompendiumActionPacket.takeMap(screen.containerId(), square.mapId()));
            map.leave();
        });
    }

    private static void fillTag(Sheet sheet, CompendiumViewState state, int index) {
        tag(sheet, index, "mark", state.fullscreen, Lang.tr(state.fullscreen ? "tag.window" : "tag.fullscreen"),
                () -> state.fullscreen = !state.fullscreen);
    }

    private static void ribbons(Sheet sheet, CompendiumScreen screen) {
        int x = 36;
        int shown = 0;
        for (BookKey key : screen.state.bookmarks) {
            BookData.Vein vein = screen.data().vein(key);
            if (vein == null || shown++ == MAX_RIBBONS) continue;
            int at = x;
            sheet.area(at, 198, 11, 22, () -> screen.turn(Loc.vein(key)), Lang.tr("tag.bookmark", vein.name()),
                    (g, over) -> Art.RIBBON.draw(g, at, (over ? 197 : 195) + 3));
            x += 15;
        }
    }

    private static void dividers(Sheet sheet, CompendiumScreen screen) {
        CompendiumViewState state = screen.state;
        List<Divider> all = switch (state.loc.kind()) {
            case NOTES, VEIN -> oreDividers(screen);
            case MAP -> layerDividers(screen);
            case CLAIMS -> groupDividers(screen);
            default -> List.of();
        };
        if (all.size() > DIVIDERS) all = paged(screen, all);
        int x = 36;
        for (Divider divider : all) {
            if (divider == null) {
                x += 19;
                continue;
            }
            if (divider.gap) x += 8;
            int at = x;
            sheet.area(at, 196, 18, 24, divider.click, divider.tip, (g, over) -> {
                int y = divider.on ? 195 : over ? 193 : 191;
                boolean dark = divider.dark();
                Art back = dark ? Art.DIVIDER_DARK : Art.DIVIDER;
                Art lit = dark ? Art.DIVIDER_DARK_ON : Art.DIVIDER_ON;
                (divider.on ? lit : back).draw(g, at, y);
                if (dark) {
                    divider.icon.draw(g, at + 3, y + 12);
                } else if (divider.ore == null) {
                    divider.icon.draw(g, at + 4, y + 13);
                } else if (divider.ore.gone()) {
                    Art.UNKNOWN.draw(g, at + 1, y + 9);
                } else {
                    g.renderItem(divider.ore.stack(), at + 1, y + 9);
                    RenderSystem.enableBlend();
                }
            });
            x += 19;
        }
    }

    private static List<Divider> paged(CompendiumScreen screen, List<Divider> all) {
        boolean keepFirst = screen.state.loc.chapter() == Loc.Kind.NOTES;
        List<Divider> rest = all.subList(keepFirst ? 1 : 0, all.size());
        int size = DIVIDERS - 2 - (keepFirst ? 1 : 0);
        int last = (rest.size() - 1) / size;
        int on = -1;
        for (int i = 0; i < rest.size(); i++) {
            if (rest.get(i).on) on = i;
        }
        String key = screen.state.loc.chapter() + " " + on;
        if (!key.equals(partKey)) {
            partKey = key;
            if (on >= 0) part = on / size;
        }
        part = Math.clamp(part, 0, last);
        String tip = Lang.tr("divider.part", part + 1, last + 1);
        List<Divider> shown = new ArrayList<>();
        if (keepFirst) shown.add(all.getFirst());
        shown.add(Divider.of("prev", false, tip, () -> part = (part + last) % (last + 1)));
        shown.addAll(rest.subList(part * size, Math.min(rest.size(), (part + 1) * size)));
        shown.addAll(Collections.nCopies(Math.max(0, (part + 1) * size - rest.size()), null));
        shown.add(Divider.of("next", false, tip, () -> part = (part + 1) % (last + 1)));
        return shown;
    }

    private static List<Divider> oreDividers(CompendiumScreen screen) {
        CompendiumViewState state = screen.state;
        BookData.Vein open = screen.data().vein(state.loc.vein());
        List<Divider> dividers = new ArrayList<>();
        dividers.add(Divider.of("all", state.ore == null && state.loc.kind() == Loc.Kind.NOTES,
                Lang.tr("divider.all_veins"), () -> {
                    state.ore = null;
                    screen.turn(Loc.of(Loc.Kind.NOTES, 0));
                }));
        for (String id : screen.data().ores) {
            OreLook ore = OreLook.of(id);
            boolean on = open != null ? open.ore().equals(id) : id.equals(state.ore);
            dividers.add(new Divider(null, ore, on, false, ore.name(), () -> {
                state.ore = id;
                state.query = "";
                screen.turn(Loc.of(Loc.Kind.NOTES, 0));
            }));
        }
        return dividers;
    }

    private static List<Divider> layerDividers(CompendiumScreen screen) {
        CompendiumViewState state = screen.state;
        List<Divider> dividers = new ArrayList<>();
        dividers.add(Divider.layer("ore", screen.mapMode() == 0, Lang.tr("layer.ore"), () -> toggle(screen, 0)));
        if (screen.has(BookUpgrade.ASSAY_LEDGER)) {
            dividers.add(Divider.layer("yield", screen.mapMode() == 1, Lang.tr("layer.yield"), () -> toggle(screen, 1)));
            dividers.add(Divider.layer("pool", screen.mapMode() == 2, Lang.tr("layer.pool"), () -> toggle(screen, 2)));
        }
        dividers.add(new Divider(Art.layer("edges"), null, state.borders, true, Lang.tr("layer.edges"),
                () -> state.borders = !state.borders));
        if (screen.hasClaims()) {
            dividers.add(Divider.layer("drills", state.drills, Lang.tr("layer.drills"),
                    () -> state.drills = !state.drills));
        }
        dividers.add(Divider.layer("reads", state.reads, Lang.tr("layer.reads"), () -> state.reads = !state.reads));
        return dividers;
    }

    private static void toggle(CompendiumScreen screen, int mode) {
        screen.state.mode = screen.mapMode() == mode ? CompendiumViewState.NO_VIEW : mode;
    }

    private static List<Divider> groupDividers(CompendiumScreen screen) {
        String[] icons = {"all", "needs", "soon", "drills", "idle", "spent"};
        List<Divider> dividers = new ArrayList<>();
        for (int i = 0; i < icons.length; i++) {
            int group = i;
            long amount = screen.data().claims.values().stream()
                    .filter(claim -> ClaimsSpread.inGroup(claim, group)).count();
            dividers.add(Divider.of(icons[i], screen.state.group == group,
                    Lang.tr("group.tip", ClaimsSpread.groupName(group), amount), () -> {
                        screen.state.group = group;
                        screen.state.query = "";
                        screen.turn(Loc.of(Loc.Kind.CLAIMS, 0));
                    }));
        }
        return dividers;
    }

    static void feet(Sheet sheet, CompendiumScreen screen) {
        Loc loc = screen.state.loc;
        int page = screen.number(loc);
        folio(sheet, page, 95);
        folio(sheet, page + 1, 239);
        List<Loc> spreads = screen.pages().spreads();
        int at = spreads.indexOf(loc);
        sheet.raise(200);
        if (at > 0) corner(sheet, screen, 25, "left", -1);
        if (at >= 0 && at < spreads.size() - 1) corner(sheet, screen, 293, "right", 1);
        sheet.raise(-200);
    }

    private static void folio(Sheet sheet, int page, int center) {
        String text = Integer.toString(page);
        sheet.textCenter(text, center, 184, Sheet.FADE);
        int half = sheet.width(text) / 2;
        flourish(sheet, center - half - 6, -1);
        flourish(sheet, center + half + 5, 1);
    }

    private static void flourish(Sheet sheet, int x, int side) {
        sheet.rect(x - 1, 187, 3, 1, Sheet.FADE);
        sheet.rect(x, 186, 1, 3, Sheet.FADE);
        sheet.rect(side < 0 ? x - 12 : x + 4, 187, 9, 1, Sheet.LINE);
    }

    private static void corner(Sheet sheet, CompendiumScreen screen, int x, String side, int by) {
        Art small = Art.curl(9, side);
        Art big = Art.curl(14, side);
        sheet.area(x, 180, 16, 16, () -> screen.flip(by), null, (g, over) -> {
            int k = over ? 14 : 9;
            (over ? big : small).draw(g, by < 0 ? 25 : 309 - k - 2, 196 - k - 2);
        });
    }
}
