package com.guilttrip.app;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The friends leaderboard: least screen time wins. Pure Java, so it can be tested. */
public final class Board {
    private Board() {}

    public static class Entry {
        public String uid, nick;
        public boolean me;
        public long today = -1;      // ms today, -1 = no data yet
        public int tier, streak;
        public long goal;
        public long weekTotal;       // sum of the days we have, this week
        public int weekDays;         // how many of the last 7 days have data

        public long weekAvg() { return weekDays == 0 ? -1 : weekTotal / weekDays; }
    }

    /** Ranked for today: those with data first, least time first. */
    public static List<Entry> today(List<Entry> in) {
        List<Entry> l = new ArrayList<>(in);
        Collections.sort(l, (a, b) -> {
            boolean ha = a.today >= 0, hb = b.today >= 0;
            if (ha != hb) return ha ? -1 : 1;
            if (ha && a.today != b.today) return Long.compare(a.today, b.today);
            return a.nick.compareToIgnoreCase(b.nick);
        });
        return l;
    }

    /** Ranked for the week by average per day. */
    public static List<Entry> week(List<Entry> in) {
        List<Entry> l = new ArrayList<>(in);
        Collections.sort(l, (a, b) -> {
            long x = a.weekAvg(), y = b.weekAvg();
            boolean ha = x >= 0, hb = y >= 0;
            if (ha != hb) return ha ? -1 : 1;
            if (ha && x != y) return Long.compare(x, y);
            return a.nick.compareToIgnoreCase(b.nick);
        });
        return l;
    }

    /** How many entries in a ranked list have data (the rest are "no data yet"). */
    public static int ranked(List<Entry> l, boolean week) {
        int n = 0;
        for (Entry e : l) if (week ? e.weekDays > 0 : e.today >= 0) n++;
        return n;
    }

    /** Fills week numbers from a friend's day documents: id "yyyy-MM-dd" → total ms. */
    public static void addDays(Entry e, Map<String, Long> days, String today, String weekStart) {
        e.weekTotal = 0;
        e.weekDays = 0;
        for (Map.Entry<String, Long> d : days.entrySet()) {
            if (d.getKey().compareTo(weekStart) < 0 || d.getKey().compareTo(today) > 0 || d.getValue() == null) continue;
            e.weekTotal += d.getValue();
            e.weekDays++;
        }
    }

    public static String dayId(long t) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date(t));
    }

    /** The day id `back` days before the day of `t` (local time). */
    public static String dayId(long t, int back) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        c.add(Calendar.DAY_OF_YEAR, -back);
        return dayId(c.getTimeInMillis());
    }
}
