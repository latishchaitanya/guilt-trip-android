package com.guilttrip.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class Prefs {
    private static final String FILE = "guilt";
    private Prefs() {}

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static int goalMinutes(Context c) { return p(c).getInt("goal", 120); }
    public static void setGoalMinutes(Context c, int v) { p(c).edit().putInt("goal", v).apply(); }

    /** 0 Gentle, 1 Honest, 2 Savage, 3 Pro Max */
    public static int tone(Context c) { return p(c).getInt("tone", 1); }
    public static void setTone(Context c, int v) { p(c).edit().putInt("tone", v).apply(); }

    /** "en", "te" (Telugu in English letters) or "hi" (Hinglish) */
    public static String lang(Context c) { return p(c).getString("lang", "en"); }
    public static void setLang(Context c, String v) { p(c).edit().putString("lang", v).apply(); }

    /** How often the roast changes, in seconds. */
    public static int rotateSec(Context c) { return p(c).getInt("rotate", 60); }
    public static void setRotateSec(Context c, int v) { p(c).edit().putInt("rotate", v).apply(); }

    public static boolean onlyOverGoal(Context c) { return p(c).getBoolean("only_over", false); }
    public static void setOnlyOverGoal(Context c, boolean v) { p(c).edit().putBoolean("only_over", v).apply(); }

    public static boolean setupDone(Context c) { return p(c).getBoolean("setup_done", false); }
    public static void setSetupDone(Context c, boolean v) { p(c).edit().putBoolean("setup_done", v).apply(); }

    public static boolean enabled(Context c) { return p(c).getBoolean("enabled", false); }
    public static void setEnabled(Context c, boolean v) { p(c).edit().putBoolean("enabled", v).apply(); }

    // ---- allow-list: apps whose time doesn't count ----

    /** Common "useful" apps, pre-ticked the first time: calls, maps, music, payments. */
    static final String[] DEFAULT_ALLOWED = {
            "com.google.android.dialer", "com.samsung.android.dialer", "com.android.dialer",
            "com.google.android.apps.maps",
            "com.amazon.mp3", "com.spotify.music", "com.jio.media.jiobeats",
            "com.google.android.apps.youtube.music", "com.gaana", "com.bsbportal.music",
            "com.google.android.apps.nbu.paisa.user", "com.phonepe.app", "net.one97.paytm",
            "in.org.npci.upiapp", "com.google.android.deskclock", "com.android.camera",
            "com.google.android.GoogleCamera", "com.sec.android.app.camera"
    };

    public static Set<String> allowList(Context c) {
        SharedPreferences sp = p(c);
        if (!sp.contains("allow")) {
            Set<String> d = new HashSet<>(Arrays.asList(DEFAULT_ALLOWED));
            sp.edit().putStringSet("allow", d).apply();
            return d;
        }
        return new HashSet<>(sp.getStringSet("allow", new HashSet<>()));
    }

    public static void setAllowList(Context c, Set<String> v) {
        p(c).edit().putStringSet("allow", new HashSet<>(v)).apply();
    }
}
