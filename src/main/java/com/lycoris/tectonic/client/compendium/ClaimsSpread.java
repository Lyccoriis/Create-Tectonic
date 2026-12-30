package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.CompendiumActionPacket;
import com.lycoris.tectonic.content.compendium.book.BookDrill;
import com.lycoris.tectonic.content.compendium.book.DrillState;
import com.lycoris.tectonic.content.drill.DrillStatus;
import net.minecraft.client.Minecraft;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class ClaimsSpread {
    private static final int LEFT = 33;
    private static final int RIGHT = 177;
    private static final int WIDTH = 124;
    private static final int TOP = 21;
    private static final String[] GROUPS = {"all", "needs", "soon", "running", "idle", "spent"};

    private ClaimsSpread() {}

    static String groupName(int group) {
        return Lang.tr("group." + GROUPS[group]);
    }

    static boolean inGroup(BookData.Claim claim, int group) {
        return switch (group) {
            case 1 -> claim.rank() < BookData.DRY_SOON;
            case 2 -> claim.rank() == BookData.DRY_SOON;
            case 3 -> claim.rank() == BookData.RUNNING;
            case 4 -> claim.rank() == BookData.IDLE;
            case 5 -> claim.rank() == BookData.SPENT;
            default -> true;
        };
    }

    static List<BookData.Claim> list(CompendiumScreen screen) {
        String query = screen.state.query.toLowerCase(Locale.ROOT);
        return screen.data().claims.values().stream()
                .filter(claim -> inGroup(claim, screen.state.group))
                .filter(claim -> query.isEmpty() || matches(screen, claim, query))
                .toList();
    }

    private static boolean matches(CompendiumScreen screen, BookData.Claim claim, String query) {
        BookData.Vein vein = screen.data().vein(claim.key());
        String text = String.join(" ", claim.name(), OreLook.of(claim.claim().ore()).name(), claim.claim().ore(),
                claim.state(), vein == null ? "" : vein.biome() + " " + vein.notes());
        return text.toLowerCase(Locale.ROOT).contains(query);
    }

    static void build(Sheet sheet, CompendiumScreen screen) {
        CompendiumViewState state = screen.state;
        List<BookData.Claim> claims = list(screen);
        sheet.head(state.group == 0 ? Lang.tr("tab.claims") : groupName(state.group), LEFT, TOP, WIDTH);
        if (!state.query.isEmpty() || screen.focus() == CompendiumScreen.Focus.FIND) {
            NotesSpread.finder(sheet, screen, LEFT);
        } else {
            sheet.text(Lang.count("claims.count", claims.size()), LEFT, TOP + 17, Sheet.FADE);
            if (state.group == 0) {
                long bad = claims.stream().filter(claim -> claim.rank() < BookData.RUNNING).count();
                sheet.textRight(bad > 0 ? Lang.tr("claims.need_look", bad) : Lang.tr("claims.all_fine"),
                        LEFT + WIDTH, TOP + 17, bad > 0 ? Sheet.RED : Sheet.GREEN);
            }
        }
        int from = state.loc.index() * Pages.CLAIM_ROWS;
        if (from >= claims.size()) {
            sheet.text(Lang.tr("claims.nothing"), LEFT, TOP + 34, Sheet.FADE);
            return;
        }
        List<BookData.Claim> shown = claims.subList(from, Math.min(claims.size(), from + Pages.CLAIM_ROWS));
        BookData.Claim selected = shown.stream().filter(claim -> claim.key().equals(state.claim)).findFirst()
                .orElse(shown.getFirst());
        state.claim = selected.key();
        int y = TOP + 32;
        for (BookData.Claim claim : shown) {
            row(sheet, screen, claim, claim == selected, y);
            y += 20;
        }
        details(sheet, screen, selected);
    }

    private static void row(Sheet sheet, CompendiumScreen screen, BookData.Claim claim, boolean on, int y) {
        String name = sheet.cut(claim.name(), WIDTH - 20);
        sheet.area(LEFT - 2, y - 2, WIDTH + 4, 20, () -> {
            screen.state.claim = claim.key();
            screen.undo = null;
        }, name.equals(claim.name()) ? null : claim.name(), (g, over) -> g.drawString(Minecraft.getInstance().font,
                name, LEFT + 20, y - 1, over || on ? Sheet.RED : Sheet.INK, false));
        if (on) {
            for (int i = 0; i < 3; i++) sheet.rect(LEFT - 6 + i, y + 2 + i, 1, 5 - i * 2, Sheet.RED);
        }
        sheet.item(OreLook.of(claim.claim().ore()).stack(), LEFT, y - 1);
        sheet.text(sheet.cut(claim.state(), WIDTH - 20), LEFT + 20, y + 9, claim.color());
    }

    private static void details(Sheet sheet, CompendiumScreen screen, BookData.Claim claim) {
        int left = claim.claim().reserve();
        double perHour = claim.perHour();
        sheet.head(claim.name(), RIGHT, TOP, WIDTH);
        int y = TOP + 19;
        y = sheet.entry(RIGHT, y, WIDTH, Lang.tr("claims.left_label"), Lang.number(left),
                left > 0 ? Sheet.INK : Sheet.RED, null, Lang.tr("claims.of", Lang.number(claim.claim().capacity())));
        y = sheet.entry(RIGHT, y, WIDTH, Lang.tr("claims.per_hour"),
                perHour > 0 ? Lang.number(Math.round(perHour)) : Lang.tr("claims.none"), Sheet.INK, null,
                Lang.tr("claims.per_hour_tip"));
        String dry;
        if (left <= 0) {
            dry = Lang.tr("claims.empty");
        } else {
            dry = perHour > 0 ? Lang.hours(left / perHour) : Lang.tr("claims.never");
        }
        y = sheet.entry(RIGHT, y, WIDTH, Lang.tr("claims.dry_in"), dry, left > 0 ? Sheet.INK : Sheet.RED, null, null);
        drills(sheet, screen, claim, y + 5);
        links(sheet, screen, claim);
    }

    private static int urgency(BookDrill drill) {
        if (drill.state() == DrillState.GONE) return 2;
        if (BookData.isBad(drill.status())) return 3;
        return drill.status() == DrillStatus.WORKING ? 0 : 1;
    }

    private static void drills(Sheet sheet, CompendiumScreen screen, BookData.Claim claim, int y) {
        long now = Minecraft.getInstance().level.getGameTime();
        sheet.bold(Lang.tr("claims.drills"), RIGHT, y, Sheet.INK);
        y += 12;
        List<BookDrill> drills = claim.drills();
        int room = drills.size() > 5 ? 4 : 5;
        List<BookDrill> shown = drills.stream().sorted(Comparator.comparingInt(ClaimsSpread::urgency).reversed())
                .limit(room).toList();
        for (BookDrill drill : shown) {
            drill(sheet, screen, drill, now, y);
            y += 12;
        }
        if (drills.isEmpty()) {
            sheet.text(Lang.tr("claims.none_bound"), RIGHT + 9, y, Sheet.FADE);
        }
        if (drills.size() > shown.size()) {
            sheet.link(Lang.tr("claims.more", drills.size() - shown.size()), RIGHT + 9, y,
                    () -> screen.map().show(claim.claim().dimension(), claim.claim().motherX(),
                            claim.claim().motherZ()), Lang.tr("claims.show_all"));
        }
    }

    private static void drill(Sheet sheet, CompendiumScreen screen, BookDrill drill, long now, int y) {
        int urgency = urgency(drill);
        int color = urgency == 3 ? Sheet.RED : urgency == 0 ? Sheet.GREEN : Sheet.AMBER;
        int textColor = urgency == 0 ? Sheet.INK : color;
        String ago = Lang.ago(Math.max(0, now - drill.lastSeen()));
        String words;
        String tip;
        if (drill.state() == DrillState.GONE) {
            words = Lang.tr("claims.gone");
            tip = Lang.tr("claims.gone_tip");
        } else if (drill.state() == DrillState.UNLOADED) {
            words = Lang.tr("claims.unloaded", BookData.status(drill.status()), ago);
            tip = Lang.tr("claims.unloaded_tip", ago);
        } else {
            words = BookData.status(drill.status());
            tip = Lang.tr("claims.show");
        }
        String shown = sheet.cut(words, WIDTH - 22);
        sheet.area(RIGHT - 2, y - 2, WIDTH - 9, 12,
                () -> screen.map().show(drill.pos().dimension().location(), drill.pos().pos().getX() >> 4,
                        drill.pos().pos().getZ() >> 4),
                shown.equals(words) ? tip : words + ". " + tip, (g, over) -> g.drawString(Minecraft.getInstance().font,
                        shown, RIGHT + 9, y, over ? Sheet.RED : textColor, false));
        sheet.rect(RIGHT + 1, y + 2, 4, 4, color);
        sheet.area(RIGHT + WIDTH - 10, y - 2, 12, 12, () -> {
            screen.undo = drill.state() == DrillState.GONE ? null : drill;
            screen.send(CompendiumActionPacket.unbindDrill(screen.getMenu().containerId, drill.pos()));
            screen.say(Lang.tr(drill.state() == DrillState.GONE ? "toast.gone_removed" : "toast.unbound"));
        }, Lang.tr("claims.unbind"), (g, over) -> g.drawString(Minecraft.getInstance().font, "x", RIGHT + WIDTH - 6,
                y - 1, over ? Sheet.RED : Sheet.LINE, false));
    }

    private static void links(Sheet sheet, CompendiumScreen screen, BookData.Claim claim) {
        BookDrill undo = screen.undo;
        boolean empty = claim.drills().isEmpty();
        if (undo != null && undo.claim().equals(claim.key())) {
            sheet.link(Lang.tr("claims.undo"), RIGHT, TOP + (empty ? 124 : 137), () -> {
                screen.send(CompendiumActionPacket.rebindDrill(screen.getMenu().containerId, undo.pos()));
                screen.undo = null;
            }, null);
        }
        if (empty) {
            sheet.link(Lang.tr("claims.close"), RIGHT, TOP + 137, () -> {
                screen.send(CompendiumActionPacket.closeClaim(screen.getMenu().containerId, claim.key()));
                screen.undo = null;
                screen.say(Lang.tr("toast.closed"));
            }, Lang.tr("claims.close_tip"));
        }
        if (screen.data().vein(claim.key()) != null) {
            sheet.link(Lang.tr("claims.note", screen.number(Loc.vein(claim.key()))), RIGHT, TOP + 150,
                    () -> screen.turn(Loc.vein(claim.key())), null);
        }
    }
}
