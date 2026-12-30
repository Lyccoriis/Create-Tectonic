package com.lycoris.tectonic.client.compendium;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class Sheet {
    static final int INK = 0xFF3B2413;
    static final int FADE = 0xFF8B7757;
    static final int RED = 0xFFA5301F;
    static final int GREEN = 0xFF4C7030;
    static final int AMBER = 0xFFA8660F;
    static final int BLUE = 0xFF2C5B88;
    static final int LINE = 0xFFD8C496;
    static final int DOT = 0xFFB9A274;
    static final int CREAM = 0xFFFBF3DC;
    static final int FRAME = 0xFF5B4326;
    private static final int DOT_STEP = 3;
    private static final int SEAM = 0xFFEBDCB4;
    private static final int STITCH_STEP = 6;
    private static final int STITCH_DARK = 0xFF8C1A12;
    private static final int STITCH_RED = 0xFFC22A1C;
    private static final Runnable SOLID = () -> {};

    public interface Paint {
        void draw(GuiGraphics g, boolean over);
    }

    private record Element(int x, int y, int w, int h, int z, Paint paint, @Nullable Runnable click,
                           @Nullable Supplier<String> tip) {
        boolean contains(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Element> elements = new ArrayList<>();
    private final Font font = Minecraft.getInstance().font;
    private int depth;
    private int hovered = -1;

    void clear() {
        elements.clear();
        depth = 0;
    }

    void raise(int by) {
        depth += by;
    }

    void paint(Paint paint) {
        elements.add(new Element(0, 0, 0, 0, depth, paint, null, null));
    }

    void area(int x, int y, int w, int h, @Nullable Runnable click, @Nullable String tip, Paint paint) {
        live(x, y, w, h, click, tip == null ? null : () -> tip, paint);
    }

    void live(int x, int y, int w, int h, @Nullable Runnable click, @Nullable Supplier<String> tip, Paint paint) {
        elements.add(new Element(x, y, w, h, depth, paint, click, tip));
    }

    void hit(int x, int y, int w, int h, Runnable click, @Nullable String tip) {
        area(x, y, w, h, click, tip, (g, over) -> {});
    }

    void tip(int x, int y, int w, int h, String tip) {
        area(x, y, w, h, SOLID, tip, (g, over) -> {});
    }

    void rect(int x, int y, int w, int h, int color) {
        paint((g, over) -> g.fill(x, y, x + w, y + h, color));
    }

    void sprite(Art art, int x, int y) {
        paint((g, over) -> art.draw(g, x, y));
    }

    void tilted(Art art, int x, int y, float degrees) {
        paint((g, over) -> {
            g.pose().pushPose();
            g.pose().translate(x + art.w() / 2f, y + art.h() / 2f, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
            art.draw(g, -art.w() / 2, -art.h() / 2);
            g.pose().popPose();
        });
    }

    void item(ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            sprite(Art.UNKNOWN, x, y);
            return;
        }
        paint((g, over) -> {
            g.renderItem(stack, x, y);
            RenderSystem.enableBlend();
        });
    }

    int width(String text) {
        return font.width(text);
    }

    int boldWidth(String text) {
        return font.width(Component.literal(text).withStyle(Style.EMPTY.withBold(true)));
    }

    int text(String text, int x, int y, int color) {
        paint((g, over) -> g.drawString(font, text, x, y, color, false));
        return x + width(text);
    }

    int bold(String text, int x, int y, int color) {
        Component component = Component.literal(text).withStyle(Style.EMPTY.withBold(true));
        paint((g, over) -> g.drawString(font, component, x, y, color, false));
        return x + font.width(component);
    }

    void textRight(String text, int right, int y, int color) {
        text(text, right - width(text), y, color);
    }

    void textCenter(String text, int center, int y, int color) {
        text(text, center - width(text) / 2, y, color);
    }

    String cut(String text, int max) {
        if (width(text) <= max) return text;
        return font.plainSubstrByWidth(text, Math.max(0, max - width("..."))) + "...";
    }

    String cutBold(String text, int max) {
        if (boldWidth(text) <= max) return text;
        String cut = text;
        while (!cut.isEmpty() && boldWidth(cut + "...") > max) cut = cut.substring(0, cut.length() - 1);
        return cut + "...";
    }

    List<String> wrap(String text, int max) {
        List<String> lines = new ArrayList<>();
        font.getSplitter().splitLines(text, max, Style.EMPTY).forEach(line -> lines.add(line.getString()));
        return lines;
    }

    int paragraph(String text, int x, int y, int max, int step, int color) {
        for (String line : wrap(text, max)) {
            text(line, x, y, color);
            y += step;
        }
        return y;
    }

    void dots(int from, int to, int y) {
        paint((g, over) -> {
            for (int x = (from + DOT_STEP - 1) / DOT_STEP * DOT_STEP; x < to; x += DOT_STEP) {
                g.fill(x, y, x + 1, y + 1, DOT);
            }
        });
    }

    int entry(int x, int y, int w, String label, String value, int color, @Nullable Runnable click,
              @Nullable String tip) {
        String shownValue = cut(value, w - width(label) - 8);
        int room = w - width(shownValue) - 8;
        String shownLabel = cut(label, room);
        int labelEnd = x + width(shownLabel);
        int valueStart = x + w - width(shownValue);
        if (click != null || tip != null) {
            area(x, y - 2, w, 11, click == null ? SOLID : click, tip, (g, over) ->
                    g.drawString(font, shownLabel, x, y, over && click != null ? RED : INK, false));
        } else {
            text(shownLabel, x, y, INK);
        }
        dots(labelEnd + 3, valueStart - 3, y + 6);
        text(shownValue, valueStart, y, color);
        return y + 12;
    }

    void link(String text, int x, int y, Runnable click, @Nullable String tip) {
        link(text, x, y, BLUE, click, tip);
    }

    void link(String text, int x, int y, int color, Runnable click, @Nullable String tip) {
        int w = width(text);
        area(x - 1, y - 1, w + 2, 10, click, tip, (g, over) -> {
            int shown = over ? RED : color;
            g.drawString(font, text, x, y, shown, false);
            g.fill(x, y + 8, x + w, y + 9, shown);
        });
    }

    void head(String text, int x, int y, int w) {
        String shown = cutBold(text, w);
        bold(shown, x, y, RED);
        sprite(Art.RULE, x, y + 10);
        if (!shown.equals(text)) tip(x, y - 1, w, 10, text);
    }

    interface Fill {
        void fill(int x0, int y0, int x1, int y1, int color);
    }

    static void stitched(GuiGraphics g, int x, int y, int w, int h) {
        stitched(g::fill, x, y, w, h);
    }

    static void stitched(Fill g, int x, int y, int w, int h) {
        g.fill(x + 1, y, x + w - 1, y + h, CREAM);
        g.fill(x, y + 1, x + w, y + h - 1, CREAM);
        g.fill(x + 2, y + 1, x + w - 2, y + 2, SEAM);
        g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, SEAM);
        g.fill(x + 1, y + 2, x + 2, y + h - 2, SEAM);
        g.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, SEAM);
        int across = (w - 4) / STITCH_STEP;
        int at = x + 3 + (w - 4 - across * STITCH_STEP) / 2;
        for (int i = 0; i < across; i++, at += STITCH_STEP) {
            for (int row : new int[] {y + 1, y + h - 2}) {
                g.fill(at, row, at + 1, row + 1, STITCH_DARK);
                g.fill(at + 1, row, at + 4, row + 1, STITCH_RED);
            }
        }
        int down = (h - 4) / STITCH_STEP;
        at = y + 3 + (h - 4 - down * STITCH_STEP) / 2;
        for (int i = 0; i < down; i++, at += STITCH_STEP) {
            for (int column : new int[] {x + 1, x + w - 2}) {
                g.fill(column, at, column + 1, at + 1, STITCH_DARK);
                g.fill(column, at + 1, column + 1, at + 4, STITCH_RED);
            }
        }
    }

    private int topAt(int mx, int my) {
        for (int i = elements.size() - 1; i >= 0; i--) {
            Element element = elements.get(i);
            if ((element.click != null || element.tip != null) && element.contains(mx, my)) return i;
        }
        return -1;
    }

    @Nullable
    String render(GuiGraphics g, int mx, int my) {
        hovered = topAt(mx, my);
        int size = elements.size();
        for (int i = 0; i < size; i++) {
            Element element = elements.get(i);
            if (element.z != 0) {
                g.pose().pushPose();
                g.pose().translate(0, 0, element.z);
            }
            element.paint.draw(g, i == hovered);
            if (element.z != 0) g.pose().popPose();
        }
        Supplier<String> tip = hovered < 0 ? null : elements.get(hovered).tip;
        return tip == null ? null : tip.get();
    }

    boolean click(int mx, int my) {
        int index = topAt(mx, my);
        if (index < 0 || elements.get(index).click == null) return false;
        elements.get(index).click.run();
        return true;
    }
}
