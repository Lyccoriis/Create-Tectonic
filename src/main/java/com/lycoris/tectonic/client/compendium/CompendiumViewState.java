package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.compendium.book.BookKey;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(value = Dist.CLIENT, modid = CreateTectonic.MOD_ID)
public final class CompendiumViewState {
    private static final Map<UUID, CompendiumViewState> BOOKS = new HashMap<>();

    static final int NO_VIEW = -1;

    Loc loc = Loc.of(Loc.Kind.INDEX, 0);
    String query = "";
    @Nullable String ore;
    int sort;
    int group;
    int mode = 1;
    boolean borders = true;
    boolean drills = true;
    boolean reads;
    boolean fullscreen;
    int zoom = 2;
    @Nullable BookKey vein;
    @Nullable BookKey claim;
    @Nullable BookKey compass;
    int area;
    int carriedPage;
    final Set<BookKey> bookmarks = new LinkedHashSet<>();
    final Map<Integer, double[]> cameras = new HashMap<>();

    private CompendiumViewState() {}

    public static void oreTableChanged() {
        OreLook.clear();
    }

    static CompendiumViewState of(UUID bookId) {
        return BOOKS.computeIfAbsent(bookId, id -> new CompendiumViewState());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        BOOKS.clear();
        OreLook.clear();
    }
}
