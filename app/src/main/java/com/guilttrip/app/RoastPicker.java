package com.guilttrip.app;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Decides which roast to show. Plain Java so it can be tested off the phone.
 *
 *  - A new line is picked every rotation period (default 1 minute), or straight away
 *    when the level, tone or language changes.
 *  - Lines are chosen at random from several pools (level lines, app roasts, late night,
 *    unlocks, real-world equivalents, streaks), weighted, and the last 40 shown are
 *    skipped so repeats are rare.
 *  - The chosen line is kept as a template, so the numbers in it stay live.
 */
final class RoastPicker {

    /** Everything a roast can talk about. */
    static final class Facts {
        long totalMs, goalMs;
        int unlocks;
        String appLabel, appKey;  // most-used app (may be null)
        long appMs;
        int streakBefore;         // days in a row under goal, not counting today
        int hour;                 // 0-23, local time
        int tone;                 // 0 gentle .. 3 pro max
    }

    private static final int RECENT = 40;
    private static final long MIN = 60_000L;

    private final Random rnd;
    private final Deque<String> recent = new ArrayDeque<>();
    private String template;
    private String stateKey;
    private long slot = -1;

    RoastPicker(Random rnd) { this.rnd = rnd; }

    static int tier(long totalMs, long goalMs) {
        if (goalMs <= 0) {
            // Zero goal: levels follow the actual time on screen.
            long m = totalMs / MIN;
            if (m < 15) return 0;
            if (m < 45) return 1;
            if (m < 90) return 2;
            if (m < 180) return 3;
            return 4;
        }
        double r = (double) totalMs / goalMs;
        if (r < 0.5) return 0;
        if (r < 1.0) return 1;
        if (r < 1.5) return 2;
        if (r < 2.0) return 3;
        return 4;
    }

    /** The line to show right now. */
    String current(RoastBook book, String lang, Facts f, long nowMs, long rotateMs) {
        int tier = tier(f.totalMs, f.goalMs);
        String key = lang + "|" + f.tone + "|" + tier;
        long s = nowMs / Math.max(10_000L, rotateMs);
        if (template == null || !key.equals(stateKey) || s != slot || !valid(template, f)) {
            template = pick(book, f, tier);
            stateKey = key;
            slot = s;
        }
        return render(template, f);
    }

    /** Forces a fresh line next time (e.g. after a settings change). */
    void reset() { template = null; }

    private String pick(RoastBook book, Facts f, int tier) {
        boolean mild = f.tone <= 1;
        List<List<String>> pools = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();

        if (f.totalMs < MIN) add(pools, weights, book.extra("clean", mild), 6, f); // nothing used yet today
        if (f.goalMs <= 0) add(pools, weights, book.zero(tier, mild), 6, f);
        else add(pools, weights, book.tier(f.tone, tier), 6, f);
        if (f.appKey != null && f.appMs >= 20 * MIN && tier >= 1) {
            add(pools, weights, book.app(f.appKey, mild), 3, f);
        }
        if (f.unlocks >= 30) add(pools, weights, book.extra("unlocks", mild), 2, f);
        if (f.totalMs >= 60 * MIN) add(pools, weights, book.extra("equiv", mild), 2, f);
        if (f.hour >= 23 || f.hour < 5) add(pools, weights, book.extra("night", mild), 4, f);
        else if (f.hour < 9) add(pools, weights, book.extra("morning", mild), 3, f);
        if (f.streakBefore >= 2) {
            if (f.totalMs <= f.goalMs) add(pools, weights, book.extra("streak", mild), 2, f);
            else add(pools, weights, book.extra("streak_broken", mild), 3, f);
        }
        if (pools.isEmpty()) return "%t";

        int sum = 0;
        for (int w : weights) sum += w;
        int r = rnd.nextInt(sum);
        int i = 0;
        while (r >= weights.get(i)) { r -= weights.get(i); i++; }
        List<String> pool = pools.get(i);

        List<String> fresh = new ArrayList<>();
        for (String line : pool) if (!recent.contains(line)) fresh.add(line);
        if (fresh.isEmpty()) {
            for (String line : pool) if (!line.equals(template)) fresh.add(line);
        }
        if (fresh.isEmpty()) fresh = pool;
        String chosen = fresh.get(rnd.nextInt(fresh.size()));

        recent.addLast(chosen);
        while (recent.size() > RECENT) recent.removeFirst();
        return chosen;
    }

