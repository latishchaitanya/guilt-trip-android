package com.guilttrip.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Who lost the dinner challenge, and in what order. Pure Java, so it can be tested. */
public final class DinnerRules {
    private DinnerRules() {}

    /** Seconds to put phones down after the host taps Start. Unlocks before that don't count. */
    public static final long COUNTDOWN_MS = 15_000L;

    public static class Player {
        public final String uid, nick;
        public final long lostAt; // 0 = hasn't unlocked
        public Player(String uid, String nick, long lostAt) { this.uid = uid; this.nick = nick; this.lostAt = lostAt; }
    }

    public static class Result {
        public final Player player;
        public final boolean lost;
        public final long lastedMs;  // how long they held out (for losers), or the whole game (winners)
        Result(Player p, boolean lost, long lasted) { player = p; this.lost = lost; lastedMs = lasted; }
    }

    /** When the game really ends: the planned end, or earlier if someone ended it. */
    public static long endOf(long endAt, long endedAt) {
        return endedAt > 0 && endedAt < endAt ? endedAt : endAt;
    }

    /** An unlock at time t counts only while the game is on. */
    public static boolean counts(long t, long startAt, long endAt, long endedAt) {
        return t > 0 && startAt > 0 && t >= startAt && t < endOf(endAt, endedAt);
    }

    /** Winners first (held out to the end, by name), then losers from last to unlock to first. */
    public static List<Result> results(List<Player> players, long startAt, long endAt, long endedAt) {
        long end = endOf(endAt, endedAt);
        List<Result> held = new ArrayList<>(), lost = new ArrayList<>();
        for (Player p : players) {
            if (counts(p.lostAt, startAt, endAt, endedAt)) lost.add(new Result(p, true, p.lostAt - startAt));
            else held.add(new Result(p, false, Math.max(0, end - startAt)));
        }
        Collections.sort(held, (a, b) -> a.player.nick.compareToIgnoreCase(b.player.nick));
        Collections.sort(lost, (a, b) -> Long.compare(b.lastedMs, a.lastedMs));
        List<Result> out = new ArrayList<>(held);
        out.addAll(lost);
        return out;
    }

    /** The first to unlock (they pay), or null if nobody did. */
    public static Player loser(List<Player> players, long startAt, long endAt, long endedAt) {
        Player first = null;
        for (Player p : players) {
            if (!counts(p.lostAt, startAt, endAt, endedAt)) continue;
            if (first == null || p.lostAt < first.lostAt) first = p;
        }
        return first;
    }

    /**
     * The stake as a sentence: ("Ravi", "Pays the bill") → "Ravi pays the bill";
     * for you → "You pay the bill". Stakes that don't start with a verb read "Ravi: Biryani for all".
     */
    public static String owes(String who, boolean you, String stake) {
        String s = stake == null ? "" : stake.trim();
        String name = you ? "You" : who;
        if (s.isEmpty()) return name + (you ? " lose" : " loses");
        int sp = s.indexOf(' ');
        String first = (sp < 0 ? s : s.substring(0, sp)).toLowerCase(java.util.Locale.ROOT);
        String rest = sp < 0 ? "" : s.substring(sp);
        // "Pays", "Buys", "Does", "Washes"…: a verb in the "he/she" form (a good guess for stakes)
        boolean verb = first.length() > 2 && first.endsWith("s") && !first.endsWith("ss") && !first.endsWith("us");
        if (!verb) return name + ": " + s;
        if (!you) return name + " " + first + rest;
        String base = first.equals("does") ? "do" : first.equals("goes") ? "go" : first.equals("has") ? "have"
                : first.endsWith("ches") || first.endsWith("shes") || first.endsWith("sses") ? first.substring(0, first.length() - 2)
                : first.substring(0, first.length() - 1);
        return name + " " + base + rest;
    }

    /** Players still holding out at time `now`. */
    public static int holding(List<Player> players, long startAt, long endAt, long endedAt, long now) {
        int n = 0;
        for (Player p : players) {
            boolean out = counts(p.lostAt, startAt, endAt, endedAt) && p.lostAt <= now;
            if (!out) n++;
        }
        return n;
    }
}
