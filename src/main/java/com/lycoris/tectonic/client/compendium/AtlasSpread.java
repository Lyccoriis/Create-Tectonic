package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.CompendiumActionPacket;
import com.lycoris.tectonic.content.compendium.book.BookArea;
import com.lycoris.tectonic.content.compendium.book.BookSquare;
import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import com.lycoris.tectonic.content.compendium.book.SquareKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

final class AtlasSpread {
    private static final int LEFT = 33;
    private static final int RIGHT = 177;
    private static final int WIDTH = 124;
    private static final int TOP = 21;
    private static final int CARRIED_SHOWN = 3;

    private AtlasSpread() {}

    static String name(CompendiumScreen screen, BookArea area) {
        if (!area.name().isEmpty()) return area.name();
        int number = 1;
        for (BookArea other : screen.pages().areas()) {
            if (other.id() == area.id()) break;
            if (other.name().isEmpty()) number++;
        }
        return number == 1 ? Lang.tr("area.default") : Lang.tr("area.numbered", number);
    }

    static void build(Sheet sheet, CompendiumScreen screen) {
        List<BookArea> areas = screen.pages().areas();
        sheet.head(Lang.tr("atlas.title"), LEFT, TOP, WIDTH);
        sheet.text(Lang.tr("atlas.squares", screen.view().squares().size(), screen.view().maxSquares()), LEFT,
                TOP + 17, Sheet.FADE);
        if (areas.isEmpty()) sheet.paragraph(Lang.tr("atlas.empty"), LEFT, TOP + 32, WIDTH, 10, Sheet.FADE);
        BookArea selected = screen.view().areas().get(screen.state.area);
        int page = screen.state.loc.index();
        int from = page * Pages.ATLAS_ROWS;
        if (selected == null || areas.indexOf(selected) / Pages.ATLAS_ROWS != page) {
            selected = from < areas.size() ? areas.get(from) : null;
        }
        int y = TOP + 32;
        for (BookArea area : areas.subList(Math.min(from, areas.size()),
                Math.min(areas.size(), from + Pages.ATLAS_ROWS))) {
            row(sheet, screen, area, area.equals(selected), y);
            y += 21;
        }
        if (selected != null) {
            screen.state.area = selected.id();
            details(sheet, screen, selected);
        }
        carried(sheet, screen);
    }

    private static void row(Sheet sheet, CompendiumScreen screen, BookArea area, boolean on, int y) {
        LocalPlayer player = Minecraft.getInstance().player;
        String number = Integer.toString(screen.number(Loc.of(Loc.Kind.MAP, area.id())));
        String full = name(screen, area);
        String shown = sheet.cut(full, WIDTH - 30);
        sheet.area(LEFT - 2, y - 2, WIDTH + 4, 20, () -> screen.state.area = area.id(),
                shown.equals(full) ? null : full, (g, over) -> g.drawString(Minecraft.getInstance().font, shown, LEFT,
                        y - 1, over || on ? Sheet.RED : Sheet.INK, false));
        if (on) {
            for (int k = 0; k < 3; k++) sheet.rect(LEFT - 6 + k, y + 2 + k, 1, 5 - k * 2, Sheet.RED);
        }
        sheet.dots(LEFT + sheet.width(shown) + 3, LEFT + WIDTH - sheet.width(number) - 3, y + 5);
        sheet.textRight(number, LEFT + WIDTH, y - 1, Sheet.FADE);
        double x = 0;
        double z = 0;
        int count = 0;
        boolean here = false;
        SquareKey standing = SquareKey.of(player.level().dimension().location(), player.chunkPosition().x,
                player.chunkPosition().z);
        for (BookSquare square : screen.view().squares().values()) {
            if (square.area() != area.id()) continue;
            x += square.key().firstChunkX() * 16 + 256;
            z += square.key().firstChunkZ() * 16 + 256;
            count++;
            here |= square.key().equals(standing);
        }
        String where;
        if (here) {
            where = Lang.tr("atlas.here");
        } else if (count == 0 || !area.dimension().equals(standing.dimension())) {
            where = area.dimension().getPath().replace('_', ' ');
        } else {
            where = Lang.distance(x / count - player.getX(), z / count - player.getZ());
        }
        sheet.text(where, LEFT, y + 9, here ? Sheet.GREEN : Sheet.FADE);
    }

