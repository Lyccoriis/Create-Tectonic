package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.CreateTectonic;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

record Art(ResourceLocation texture, int w, int h) {
    static final Art COVER = of("cover_black", 306, 198);
    static final Art PAGES = of("pages", 284, 184);
    static final Art STACK = of("page_stack", 6, 184);
    static final Art TITLE = of("title", 111, 18);
    static final Art RULE = of("rule", 124, 5);
    static final Art TAPE = of("tape", 20, 8);
    static final Art RIBBON = of("ribbon", 11, 24);
    static final Art ALERT = of("alert", 5, 5);
    static final Art UNKNOWN = of("unknown", 16, 16);
    static final Art DIVIDER = of("divider", 18, 28);
    static final Art DIVIDER_ON = of("divider_on", 18, 28);
    static final Art DIVIDER_DARK = of("divider_dark", 18, 28);
    static final Art DIVIDER_DARK_ON = of("divider_dark_on", 18, 28);
    static final int LAYER_SIZE = 13;
    static final Art TAG = of("tag_black", 24, 17);
    static final Art TAG_ON = of("tag_on", 24, 17);

    static Art of(String name, int w, int h) {
        return new Art(ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID,
                "textures/gui/compendium/" + name + ".png"), w, h);
    }

    static Art tab(String color) {
        return of("tab_" + color, 24, 17);
    }

    static Art icon(String name) {
        return of("icon_" + name, 12, 12);
    }

    static Art mini(String name) {
        return of("mini_" + name, 9, 9);
    }

    static Art layer(String name) {
        return of("layer_" + name, LAYER_SIZE, LAYER_SIZE);
    }

    static Art curl(int size, String side) {
        return of("curl_" + size + "_" + side, size == 9 ? 11 : 16, size == 9 ? 11 : 16);
    }

    void draw(GuiGraphics g, int x, int y) {
        g.blit(texture, x, y, 0, 0, w, h, w, h);
    }
}
