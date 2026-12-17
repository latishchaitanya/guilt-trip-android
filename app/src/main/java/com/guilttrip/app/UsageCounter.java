package com.guilttrip.app;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Pure counting logic, no Android calls, so it can be tested on a normal computer.
 * Feed it usage events in time order; it keeps running totals, so each update
 * only has to look at the events that happened since the previous one.
 */
final class UsageCounter {

    // Android UsageEvents.Event types we care about
    static final int RESUMED = 1, PAUSED = 2, SCREEN_OFF = 16, UNLOCKED = 18, STOPPED = 23, SHUTDOWN = 26;

    final long dayStart;
    private final Set<String> ignored;

    private long total;
    private int unlocks;
    private long last;
    private boolean sawAny;
    private final Set<String> active = new HashSet<>();           // package/class currently in front
    private final Map<String, Integer> pkgActive = new HashMap<>();
    private final Map<String, Long> pkgStart = new HashMap<>();
    private final Map<String, Long> perPkg = new HashMap<>();

    UsageCounter(long dayStart, Set<String> ignored) {
        this.dayStart = dayStart;
        this.ignored = ignored;
        this.last = dayStart;
    }

    void onEvent(int type, String pkg, String cls, long ts) {
        long t = Math.max(last, Math.max(dayStart, ts));
        if (!active.isEmpty()) total += t - last;
        last = t;

        if (type == UNLOCKED) { // KEYGUARD_HIDDEN: the lock screen went away
            unlocks++;
            return;
        }

        if (type == SCREEN_OFF || type == SHUTDOWN) {
            for (String p : pkgActive.keySet()) {
                Long s = pkgStart.get(p);
                if (s != null) add(perPkg, p, t - s);
            }
            active.clear();
            pkgActive.clear();
            pkgStart.clear();
            return;
        }
        if (pkg == null || ignored.contains(pkg)) return;
        String key = pkg + "/" + cls;

        if (type == RESUMED) {
            sawAny = true;
            if (active.add(key)) {
                int n = pkgActive.getOrDefault(pkg, 0);
                if (n == 0) pkgStart.put(pkg, t);
                pkgActive.put(pkg, n + 1);
            }
        } else if (type == PAUSED || type == STOPPED) {
            if (active.remove(key)) {
                int n = pkgActive.getOrDefault(pkg, 1) - 1;
                if (n <= 0) {
                    pkgActive.remove(pkg);
                    Long s = pkgStart.remove(pkg);
                    if (s != null) add(perPkg, pkg, t - s);
                } else {
                    pkgActive.put(pkg, n);
                }
            } else if (!sawAny && type == PAUSED) {
                // App was already open at midnight: count it from midnight.
                total += t - dayStart;
                add(perPkg, pkg, t - dayStart);
                sawAny = true;
            }
        }
    }

    int unlocks() { return unlocks; }

    /** Total so far, including whatever is open right now. Doesn't change the state. */
    long totalAt(long now) {
        return total + (active.isEmpty() ? 0 : Math.max(0, now - last));
    }

    /** The most-used package so far (or null), with its time. */
    Map.Entry<String, Long> topAt(long now) {
        Map<String, Long> m = new HashMap<>(perPkg);
        for (String p : pkgActive.keySet()) {
            Long s = pkgStart.get(p);
            if (s != null) add(m, p, Math.max(0, now - s));
        }
        Map.Entry<String, Long> best = null;
        for (Map.Entry<String, Long> e : m.entrySet()) {
            if (best == null || e.getValue() > best.getValue()) best = e;
        }
        return best;
    }

    private static void add(Map<String, Long> m, String k, long v) {
        if (v > 0) m.put(k, m.getOrDefault(k, 0L) + v);
    }
}
