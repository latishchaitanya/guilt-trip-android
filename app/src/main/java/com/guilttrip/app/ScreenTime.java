package com.guilttrip.app;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Process;

import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Today's screen time, unlocks and streak.
 *
 * Optimised: the first call of the day reads everything since midnight; after that each
 * call only reads the events since the previous call. Once an hour it recounts from scratch
 * as a safety net. Home-screen apps, the allow-list and app names are looked up once and
 * remembered. Past days are worked out once and saved, so streaks cost nothing per update.
 */
public final class ScreenTime {

    public static final class Result {
        public final long totalMs;
        public final int unlocks;
        public final String topPkg;       // may be null
        public final String topAppLabel;  // may be null (only set once an app has 5+ minutes)
        public final String topAppKey;    // "instagram", "youtube", "game"… or null
        public final long topAppMs;
        // v0.4: the app on screen right now
        public String curPkg, curLabel, curKey;
        public long sessionMs;        // open nonstop for this long
        public long curAppMs;         // its time today
        public Map<String, Long> perApp = new HashMap<>();
        // v0.5
        public long[] hours = new long[24];  // screen time per hour today
        public long firstUnlock = -1;       // time of today's first unlock

        Result(long totalMs, int unlocks, String topPkg, String topAppLabel, String topAppKey, long topAppMs) {
            this.totalMs = totalMs;
            this.unlocks = unlocks;
            this.topPkg = topPkg;
            this.topAppLabel = topAppLabel;
            this.topAppKey = topAppKey;
            this.topAppMs = topAppMs;
        }

        public long appMs(String pkg) {
            Long v = perApp.get(pkg);
            return v == null ? 0 : v;
        }
    }

    private static final long FULL_RECOUNT_EVERY_MS = 60 * 60_000L;
    private static final int HISTORY_LOOKBACK_DAYS = 9; // Android keeps detailed events ~1 week

    private static UsageCounter counter;
    private static long readUntil;
    private static long lastFullRecount;
    private static Set<String> ignoredPkgs;
    private static final Map<String, String> labels = new HashMap<>();
    private static final Map<String, String> appKeys = new HashMap<>();

    private static long streakDay = -1;
    private static long streakGoal = -1;
    private static int streakDays;

    private ScreenTime() {}

    public static boolean hasUsageAccess(Context ctx) {
        AppOpsManager ops = (AppOpsManager) ctx.getSystemService(Context.APP_OPS_SERVICE);
        int mode = Build.VERSION.SDK_INT >= 29
                ? ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.getPackageName())
                : ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    public static long startOfToday() {
        return startOfDay(System.currentTimeMillis(), 0);
    }

