package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.CreateTectonic;
import net.minecraft.resources.ResourceLocation;

enum PlayerMark {
    HERE("player"),
    OFF_MAP("player_off_map"),
    FAR("player_off_limits");

    static final int SIZE = 8;
    private static final double FAR_AT = 5;

    final ResourceLocation texture;

    PlayerMark(String name) {
        texture = ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID,
                "textures/gui/compendium/map/" + name + ".png");
    }

    static PlayerMark of(double halvesX, double halvesZ) {
        double out = Math.max(Math.abs(halvesX), Math.abs(halvesZ));
        if (out <= 1) return HERE;
        return out <= FAR_AT ? OFF_MAP : FAR;
    }
}
