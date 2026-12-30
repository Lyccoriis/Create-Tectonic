package com.lycoris.tectonic.client.compendium;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.StringUtil;
import org.lwjgl.glfw.GLFW;

final class PageField {
    private final StringBuilder text;
    private final int max;
    private int cursor;

    PageField(String value, int max) {
        this.text = new StringBuilder(value);
        this.max = max;
        this.cursor = text.length();
    }

    String value() {
        return text.toString();
    }

    int cursor() {
        return cursor;
    }

    void type(String typed) {
        String clean = StringUtil.filterText(typed);
        String fit = clean.substring(0, Math.clamp(max - text.length(), 0, clean.length()));
        text.insert(cursor, fit);
        cursor += fit.length();
    }

    void key(int key) {
        if (Screen.isPaste(key)) {
            type(Minecraft.getInstance().keyboardHandler.getClipboard());
            return;
        }
        if (Screen.isCopy(key)) {
            Minecraft.getInstance().keyboardHandler.setClipboard(value());
            return;
        }
        switch (key) {
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (cursor > 0) text.deleteCharAt(--cursor);
            }
            case GLFW.GLFW_KEY_DELETE -> {
                if (cursor < text.length()) text.deleteCharAt(cursor);
            }
            case GLFW.GLFW_KEY_LEFT -> cursor = Math.max(0, cursor - 1);
            case GLFW.GLFW_KEY_RIGHT -> cursor = Math.min(text.length(), cursor + 1);
            case GLFW.GLFW_KEY_HOME -> cursor = 0;
            case GLFW.GLFW_KEY_END -> cursor = text.length();
            default -> {}
        }
    }
}
