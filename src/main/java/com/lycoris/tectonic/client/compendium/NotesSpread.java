package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.ore.Grade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class NotesSpread {
    private static final int LEFT = 33;
    private static final int RIGHT = 177;
    private static final int WIDTH = 124;
    private static final int TOP = 21;
    private static final int LEFT_ROWS = 6;
    private static final String[] SORTS = {"day", "distance", "grade", "name"};

    private NotesSpread() {}

    static List<BookData.Vein> list(CompendiumScreen screen) {
        CompendiumViewState state = screen.state;
        String query = state.query.toLowerCase(Locale.ROOT);
        LocalPlayer player = Minecraft.getInstance().player;
        Comparator<BookData.Vein> order = switch (state.sort) {
            case 1 -> Comparator.comparingDouble(vein -> Math.hypot(vein.blockX() - player.getX(),
                    vein.blockZ() - player.getZ()));
            case 2 -> Comparator.comparing(BookData.Vein::best).reversed();
            case 3 -> Comparator.comparing(BookData.Vein::name);
            default -> Comparator.comparingLong(BookData.Vein::day).reversed();
        };
        return screen.data().veins.values().stream()
                .filter(vein -> state.ore == null || vein.ore().equals(state.ore))
                .filter(vein -> query.isEmpty() || matches(vein, query))
                .sorted(order)
                .toList();
    }

    private static boolean matches(BookData.Vein vein, String query) {
        return String.join(" ", vein.name(), OreLook.of(vein.ore()).name(), vein.ore(), vein.biome(), vein.notes(),
                vein.best().label().getString()).toLowerCase(Locale.ROOT).contains(query);
    }

    static void build(Sheet sheet, CompendiumScreen screen) {
        CompendiumViewState state = screen.state;
        List<BookData.Vein> veins = list(screen);
        sheet.head(state.ore == null ? Lang.tr("tab.notes") : OreLook.of(state.ore).name(), LEFT, TOP, WIDTH);
        if (!state.query.isEmpty() || screen.focus() == CompendiumScreen.Focus.FIND) {
            finder(sheet, screen, LEFT);
        } else {
            int x = sheet.text(Lang.count("notes.veins", veins.size()), LEFT, TOP + 17, Sheet.FADE);
            sheet.link(Lang.tr("sort." + SORTS[state.sort]), x + 3, TOP + 17,
                    () -> state.sort = (state.sort + 1) % SORTS.length, Lang.tr("sort.tip"));
        }
        int from = state.loc.index() * Pages.NOTES_ROWS;
        for (int i = from; i < Math.min(veins.size(), from + Pages.NOTES_ROWS); i++) {
            int row = i - from;
            boolean onLeft = row < LEFT_ROWS;
            row(sheet, screen, veins.get(i), onLeft ? LEFT : RIGHT,
                    onLeft ? TOP + 31 + row * 19 : TOP + 4 + (row - LEFT_ROWS) * 19);
        }
        if (veins.isEmpty()) sheet.text(Lang.tr("notes.nothing"), LEFT, TOP + 39, Sheet.FADE);
    }

    static void finder(Sheet sheet, CompendiumScreen screen, int x) {
        CompendiumViewState state = screen.state;
        int end = sheet.text(Lang.tr("find.prompt", state.query), x, TOP + 17, Sheet.INK);
        if (screen.focus() == CompendiumScreen.Focus.FIND) {
            caret(sheet, end + 1, TOP + 16);
        }
        sheet.rect(x + 26, TOP + 26, 70, 1, Sheet.FADE);
        sheet.link(Lang.tr("find.clear"), x + WIDTH - 24, TOP + 17, () -> {
            state.query = "";
            screen.turn(Loc.of(state.loc.kind(), 0));
        }, null);
    }

    static void caret(Sheet sheet, int x, int y) {
        sheet.paint((g, over) -> {
            if (System.currentTimeMillis() / 500 % 2 == 0) g.fill(x, y, x + 1, y + 9, Sheet.INK);
        });
    }

    private static void row(Sheet sheet, CompendiumScreen screen, BookData.Vein vein, int x, int y) {
        LocalPlayer player = Minecraft.getInstance().player;
        String page = Integer.toString(screen.number(Loc.vein(vein.key())));
        String name = sheet.cut(vein.name(), WIDTH - 27 - sheet.width(page));
        sheet.area(x - 2, y - 2, WIDTH + 4, 18, () -> screen.turn(Loc.vein(vein.key())),
                name.equals(vein.name()) ? null : vein.name(), (g, over) -> g.drawString(
                        Minecraft.getInstance().font, name, x + 19, y - 1, over ? Sheet.RED : Sheet.INK, false));
        sheet.item(OreLook.of(vein.ore()).stack(), x - 1, y - 1);
        int right = x + WIDTH - sheet.width(page);
        sheet.dots(x + 19 + sheet.width(name) + 3, right - 3, y + 5);
        sheet.text(page, right, y - 1, Sheet.FADE);
        sheet.text(vein.best().label().getString(), x + 19, y + 8,
                vein.best().compareTo(Grade.GOOD) >= 0 ? Sheet.GREEN : Sheet.FADE);
        if (player.level().dimension().location().equals(vein.key().dimension())) {
            sheet.textRight(Lang.distance(vein.blockX() - player.getX(), vein.blockZ() - player.getZ()),
                    x + WIDTH, y + 8, Sheet.FADE);
        }
        if (screen.state.bookmarks.contains(vein.key())) sheet.rect(x + 15, y - 1, 3, 5, Sheet.RED);
    }
}