    static long startOfDay(long t, int daysBack) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DAY_OF_YEAR, -daysBack);
        return c.getTimeInMillis();
    }

    /** Call after the allow-list changes: everything is recounted with the new list. */
    public static synchronized void invalidate(Context ctx) {
        counter = null;
        ignoredPkgs = null;
        streakDay = -1;
        history(ctx).edit().clear().apply();
    }

    public static synchronized Result today(Context ctx) {
        Context app = ctx.getApplicationContext();
        long now = System.currentTimeMillis();
        long day = startOfToday();

        boolean newDay = counter == null || counter.dayStart != day;
        if (newDay || now - lastFullRecount > FULL_RECOUNT_EVERY_MS || now < readUntil) {
            if (newDay || ignoredPkgs == null) {
                ignoredPkgs = ignored(app);
                labels.clear();
            }
            counter = new UsageCounter(day, ignoredPkgs);
            readUntil = day;
            lastFullRecount = now;
        }

        if (now > readUntil) {
            feed(app, counter, readUntil, now);
            readUntil = now;
        }

        long total = counter.totalAt(now);
        Map.Entry<String, Long> top = counter.topAt(now);
        String pkg = null, label = null, key = null;
        long topMs = 0;
        if (top != null) {
            pkg = top.getKey();
            topMs = top.getValue();
            if (topMs >= 5 * 60_000L) {
                label = labelFor(app, pkg);
                key = appKeyFor(app, pkg);
            }
        }
        Result r = new Result(total, counter.unlocks(), pkg, label, key, topMs);
        r.perApp = counter.perPkgAt(now);
        r.hours = counter.hoursAt(now);
        r.firstUnlock = counter.firstUnlock();
        r.curPkg = counter.currentPkg();
        if (r.curPkg != null) {
            r.curLabel = labelFor(app, r.curPkg);
            r.curKey = appKeyFor(app, r.curPkg);
            r.sessionMs = counter.sessionAt(now);
            r.curAppMs = r.appMs(r.curPkg);
        }
        return r;
    }

    /**
     * Days in a row, before today, that stayed within the goal. Worked out once per day
     * (and again if the goal changes); past days are saved so they're never recounted.
     */
    public static synchronized int streakBeforeToday(Context ctx, long goalMs) {
        long today = startOfToday();
        if (streakDay == today && streakGoal == goalMs) return streakDays;
        Context app = ctx.getApplicationContext();
        if (ignoredPkgs == null) ignoredPkgs = ignored(app);

        int n = 0;
        for (int i = 1; i <= 365; i++) {
            long dayStart = startOfDay(today, i);
            Long ms = pastDayTotal(app, dayStart, i <= HISTORY_LOOKBACK_DAYS);
            if (ms == null || ms > goalMs) break;
            n++;
        }
        streakDay = today;
        streakGoal = goalMs;
        streakDays = n;
        return n;
    }

    /** Totals for the n finished days before today, oldest first (null where unknown). */
    public static synchronized java.util.List<Long> lastDays(Context ctx, int n) {
        Context app = ctx.getApplicationContext();
        if (ignoredPkgs == null) ignoredPkgs = ignored(app);
        long today = startOfToday();
        java.util.List<Long> out = new java.util.ArrayList<>();
        for (int i = n; i >= 1; i--) out.add(pastDayTotal(app, startOfDay(today, i), i <= HISTORY_LOOKBACK_DAYS));
        return out;
    }

    /** The most-used app's name on a finished day (worked out on demand, not cached). */
    public static synchronized String topAppOn(Context ctx, long dayStart) {
        Context app = ctx.getApplicationContext();
        if (ignoredPkgs == null) ignoredPkgs = ignored(app);
        long dayEnd = startOfDay(dayStart + 36 * 3_600_000L, 0);
        UsageCounter c = new UsageCounter(dayStart, ignoredPkgs);
        if (!feed(app, c, dayStart, dayEnd)) return null;
        Map.Entry<String, Long> top = c.topAt(dayEnd);
        return top == null || top.getValue() < 5 * 60_000L ? null : labelFor(app, top.getKey());
    }

    /** Screen time for a finished day, from the saved history or worked out now. */
    private static Long pastDayTotal(Context ctx, long dayStart, boolean mayCompute) {
        SharedPreferences h = history(ctx);
        String k = Long.toString(dayStart);
        if (h.contains(k)) return h.getLong(k, 0);
        if (!mayCompute) return null;

        long dayEnd = startOfDay(dayStart + 36 * 3_600_000L, 0); // next midnight, DST-safe
        UsageCounter c = new UsageCounter(dayStart, ignoredPkgs);
        boolean any = feed(ctx, c, dayStart, dayEnd);
        if (!any) return null; // no data for that day (phone off, or older than Android keeps)
        long total = c.totalAt(dayEnd);
        h.edit().putLong(k, total).apply();
        return total;
    }

    private static boolean feed(Context ctx, UsageCounter c, long from, long to) {
        UsageStatsManager usm = (UsageStatsManager) ctx.getSystemService(Context.USAGE_STATS_SERVICE);
        UsageEvents events = usm.queryEvents(from, to);
        UsageEvents.Event e = new UsageEvents.Event();
        boolean any = false;
        while (events.hasNextEvent()) {
            events.getNextEvent(e);
            c.onEvent(e.getEventType(), e.getPackageName(), e.getClassName(), e.getTimeStamp());
            any = true;
        }
        return any;
    }

    private static SharedPreferences history(Context ctx) {
        return ctx.getSharedPreferences("history", Context.MODE_PRIVATE);
    }

    private static Set<String> ignored(Context ctx) {
        Set<String> out = new HashSet<>(Prefs.allowList(ctx));
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo ri : ctx.getPackageManager().queryIntentActivities(home, 0)) {
            if (ri.activityInfo != null) out.add(ri.activityInfo.packageName);
        }
        out.add("com.android.systemui");
        out.add(ctx.getPackageName());
        return out;
    }

    static String labelFor(Context ctx, String pkg) {
        if (labels.containsKey(pkg)) return labels.get(pkg);
        String label = null;
        try {
            PackageManager pm = ctx.getPackageManager();
            label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception ignored) {}
        labels.put(pkg, label);
        return label;
    }

    /** Groups apps for the app-specific roasts. */
    static String appKeyFor(Context ctx, String pkg) {
        if (appKeys.containsKey(pkg)) return appKeys.get(pkg);
        String k;
        switch (pkg) {
            case "com.instagram.android": case "com.instagram.lite":
                k = "instagram"; break;
            case "com.google.android.youtube": case "app.revanced.android.youtube":
                k = "youtube"; break;
            case "com.whatsapp": case "com.whatsapp.w4b":
                k = "whatsapp"; break;
            case "com.facebook.katana": case "com.facebook.lite":
                k = "facebook"; break;
            case "com.snapchat.android":
                k = "snapchat"; break;
            case "com.twitter.android":
                k = "x"; break;
            case "com.netflix.mediaclient": case "in.startv.hotstar": case "in.startv.hotstaronly":
            case "com.amazon.avod.thirdpartyclient": case "com.jio.media.ondemand":
            case "com.graymatrix.did": case "com.tv.v18.viola": case "com.sonyliv":
                k = "binge"; break;
            default:
                k = null;
                try {
                    ApplicationInfo ai = ctx.getPackageManager().getApplicationInfo(pkg, 0);
                    if (ai.category == ApplicationInfo.CATEGORY_GAME) k = "game";
                } catch (Exception ignored) {}
        }
        appKeys.put(pkg, k);
        return k;
    }

    public static String format(long ms) {
        return RoastPicker.fmt(ms);
    }
}
