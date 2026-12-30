package com.lycoris.tectonic.content.pneumatics;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DrillMiningTracker {
    private static final Set<UUID> DRILLING_PLAYERS =
            Collections.newSetFromMap(new ConcurrentHashMap<>());

    public static void setDrilling(UUID playerId, boolean drilling) {
        if (drilling) DRILLING_PLAYERS.add(playerId);
        else DRILLING_PLAYERS.remove(playerId);
    }

    public static boolean isDrilling(UUID playerId) {
        return DRILLING_PLAYERS.contains(playerId);
    }

    public static void clear() {
        DRILLING_PLAYERS.clear();
    }
}