package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.CompendiumActionPacket;
import com.lycoris.tectonic.content.compendium.CompendiumMenu;
import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import com.lycoris.tectonic.content.compendium.book.SquareKey;
import com.lycoris.tectonic.content.ore.Grade;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

import java.util.List;

final class VeinSpread {
    private static final int LEFT = 33;
    private static final int RIGHT = 177;
    private static final int WIDTH = 124;
    private static final int TOP = 21;
    private static final int READINGS = 4;
    private static final int NOTE_LINES = 5;
    private static final int MAP_HEIGHT = 70;
    private static final int MAX_TILT = 25;

    private VeinSpread() {}

    static void build(Sheet sheet, CompendiumScreen screen) {
        BookData.Vein vein = screen.data().vein(screen.state.loc.vein());
        if (vein == null) return;
        screen.state.vein = vein.key();
        facts(sheet, screen, vein);
        sketch(sheet, screen, vein);
        notes(sheet, screen, vein);
    }

    private static void facts(Sheet sheet, CompendiumScreen screen, BookData.Vein vein) {
        OreLook ore = OreLook.of(vein.ore());
        sheet.head(vein.name(), LEFT, TOP, WIDTH - 18);
        sheet.item(ore.stack(), LEFT + WIDTH - 14, TOP - 5);
        BookData.Claim claim = screen.data().claims.get(vein.key());
        int y = TOP + 19;
        y = sheet.entry(LEFT, y, WIDTH, Lang.tr("vein.ore"), ore.name(), Sheet.INK, null, null);
        y = sheet.entry(LEFT, y, WIDTH, Lang.tr("vein.grade"), vein.best().label().getString(),
                vein.best().compareTo(Grade.GOOD) >= 0 ? Sheet.GREEN : Sheet.AMBER, null, null);
        y = sheet.entry(LEFT, y, WIDTH, Lang.tr("vein.biome"), biome(vein.biome()), Sheet.INK, null, null);
        y = sheet.entry(LEFT, y, WIDTH, Lang.tr("vein.middle"),
                Lang.tr("vein.position", vein.blockX(), vein.blockZ()), Sheet.INK, null, null);
        if (claim != null) {
            y = sheet.entry(LEFT, y, WIDTH, Lang.tr("vein.pool"), Lang.number(claim.claim().reserve()), Sheet.INK, null,
                    Lang.tr("vein.measured", Lang.number(claim.claim().reserve()),
                            Lang.number(claim.claim().capacity())));
        } else {
            long rough = Math.max(1000, Math.round(vein.reserve() / 1000.0) * 1000);
            y = sheet.entry(LEFT, y, WIDTH, Lang.tr("vein.pool"), Lang.tr("vein.about", Lang.number(rough)),
                    Sheet.INK, null, Lang.tr("vein.guess"));
        }
        readings(sheet, vein.readings(), y + 5);

        if (screen.confirmTear) {
            int x = sheet.text(Lang.tr("vein.tear_confirm"), LEFT, TOP + 150, Sheet.RED);
            sheet.link(Lang.tr("yes"), Math.max(x + 4, LEFT + 72), TOP + 150, Sheet.RED, () -> tear(screen, vein), null);
            sheet.link(Lang.tr("no"), Math.max(x + 26, LEFT + 100), TOP + 150, () -> screen.confirmTear = false, null);
        } else if (claim != null) {
            sheet.link(Lang.tr("vein.see_claim", screen.number(Loc.of(Loc.Kind.CLAIMS, 0))), LEFT, TOP + 150,
                    () -> screen.openClaim(vein.key()), null);
        }
    }

    private static void readings(Sheet sheet, List<BookData.Reading> readings, int y) {
        sheet.bold(Lang.tr("vein.readings"), LEFT, y, Sheet.INK);
        y += 12;
        for (BookData.Reading reading : readings.subList(0, Math.min(READINGS, readings.size()))) {
            sheet.text(Lang.tr("vein.day", reading.day()), LEFT, y, Sheet.FADE);
            int end = sheet.text(reading.grade().label().getString(), LEFT + 40, y, Sheet.INK);
            sheet.textRight(sheet.cut(reading.who(), LEFT + WIDTH - end - 4), LEFT + WIDTH, y, Sheet.FADE);
            sheet.tip(LEFT, y - 1, WIDTH, 11, reading.yield() < 0
                    ? Lang.tr("vein.chunk", reading.x(), reading.z())
                    : Lang.tr("vein.chunk_yield", reading.x(), reading.z(), reading.yield()));
            y += 11;
        }
    }

