package com.lycoris.tectonic.client.compendium;

import net.minecraft.network.chat.Component;

final class Lang {
    private static final long TICKS_PER_HOUR = 72000;
    private static final long TICKS_PER_MINUTE = 1200;
    private static final String[] COMPASS = {"e", "se", "s", "sw", "w", "nw", "n", "ne"};

    private Lang() {}

    static String tr(String key, Object... args) {
        return Component.translatable("gui.create_tectonic.compendium." + key, args).getString();
    }

    static String count(String key, int amount) {
        return tr(amount == 1 ? key + ".one" : key + ".many", amount);
    }

    static String number(long value) {
        return String.format("%,d", value);
    }

    static String ago(long ticks) {
        if (ticks >= TICKS_PER_HOUR) return tr("time.hours", ticks / TICKS_PER_HOUR);
        return tr("time.minutes", Math.max(1, ticks / TICKS_PER_MINUTE));
    }

    static String hours(double hours) {
        if (hours >= 48) return tr("time.days_hours", (int) (hours / 24), (int) (hours % 24));
        int minutes = (int) (hours * 60);
        if (minutes >= 60) return tr("time.hours_minutes", minutes / 60, minutes % 60);
        return tr("time.minutes", minutes);
    }

    static String distance(double dx, double dz) {
        int blocks = (int) Math.sqrt(dx * dx + dz * dz);
        if (blocks < 1000) return tr("distance.blocks", blocks);
        return tr("distance.kilometers", String.format("%.1f", blocks / 1000.0),
                tr("compass." + COMPASS[Math.floorMod(Math.round(Math.atan2(dz, dx) / (Math.PI / 4)), 8)]));
    }
}
