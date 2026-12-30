package com.lycoris.tectonic.client;

import com.lycoris.tectonic.client.compendium.CompendiumViewState;
import com.lycoris.tectonic.client.jei.TectonicJEIPlugin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

public final class ClientAccess {
    private ClientAccess() {
    }

    public static boolean hasShiftDown() {
        return Screen.hasShiftDown();
    }

    public static Player localPlayer() {
        return Minecraft.getInstance().player;
    }

    public static void oreTableChanged() {
        CompendiumViewState.oreTableChanged();
        if (ModList.get().isLoaded("jei")) TectonicJEIPlugin.refresh();
    }
}
