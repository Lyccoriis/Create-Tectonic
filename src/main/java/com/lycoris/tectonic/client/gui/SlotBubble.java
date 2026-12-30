package com.lycoris.tectonic.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public record SlotBubble(int x, int y, int columns, int rows, int anchorX, int anchorY,
                         boolean gray) {
    private static final int BORDER = 7;
    private static final int CELL = 18;
    private static final int ARROW_HEIGHT = 8;

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("create", "textures/gui/player_inventory.png");
    private static final int SOURCE_WIDTH = 176;
    private static final int SOURCE_HEIGHT = 100;

    private static final float RED = 228 / 255f;
    private static final float GREEN = 221 / 255f;
    private static final float BLUE = 210 / 255f;
    private static final int GRAY_FILL = 0xFFB1ABA3;
    private static final int GRAY_LIGHT = 0xFFE4DDD2;
    private static final int WHITE_FILL = 0xFFC6C6C6;
    private static final int WHITE_LIGHT = 0xFFFFFFFF;
    private static final int LINE = 0xFF000000;

    public static SlotBubble at(int anchorX, int anchorY, int columns, int rows, boolean preferBelow,
                                int screenWidth, int screenHeight, boolean gray) {
        int width = columns * CELL + 2 * BORDER;
        int height = rows * CELL + 2 * BORDER;
        int below = anchorY + 16 + ARROW_HEIGHT;
        int above = anchorY - ARROW_HEIGHT - 2 - height;
        boolean fitsBelow = below + height <= screenHeight;
        boolean goBelow = preferBelow ? fitsBelow || above < 0 : above < 0;
        int x = Mth.clamp(anchorX + 8 - width / 2, 0, Math.max(0, screenWidth - width));
        return new SlotBubble(x, goBelow ? below : above, columns, rows, anchorX, anchorY, gray);
    }

    private int width() {
        return columns * CELL + 2 * BORDER;
    }

    private int height() {
        return rows * CELL + 2 * BORDER;
    }

    public boolean contains(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width() && mouseY >= y && mouseY < y + height();
    }

    public int cellAt(double mouseX, double mouseY) {
        int column = Math.floorDiv((int) mouseX - x - BORDER, CELL);
        int row = Math.floorDiv((int) mouseY - y - BORDER, CELL);
        if (column < 0 || column >= columns || row < 0 || row >= rows) return -1;
        return row * columns + column;
    }

    public int itemX(int cell) {
        return x + BORDER + 1 + cell % columns * CELL;
    }

    public int itemY(int cell) {
        return y + BORDER + 1 + cell / columns * CELL;
    }

    public void highlight(GuiGraphics graphics, int cell) {
        AbstractContainerScreen.renderSlotHighlight(graphics, itemX(cell), itemY(cell), 200);
    }

    public void draw(GuiGraphics graphics) {
        int right = x + width() - BORDER;
        int bottom = y + height() - BORDER;
        int innerWidth = width() - 2 * BORDER;
        int innerHeight = height() - 2 * BORDER;
        graphics.fill(x + BORDER, y + BORDER, right, bottom, fill());
        tint(graphics);
        graphics.blit(TEXTURE, x, y, 0, 0, BORDER, BORDER);
        graphics.blit(TEXTURE, right, y, SOURCE_WIDTH - BORDER, 0, BORDER, BORDER);
        graphics.blit(TEXTURE, x, bottom, 0, SOURCE_HEIGHT - BORDER, BORDER, BORDER);
        graphics.blit(TEXTURE, right, bottom, SOURCE_WIDTH - BORDER, SOURCE_HEIGHT - BORDER, BORDER, BORDER);
        graphics.blit(TEXTURE, x + BORDER, y, innerWidth, BORDER, 80, 0, 8, BORDER, 256, 256);
        graphics.blit(TEXTURE, x + BORDER, bottom, innerWidth, BORDER, 80, SOURCE_HEIGHT - BORDER, 8, BORDER, 256, 256);
        graphics.blit(TEXTURE, x, y + BORDER, BORDER, innerHeight, 0, 8, BORDER, 8, 256, 256);
        graphics.blit(TEXTURE, right, y + BORDER, BORDER, innerHeight, SOURCE_WIDTH - BORDER, 8, BORDER, 8, 256, 256);
        for (int cell = 0; cell < columns * rows; cell++) {
            graphics.blit(TEXTURE, itemX(cell) - 1, itemY(cell) - 1, BORDER, 17, CELL, CELL);
        }
        if (y > anchorY) {
            graphics.setColor(1, 1, 1, 1);
            arrowUp(graphics, anchorX + 8);
        } else {
            graphics.blit(TEXTURE, anchorX, y + height() - 4, 44, 96, 16, 12);
            graphics.setColor(1, 1, 1, 1);
        }
    }

    private int fill() {
        return gray ? GRAY_FILL : WHITE_FILL;
    }

    private void tint(GuiGraphics graphics) {
        if (gray) graphics.setColor(RED, GREEN, BLUE, 1);
    }

    private void arrowUp(GuiGraphics graphics, int center) {
        int light = gray ? GRAY_LIGHT : WHITE_LIGHT;
        for (int row = 0; row < ARROW_HEIGHT; row++) {
            int line = y - ARROW_HEIGHT + row;
            int half = row + 1;
            graphics.fill(center - half, line, center + half, line + 1, LINE);
            if (half > 1) graphics.fill(center - half + 1, line, center + half - 1, line + 1, light);
            if (half > 3) graphics.fill(center - half + 3, line, center + half - 3, line + 1, fill());
        }
        graphics.fill(center - 9, y, center + 9, y + 1, light);
        for (int row = 0; row < 3; row++) {
            graphics.fill(center - 7 + row, y + row, center + 7 - row, y + row + 1, fill());
        }
    }
}
