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

    /** Leaving an app for less than this (opening a post, a quick reply) still counts as nonstop. */
    static final long SESSION_GAP_MS = 30_000L;

    final long dayStart;
    private final Set<String> ignored;

    private long total;
    private int unlocks;
    private long firstUnlock = -1;                                 // time of the first unlock today
    private final long[] hours = new long[24];                     // screen time per hour of the day
    private long last;
    private boolean sawAny;
    private final Set<String> active = new HashSet<>();           // package/class currently in front
    private final Map<String, Integer> pkgActive = new HashMap<>();
    private final Map<String, Long> pkgStart = new HashMap<>();
    private final Map<String, Long> perPkg = new HashMap<>();
    // Nonstop sessions (for the doomscroll detector)
    private final Map<String, Long> sessionStart = new HashMap<>();
    private final Map<String, Long> lastLeft = new HashMap<>();
    private String front;                                          // app most recently brought to the front

    UsageCounter(long dayStart, Set<String> ignored) {
        this.dayStart = dayStart;
        this.ignored = ignored;
        this.last = dayStart;
    }

    void onEvent(int type, String pkg, String cls, long ts) {
        long t = Math.max(last, Math.max(dayStart, ts));
        if (!active.isEmpty()) {
            total += t - last;
            addHours(hours, last, t);
        }
        last = t;

        if (type == UNLOCKED) { // KEYGUARD_HIDDEN: the lock screen went away
            unlocks++;
            if (firstUnlock < 0) firstUnlock = t;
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
            sessionStart.clear(); // screen off breaks any nonstop session
            lastLeft.clear();
            front = null;
            return;
        }
        if (pkg == null || ignored.contains(pkg)) return;
        String key = pkg + "/" + cls;

        if (type == RESUMED) {
            sawAny = true;
            if (active.add(key)) {
                int n = pkgActive.getOrDefault(pkg, 0);
                if (n == 0) {
                    pkgStart.put(pkg, t);
                    Long left = lastLeft.get(pkg);
                    boolean continuing = sessionStart.containsKey(pkg) && left != null && t - left <= SESSION_GAP_MS;
                    if (!continuing) sessionStart.put(pkg, t);
                }
                pkgActive.put(pkg, n + 1);
            }
            front = pkg;
        } else if (type == PAUSED || type == STOPPED) {
            if (active.remove(key)) {
                int n = pkgActive.getOrDefault(pkg, 1) - 1;
                if (n <= 0) {
                    pkgActive.remove(pkg);
                    Long s = pkgStart.remove(pkg);
                    if (s != null) add(perPkg, pkg, t - s);
                    lastLeft.put(pkg, t);
                } else {
                    pkgActive.put(pkg, n);
                }
            } else if (!sawAny && type == PAUSED) {
                // App was already open at midnight: count it from midnight.
                total += t - dayStart;
                addHours(hours, dayStart, t);
                add(perPkg, pkg, t - dayStart);
                sawAny = true;
            }
        }
    }

    int unlocks() { return unlocks; }

    /** Time of the first unlock today, or -1. */
    long firstUnlock() { return firstUnlock; }

    /** Screen time in each hour of the day (index 0 = midnight to 1 am), including what's open now. */
    long[] hoursAt(long now) {
        long[] h = hours.clone();
        if (!active.isEmpty() && now > last) addHours(h, last, now);
        return h;
    }

    /** Spreads the interval [from, to) over the hour buckets it covers. */
    private void addHours(long[] h, long from, long to) {
        long hourMs = 3_600_000L;
        while (from < to) {
            int i = (int) ((from - dayStart) / hourMs);
            if (i < 0 || i > 23) break;
            long end = Math.min(to, dayStart + (i + 1) * hourMs);
            h[i] += end - from;
            from = end;
        }
    }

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

    /** Each app's time today, including whatever is open right now. */
    Map<String, Long> perPkgAt(long now) {
        Map<String, Long> m = new HashMap<>(perPkg);
        for (String p : pkgActive.keySet()) {
            Long s = pkgStart.get(p);
            if (s != null) add(m, p, Math.max(0, now - s));
        }
        return m;
    }

    /** The app on screen right now, or null. */
    String currentPkg() {
        if (front != null && pkgActive.containsKey(front)) return front;
        String best = null;
        long bestStart = Long.MIN_VALUE;
        for (String p : pkgActive.keySet()) {
            Long s = pkgStart.get(p);
            if (s != null && s > bestStart) { bestStart = s; best = p; }
        }
        return best;
    }

    /** How long the current app has been open nonstop (0 if unknown). */
    long sessionAt(long now) {
        String p = currentPkg();
        Long s = p == null ? null : sessionStart.get(p);
        return s == null ? 0 : Math.max(0, now - s);
    }

    private static void add(Map<String, Long> m, String k, long v) {
        if (v > 0) m.put(k, m.getOrDefault(k, 0L) + v);
    }
}