    private static void details(Sheet sheet, CompendiumScreen screen, BookArea area) {
        boolean editing = screen.focus() == CompendiumScreen.Focus.AREA;
        String name = editing ? screen.field().value() : name(screen, area);
        sheet.hit(RIGHT, TOP - 3, WIDTH, 14,
                () -> screen.focus(CompendiumScreen.Focus.AREA, name(screen, area), CompendiumActionPacket.MAX_NAME),
                editing ? null : Lang.tr("atlas.rename"));
        sheet.head(name.isEmpty() ? " " : name, RIGHT, TOP, WIDTH);
        if (editing) NotesSpread.caret(sheet, RIGHT + Math.min(WIDTH, sheet.boldWidth(name)) + 2, TOP - 1);

        int squares = 0;
        int surveyed = 0;
        for (BookSquare square : screen.view().squares().values()) {
            if (square.area() != area.id()) continue;
            squares++;
            surveyed += square.surveyed();
        }
        long veins = screen.data().veins.keySet().stream().filter(key -> {
            BookSquare square = screen.view().squares().get(SquareKey.of(key.dimension(), key.x(), key.z()));
            return square != null && square.area() == area.id();
        }).count();
        long claims = screen.data().claims.keySet().stream().filter(key -> {
            BookSquare square = screen.view().squares().get(SquareKey.of(key.dimension(), key.x(), key.z()));
            return square != null && square.area() == area.id();
        }).count();
        int percent = squares == 0 ? 0 : surveyed * 100 / (squares * SquareKey.CHUNKS * SquareKey.CHUNKS);
        int y = TOP + 17;
        y = sheet.entry(RIGHT, y, WIDTH, Lang.tr("atlas.entry.squares"), Integer.toString(squares), Sheet.INK, null, null);
        y = sheet.entry(RIGHT, y, WIDTH, Lang.tr("atlas.entry.surveyed"), Lang.tr("percent", percent), Sheet.INK,
                null, null);
        y = sheet.entry(RIGHT, y, WIDTH, Lang.tr("atlas.entry.veins"), Long.toString(veins), Sheet.INK, null, null);
        if (screen.hasClaims()) {
            y = sheet.entry(RIGHT, y, WIDTH, Lang.tr("tab.claims"), Long.toString(claims), Sheet.INK, null, null);
        }
        Loc target = Loc.of(Loc.Kind.MAP, area.id());
        sheet.link(Lang.tr("atlas.open", screen.number(target)), RIGHT, y + 2, () -> screen.turn(target), null);
    }

    private static void carried(Sheet sheet, CompendiumScreen screen) {
        List<CarriedMaps.Carried> maps = screen.map().carried().list();
        int y = TOP + 84;
        sheet.bold(Lang.tr("atlas.carried"), RIGHT, y, Sheet.INK);
        y += 13;
        if (!screen.has(BookUpgrade.CARTOGRAPHERS_MAP)) {
            sheet.paragraph(Lang.tr("atlas.needs_upgrade"), RIGHT, y, WIDTH, 10, Sheet.FADE);
            return;
        }
        if (maps.isEmpty()) {
            sheet.paragraph(Lang.tr("atlas.none"), RIGHT, y, WIDTH, 10, Sheet.FADE);
            return;
        }
        int pages = Pages.count(maps.size(), CARRIED_SHOWN);
        screen.state.carriedPage %= pages;
        int page = screen.state.carriedPage;
        if (pages > 1) {
            String label = Lang.tr("atlas.pager", page + 1, pages);
            sheet.link(label, RIGHT + WIDTH - sheet.width(label), TOP + 84,
                    () -> screen.state.carriedPage = (page + 1) % pages, Lang.tr("atlas.more_maps"));
        }
        ItemStack icon = new ItemStack(Items.FILLED_MAP);
        for (CarriedMaps.Carried map : maps.subList(page * CARRIED_SHOWN,
                Math.min(maps.size(), (page + 1) * CARRIED_SHOWN))) {
            sheet.item(icon, RIGHT - 1, y - 2);
            sheet.text(sheet.cut(map.where(), WIDTH - 18), RIGHT + 18, y - 1, Sheet.INK);
            if (map.tooSmall()) {
                sheet.text(Lang.tr("atlas.too_small"), RIGHT + 18, y + 8, Sheet.RED);
                sheet.tip(RIGHT, y - 2, WIDTH, 20, Lang.tr("map.blank.small"));
            } else if (map.opens() == 0 && map.squares().isEmpty()) {
                sheet.text(Lang.tr("atlas.unexplored"), RIGHT + 18, y + 8, Sheet.FADE);
            } else if (map.opens() == 0) {
                sheet.text(Lang.tr("atlas.already"), RIGHT + 18, y + 8, Sheet.FADE);
            } else {
                boolean full = screen.view().squares().size() + map.opens() > screen.view().maxSquares();
                String tape = map.opens() < 0 ? Lang.tr("map.tape") : Lang.count("atlas.tape", map.opens());
                sheet.link(full ? Lang.tr("atlas.full") : tape, RIGHT + 18, y + 8,
                        () -> screen.map().tape(map), null);
            }
            y += 21;
        }
    }
}