    private static void add(List<List<String>> pools, List<Integer> weights, List<String> lines, int w, Facts f) {
        List<String> ok = new ArrayList<>();
        for (String l : lines) if (valid(l, f)) ok.add(l);
        if (!ok.isEmpty()) {
            pools.add(ok);
            weights.add(w);
        }
    }

    /** A line can only be used if every number/name it mentions makes sense right now. */
    static boolean valid(String l, Facts f) {
        if (l.contains("%t") && f.totalMs < MIN) return false; // never show "0m"
        if (l.contains("%a") && f.appLabel == null) return false;
        if (l.contains("%d") && (f.appLabel == null || f.appMs < MIN)) return false;
        if (l.contains("%u") && f.unlocks <= 0) return false;
        if (l.contains("%o") && (f.totalMs <= f.goalMs || f.goalMs <= 0)) return false;
        if (l.contains("%g") && f.goalMs <= 0) return false;
        if (l.contains("%s") && f.streakBefore < 2) return false;
        if (l.contains("%M") && movies(f) < 1) return false;
        if (l.contains("%E") && episodes(f) < 1) return false;
        if (l.contains("%K") && km(f) < 1) return false;
        if (l.contains("%P") && pages(f) < 10) return false;
        return true;
    }

    static long movies(Facts f) { return f.totalMs / (150 * MIN); }   // 2.5 h each
    static long episodes(Facts f) { return f.totalMs / (45 * MIN); }
    static long km(Facts f) { return f.totalMs / (12 * MIN); }        // walking 5 km/h
    static long pages(Facts f) { return f.totalMs / (2 * MIN); }      // 30 pages an hour

    static String render(String t, Facts f) {
        return t.replace("%t", fmt(f.totalMs))
                .replace("%o", fmt(f.totalMs - f.goalMs))
                .replace("%g", fmt(f.goalMs))
                .replace("%a", f.appLabel == null ? "" : f.appLabel)
                .replace("%d", fmt(f.appMs))
                .replace("%u", Integer.toString(f.unlocks))
                .replace("%s", Integer.toString(f.streakBefore))
                .replace("%M", Long.toString(movies(f)))
                .replace("%E", Long.toString(episodes(f)))
                .replace("%K", Long.toString(km(f)))
                .replace("%P", Long.toString(pages(f)));
    }

    static String fmt(long ms) {
        long mins = Math.max(0, ms) / 60_000L;
        long h = mins / 60, m = mins % 60;
        if (h == 0) return m + "m";
        if (m == 0) return h + "h";
        return h + "h " + m + "m";
    }

    // ---- nightly report card ----

    static String grade(long totalMs, long goalMs) {
        if (goalMs <= 0) {
            long m = totalMs / MIN;
            if (m <= 30) return "A";
            if (m <= 60) return "B";
            if (m <= 120) return "C";
            if (m <= 180) return "D";
            return "F";
        }
        double r = (double) totalMs / goalMs;
        if (r <= 0.75) return "A";
        if (r <= 1.0) return "B";
        if (r <= 1.25) return "C";
        if (r <= 1.5) return "D";
        return "F";
    }

    /** Returns {title, line, summary}. */
    static String[] report(RoastBook book, Facts f, Random rnd) {
        String g = grade(f.totalMs, f.goalMs);
        List<String> lines = book.report.getOrDefault(g, new ArrayList<>());
        String line = lines.isEmpty() ? "" : lines.get(rnd.nextInt(lines.size()));
        String summary = f.appLabel != null ? book.reportSummary : book.reportSummaryNoApp;
        return new String[]{
                book.reportTitle.replace("%G", g),
                render(line, f),
                render(summary, f)
        };
    }
}