    private static void tear(CompendiumScreen screen, BookData.Vein vein) {
        CompendiumMenu menu = screen.getMenu();
        for (CompoundTag sample : vein.samples()) {
            screen.send(CompendiumActionPacket.deleteSample(menu.containerId, sample.getInt("id")));
        }
        screen.confirmTear = false;
        screen.turn(Loc.of(Loc.Kind.NOTES, 0));
    }

    private static void sketch(Sheet sheet, CompendiumScreen screen, BookData.Vein vein) {
        int y = TOP + 3;
        sheet.rect(RIGHT - 1, y - 1, WIDTH + 2, MAP_HEIGHT + 2, Sheet.FRAME);
        SquareKey square = SquareKey.of(vein.key().dimension(), vein.key().x(), vein.key().z());
        if (screen.view().squares().containsKey(square)) {
            screen.map().mini(sheet, vein.key(), RIGHT, y, WIDTH, MAP_HEIGHT);
        } else {
            sheet.paint((g, over) -> {
                g.fill(RIGHT, y, RIGHT + WIDTH, y + MAP_HEIGHT, 0xFFEFE2BD);
                for (int i = 0; i < WIDTH; i += 6) {
                    for (int j = i % 5 == 0 ? 0 : 5 - i % 5; j < MAP_HEIGHT; j += 5) {
                        g.fill(RIGHT + i, y + j, RIGHT + i + 1, y + j + 1, 0xFFDDCB9A);
                    }
                }
                g.fill(RIGHT + 20, y + 27 - 3, RIGHT + 104, y + 42 - 3, 0xFFEFE2BD);
            });
            sheet.textCenter(Lang.tr("vein.no_map"), RIGHT + 62, TOP + 31, Sheet.FADE);
        }
        RandomSource random = RandomSource.create(vein.key().hashCode());
        sheet.tilted(Art.TAPE, RIGHT - 5, y - 4, random.nextInt(-MAX_TILT, MAX_TILT + 1));
        sheet.tilted(Art.TAPE, RIGHT + WIDTH - 13, y - 4, random.nextInt(-MAX_TILT, MAX_TILT + 1));
    }

    private static void notes(Sheet sheet, CompendiumScreen screen, BookData.Vein vein) {
        int y = TOP + 82;
        boolean editing = screen.focus() == CompendiumScreen.Focus.NOTE;
        boolean quill = screen.has(BookUpgrade.FIELD_QUILL);
        if (quill) {
            sheet.hit(RIGHT, y - 2, WIDTH, 76, () -> screen.focus(CompendiumScreen.Focus.NOTE, vein.notes(),
                    CompendiumActionPacket.MAX_NOTES), editing ? null : Lang.tr("vein.write"));
        }
        sheet.bold(Lang.tr("vein.notes"), RIGHT, y, Sheet.INK);
        for (int i = 0; i < NOTE_LINES; i++) sheet.rect(RIGHT, y + 21 + i * 12, WIDTH, 1, 0xFFCFDCD6);
        String text = editing ? screen.field().value() : vein.notes();
        if (text.isEmpty() && !editing) {
            if (quill) sheet.text("...", RIGHT + 1, y + 13, Sheet.FADE);
            else sheet.paragraph(Lang.tr("vein.needs_quill"), RIGHT + 1, y + 13, WIDTH - 2, 12, Sheet.FADE);
            return;
        }
        List<String> lines = sheet.wrap(text, WIDTH - 2);
        int caretLine = 0;
        String beforeCaret = "";
        if (editing) {
            List<String> before = sheet.wrap(text.substring(0, screen.field().cursor()), WIDTH - 2);
            if (!before.isEmpty()) {
                caretLine = before.size() - 1;
                beforeCaret = before.getLast();
            }
        }
        int first = Math.max(0, caretLine - NOTE_LINES + 1);
        for (int i = first; i < Math.min(lines.size(), first + NOTE_LINES); i++) {
            sheet.text(lines.get(i), RIGHT + 1, y + 13 + (i - first) * 12, Sheet.BLUE);
        }
        if (!editing && lines.size() > NOTE_LINES) sheet.tip(RIGHT, y + 13, WIDTH, 60, text);
        if (editing) NotesSpread.caret(sheet, RIGHT + 1 + sheet.width(beforeCaret), y + 12 + (caretLine - first) * 12);
    }

    static String biome(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        return key == null ? id : Component.translatable(Util.makeDescriptionId("biome", key)).getString();
    }
}
