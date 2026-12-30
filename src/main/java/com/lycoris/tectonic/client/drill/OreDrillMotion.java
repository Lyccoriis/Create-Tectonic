package com.lycoris.tectonic.client.drill;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class OreDrillMotion {
    static final int CARVES = 3;

    private static final int LEG = 80;
    private static final int DOWN_FRAMES = 30;
    private static final int CUT_FRAMES = 10;
    private static final int MOVE_FRAMES = 22;
    static final int MOVE_START = LEG - MOVE_FRAMES;
    static final int STONES_BREAK = DOWN_FRAMES;
    private static final int[] ORDER = {0, 1, 2, 1};
    private static final float[] STOPS = {0, 9, 18};
    private static final float DEPTH = -16;
    private static final int OPEN_START = 5;
    private static final int OPEN_END = 20;

    private record Curve(double x1, double y1, double x2, double y2) {}

    private record Key(int frame, float value, Curve curve) {}

    private static final Curve DOWN = new Curve(0.55, 0, 0.3, 1);
    private static final Curve UP = new Curve(0.6, 0, 0.3, 1);
    private static final Curve MOVE = new Curve(0.6, 0, 0.35, 1);
    private static final Curve OPEN = new Curve(0.08, 0.5, 0.6, 1);
    private static final Curve CLOSE = new Curve(0.6, 0, 0.5, 1);
    private static final Curve SINK = new Curve(0.6, 0, 0.5, 1);

    private static final List<Key> CARRIAGE = carriageKeys();
    private static final List<Key> RAM = ramKeys();
    private static final List<List<Key>> CARVE_FRESH = groundKeys(true, CLOSE, -1);
    private static final List<List<Key>> CARVE_LOOP = groundKeys(false, CLOSE, -1);
    private static final List<List<Key>> STONES_FRESH = groundKeys(true, SINK, 24);
    private static final List<List<Key>> STONES_LOOP = groundKeys(false, SINK, 24);

    private OreDrillMotion() {}

    static boolean passed(float from, float to, int mark) {
        return Math.floor((from - mark) / LEG) < Math.floor((to - mark) / LEG);
    }

    static float carriage(float frame, int cycle) {
        return value(CARRIAGE, frame % cycle);
    }

    static float ram(float frame, int cycle) {
        return value(RAM, frame % cycle);
    }

    static float carve(int stop, float frame, int cycle) {
        return value((frame < cycle ? CARVE_FRESH : CARVE_LOOP).get(stop), frame % cycle);
    }

    static float stones(int stop, float frame, int cycle) {
        return value((frame < cycle ? STONES_FRESH : STONES_LOOP).get(stop), frame % cycle);
    }

    private static List<Key> carriageKeys() {
        List<Key> keys = new ArrayList<>();
        keys.add(new Key(0, 0, null));
        for (int i = 0; i < ORDER.length; i++) {
            int end = (i + 1) * LEG;
            keys.add(new Key(end - MOVE_FRAMES, STOPS[ORDER[i]], MOVE));
            keys.add(new Key(end, STOPS[ORDER[(i + 1) % ORDER.length]], null));
        }
        return keys;
    }

    private static List<Key> ramKeys() {
        List<Key> keys = new ArrayList<>();
        keys.add(new Key(0, 0, DOWN));
        for (int i = 0; i < ORDER.length; i++) {
            int start = i * LEG;
            keys.add(new Key(start + DOWN_FRAMES, DEPTH, null));
            keys.add(new Key(start + DOWN_FRAMES + CUT_FRAMES, DEPTH, UP));
            keys.add(new Key(start + LEG - MOVE_FRAMES, 0, null));
            keys.add(new Key(start + LEG, 0, DOWN));
        }
        return keys;
    }

    private static List<List<Key>> groundKeys(boolean fresh, Curve closing, int closingFrames) {
        int cycle = ORDER.length * LEG;
        List<List<Key>> stops = new ArrayList<>();
        for (int stop = 0; stop < CARVES; stop++) {
            int start = stop * LEG;
            int close = (start - LEG + cycle) % cycle + 8;
            int closed = close + (closingFrames < 0 ? LEG - 26 : closingFrames);
            List<Key> visit = new ArrayList<>(List.of(
                    new Key(start + OPEN_START, 0, OPEN),
                    new Key(start + OPEN_END, 1, null),
                    new Key(close, 1, closing),
                    new Key(closed, 0, null)));
            visit.sort(Comparator.comparingInt(Key::frame));
            float last = visit.getLast().value();
            if (fresh) visit.removeIf(key -> key.frame() < start + OPEN_START);
            visit.addFirst(new Key(0, fresh ? 0 : last, null));
            visit.add(new Key(cycle, last, null));
            stops.add(visit);
        }
        return stops;
    }

    private static float value(List<Key> keys, float frame) {
        for (int i = 1; i < keys.size(); i++) {
            Key from = keys.get(i - 1);
            Key to = keys.get(i);
            if (frame < from.frame() || frame > to.frame()) continue;
            if (from.frame() == to.frame() || from.value() == to.value()) return from.value();
            float time = (frame - from.frame()) / (to.frame() - from.frame());
            float eased = from.curve() == null ? time : ease(from.curve(), time);
            return from.value() + (to.value() - from.value()) * eased;
        }
        return keys.getLast().value();
    }

    private static float ease(Curve curve, float time) {
        double low = 0;
        double high = 1;
        for (int i = 0; i < 24; i++) {
            double middle = (low + high) / 2;
            if (bezier(curve.x1(), curve.x2(), middle) < time) low = middle;
            else high = middle;
        }
        return (float) bezier(curve.y1(), curve.y2(), low);
    }

    private static double bezier(double first, double second, double s) {
        double rest = 1 - s;
        return 3 * first * s * rest * rest + 3 * second * s * s * rest + s * s * s;
    }
}
