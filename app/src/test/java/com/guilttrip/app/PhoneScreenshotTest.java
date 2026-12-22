package com.guilttrip.app;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

import com.android.ide.common.rendering.api.SessionParams;
import com.guilttrip.app.ui.AllowListScreen;
import com.guilttrip.app.ui.DashboardScreen;
import com.guilttrip.app.ui.DinnerScreen;
import com.guilttrip.app.ui.FriendsScreen;
import com.guilttrip.app.ui.SetupScreen;

import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import app.cash.paparazzi.DeviceConfig;
import app.cash.paparazzi.EnvironmentKt;
import app.cash.paparazzi.Paparazzi;

/** Phone-sized screenshots (what you see without scrolling), used in the README. */
public class PhoneScreenshotTest {

    @Rule public Paparazzi paparazzi = new Paparazzi(EnvironmentKt.detectEnvironment(), DeviceConfig.PIXEL_5,
            "Theme.GuiltTrip", SessionParams.RenderingMode.NORMAL);

    private static final long M = 60_000L;

    private DashboardScreen.State dash(long total, int tone, boolean enabled, String pill) {
        DashboardScreen.State s = new DashboardScreen.State();
        s.hasData = true;
        s.totalMs = total;
        s.goalMs = 120 * M;
        s.tier = Guilt.tier(total, s.goalMs);
        s.tierColor = Guilt.TIER_COLORS[s.tier];
        s.unlocks = 64;
        s.streak = 3;
        s.topApp = "Instagram";
        s.topAppMs = 72 * M;
        s.pillText = pill;
        s.lang = 0;
        s.tone = tone;
        s.rotate = 1;
        s.allowCount = 18;
        s.enabled = enabled;
        s.ready = true;
        s.protectedBg = true;
        s.allPermissions = true;
        s.version = "0.4";
        s.wins = 3;
        s.losses = 1;
        s.lastResult = "Last time: lasted 12m of 30m 💀";
        s.limitCount = 2;
        s.hours = new long[24];
        long[] hv = {0,0,0,0,0,0,0,5,12,8,15,20,25,10,8,12,18,22,30,35,42,55,48,20};
        for (int i = 0; i < 24; i++) s.hours[i] = hv[i] * M;
        s.peak = "Worst hour: 9 pm";
        s.coachTarget = 135 * M; s.coachAvg = 158 * M;
        s.achCount = 4; s.bedtimeOn = true; s.bedtimeText = "Counts double from 11 pm to 6 am · tap to change";
        s.quietText = "No pill on weekdays 10 am to 1 pm · tap to change";
        s.version = "0.5";
        return s;
    }

    private DashboardScreen.Actions noop() {
        return new DashboardScreen.Actions() {
            public void onLanguage(int i) {} public void onTone(int i) {} public void onRotate(int i) {}
            public void onGoalChanging(int m) {} public void onGoalChanged(int m) {} public void onOnlyOver(boolean on) {}
            public void onAllowList() {} public void onReportPreview() {} public void onBackground() {}
            public void onPermissions() {} public void onToggle() {} public void onShuffle() {}
            public void onShare() {} public void onChallengeLength(int i) {} public void onChallengeStart() {}
            public void onChallengeCancel() {} public void onAppLimits() {} public void onGate(boolean on) {}
            public void onVibrate(boolean on) {} public void onPulse(boolean on) {}
            public void onCoachAccept() {} public void onCoachDismiss() {} public void onAchievements() {}
            public void onBedtime(boolean on) {} public void onEditBedtime() {} public void onQuiet(boolean on) {}
            public void onEditQuiet() {} public void onSpeak(boolean on) {} public void onSay() {}
            public void onReportProblem() {} public void onSuggestRoast() {}
            public void onFriends() {}
        };
    }

    @Test public void dashboardOverGoal() {
        DashboardScreen d = new DashboardScreen(paparazzi.getContext(), noop());
        d.bind(dash(190 * M, 3, true, "3h 10m. Your goal called. It wants a divorce."));
        paparazzi.snapshot(d.view(), "dashboard_over_goal", 0L);
    }

    @Test public void dashboardUnderGoal() {
        DashboardScreen d = new DashboardScreen(paparazzi.getContext(), noop());
        DashboardScreen.State s = dash(48 * M, 0, false, "Only 48m. Your eyes say thank you.");
        s.lang = 1;
        s.streak = 5;
        s.topApp = "WhatsApp";
        s.topAppMs = 21 * M;
        s.unlocks = 19;
        d.bind(s);
        paparazzi.snapshot(d.view(), "dashboard_under_goal", 0L);
    }

    @Test public void dashboardZeroGoal() {
        DashboardScreen d = new DashboardScreen(paparazzi.getContext(), noop());
        DashboardScreen.State s = dash(70 * M, 2, true, "Goal: zero. Reality: 1h 10m. Bade sapne the.");
        s.goalMs = 0;
        s.tier = Guilt.tier(s.totalMs, 0);
        s.tierColor = Guilt.TIER_COLORS[s.tier];
        s.lang = 2;
        s.streak = 0;
        d.bind(s);
        paparazzi.snapshot(d.view(), "dashboard_zero_goal", 0L);
    }

    @Test public void setupFirstRun() {
        SetupScreen sc = new SetupScreen(paparazzi.getContext(), new SetupScreen.Actions() {
            public void onUsage() {} public void onOverlay() {} public void onNotifications() {}
            public void onBackground() {} public void onBrand() {} public void onContinue() {}
        });
        SetupScreen.State s = new SetupScreen.State();
        s.usage = true;
        s.brand = "Xiaomi";
        s.brandSteps = KeepAlive.brandSteps().isEmpty()
                ? "Turn on Autostart for Guilt Trip, then set Battery saver to \"No restrictions\"." : KeepAlive.brandSteps();
        sc.bind(s);
        paparazzi.snapshot(sc.view(), "setup", 0L);
    }

    // ---- v0.7: Friends ----

    private static FriendsScreen.Actions friendsNoop() {
        return new FriendsScreen.Actions() {
            public void onBack() {} public void onTurnOn(String n) {} public void onShareCode() {}
            public void onNewCode() {} public void onAdd(String c) {} public void onRemove(int i) {}
            public void onEditNick() {} public void onPrivacy() {} public void onDelete() {}
            public void onBoardMode(int m) {} public void onNudge(int i) {} public void onShareGoal(boolean b) {}
            public void onFriendAlerts(boolean b) {} public void onDinner() {}
        };
    }

    @Test public void friendsOff() {
        FriendsScreen f = new FriendsScreen(paparazzi.getContext(), friendsNoop());
        FriendsScreen.State s = new FriendsScreen.State();
        f.bind(s);
        paparazzi.snapshot(f.view(), "friends_off", 0L);
    }

    @Test public void friendsOn() {
        FriendsScreen f = new FriendsScreen(paparazzi.getContext(), friendsNoop());
        FriendsScreen.State s = new FriendsScreen.State();
        s.on = true;
        s.nick = "Latish";
        s.code = "K7P 4QX";
        s.names = new ArrayList<>(Arrays.asList("Priya", "Ravi", "Sai"));
        s.since = new ArrayList<>(Arrays.asList("Friends since 22 Dec 2026", "Friends since 22 Dec 2026", "Friends since 23 Dec 2026"));
        s.message = "Added Sai. Hope they're worse than you.";
        s.boardLoading = false;
        s.board = new ArrayList<>(Arrays.asList(
                new FriendsScreen.Row(1, "Priya", false, "1h 05m", "Under goal · 🔥 4 days", Guilt.TIER_COLORS[1]),
                new FriendsScreen.Row(2, "Latish", true, "2h 40m", "Over goal by 40m", Guilt.TIER_COLORS[2]),
                new FriendsScreen.Row(3, "Sai", false, "3h 10m", "Over goal by 1h 10m", Guilt.TIER_COLORS[3]),
                new FriendsScreen.Row(4, "Ravi", false, "5h 25m", "Over goal by 3h 25m", Guilt.TIER_COLORS[4])));
        s.boardRoast = "Ravi, that's not a ranking, that's a cry for help.";
        f.bind(s);
        paparazzi.snapshot(f.view(), "friends_on", 0L);
    }

    @Test public void friendsEmpty() {
        FriendsScreen f = new FriendsScreen(paparazzi.getContext(), friendsNoop());
        FriendsScreen.State s = new FriendsScreen.State();
        s.on = true;
        s.nick = "Latish";
        s.code = "K7P 4QX";
        s.emptyRoast = "Zero friends added. Your phone is your only friend, and it's tired.";
        f.bind(s);
        paparazzi.snapshot(f.view(), "friends_empty", 0L);
    }

    // ---- v0.7d: dinner challenge ----

    private static DinnerScreen.Actions dinnerNoop() {
        return new DinnerScreen.Actions() {
            public void onBack() {} public void onOpenFriends() {} public void onOpenApp() {} public void onStake(int i) {}
            public void onLength(int i) {} public void onCreate(String s) {} public void onJoin(String c) {} public void onScan() {}
            public void onStart() {} public void onLeave() {} public void onEnd() {} public void onShare() {} public void onDone() {}
        };
    }

    private static android.graphics.Bitmap qr(String text) {
        io.nayuki.qrcodegen.QrCode q = io.nayuki.qrcodegen.QrCode.encodeText(text, io.nayuki.qrcodegen.QrCode.Ecc.MEDIUM);
        int n = q.size, sc = 600 / n;
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(n * sc, n * sc, android.graphics.Bitmap.Config.ARGB_8888);
        for (int y = 0; y < n * sc; y++) for (int x = 0; x < n * sc; x++) b.setPixel(x, y, q.getModule(x / sc, y / sc) ? 0xFF111114 : 0xFFFFFFFF);
        return b;
    }

    @Test public void dinnerStart() {
        DinnerScreen d = new DinnerScreen(paparazzi.getContext(), dinnerNoop());
        d.bind(new DinnerScreen.State());
        paparazzi.snapshot(d.view(), "dinner_start", 0L);
    }

    @Test public void dinnerLobby() {
        DinnerScreen d = new DinnerScreen(paparazzi.getContext(), dinnerNoop());
        DinnerScreen.State s = new DinnerScreen.State();
        s.mode = "lobby";
        s.amHost = true;
        s.code = "QF7 K2M";
        s.stakeText = "Pays the bill";
        s.subline = "1 hour";
        s.qr = qr(Dinner.QR_PREFIX + "QF7K2M");
        s.players = new ArrayList<>(Arrays.asList(new String[]{"Latish (you)", "ready", "🙂"},
                new String[]{"Priya", "ready", "🙂"}, new String[]{"Ravi", "ready", "🙂"}, new String[]{"Sai", "ready", "🙂"}));
        d.bind(s);
        paparazzi.snapshot(d.view(), "dinner_lobby", 0L);
    }

    @Test public void dinnerLive() {
        DinnerScreen d = new DinnerScreen(paparazzi.getContext(), dinnerNoop());
        DinnerScreen.State s = new DinnerScreen.State();
        s.mode = "live";
        s.headline = "3 still holding out";
        s.subline = "Ends at 9:40 pm · 37m to go";
        s.players = new ArrayList<>(Arrays.asList(new String[]{"Latish (you)", "holding", "✅"},
                new String[]{"Priya", "holding", "✅"}, new String[]{"Ravi", "touched it after 23m · pays", "💸"},
                new String[]{"Sai", "holding", "✅"}));
        d.bind(s);
        paparazzi.snapshot(d.view(), "dinner_live", 0L);
    }

    @Test public void dinnerEnded() {
        DinnerScreen d = new DinnerScreen(paparazzi.getContext(), dinnerNoop());
        DinnerScreen.State s = new DinnerScreen.State();
        s.mode = "ended";
        s.banner = "Ravi pays the bill";
        s.roast = "Ravi lasted 23m. That phone is their real dinner date.";
        s.players = new ArrayList<>(Arrays.asList(new String[]{"Latish (you)", "held out 🏆", "🏆"},
                new String[]{"Priya", "held out 🏆", "🏆"}, new String[]{"Sai", "lasted 41m", "💀"},
                new String[]{"Ravi", "lasted 23m · pays", "💸"}));
        d.bind(s);
        paparazzi.snapshot(d.view(), "dinner_ended", 0L);
    }

    /** A stand-in app icon: rounded tile in the app's colour with its first letter. */
    private static Drawable appIcon(Context c, String name, String color) {
        int s = 120;
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(s, s, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas cv = new android.graphics.Canvas(b);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setColor(android.graphics.Color.parseColor(color));
        cv.drawRoundRect(new android.graphics.RectF(0, 0, s, s), 34, 34, p);
        p.setColor(0xFFFFFFFF);
        p.setTextSize(58);
        p.setFakeBoldText(true);
        p.setTextAlign(android.graphics.Paint.Align.CENTER);
        android.graphics.Paint.FontMetrics fm = p.getFontMetrics();
        cv.drawText(name.substring(0, 1), s / 2f, s / 2f - (fm.ascent + fm.descent) / 2f, p);
        return new android.graphics.drawable.BitmapDrawable(c.getResources(), b);
    }

    @Test public void shareCard() {
        com.guilttrip.app.ui.ShareCard.Data d = new com.guilttrip.app.ui.ShareCard.Data();
        d.date = "Fri, 18 Dec";
        d.time = "3h 10m";
        d.goal = "of 2h goal";
        d.level = "Level 4 · Way over";
        d.color = Guilt.TIER_COLORS[3];
        d.roast = "3h 10m. Your goal called. It wants a divorce.";
        d.unlocks = "64"; d.streak = "3"; d.topApp = "Instagram"; d.topAppTime = "1h 12m";
        android.graphics.Bitmap b = com.guilttrip.app.ui.ShareCard.render(paparazzi.getContext(), d);
        android.widget.ImageView iv = new android.widget.ImageView(paparazzi.getContext());
        iv.setImageBitmap(b);
        iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        iv.setBackgroundColor(0xFF000000);
        paparazzi.snapshot(iv, "share_card", 0L);
    }

    @Test public void gateScreen() {
        com.guilttrip.app.ui.GateScreen g = new com.guilttrip.app.ui.GateScreen(paparazzi.getContext(), "Instagram",
                "30m over your goal.", "Is Instagram really worth it?", "Today 2h 30m  ·  goal 2h",
                Guilt.TIER_COLORS[2], new com.guilttrip.app.ui.GateScreen.Actions() {
                    public void onLeave() {} public void onOpenAnyway() {}
                });
        paparazzi.snapshot(g.view(), "gate", 0L);
    }

    @Test public void appLimits() {
        Context c = paparazzi.getContext();
        String[][] apps = {{"Instagram", "#E1306C", "72", "45"}, {"YouTube", "#FF0000", "50", "60"},
                {"WhatsApp", "#25D366", "41", "0"}, {"Chrome", "#FBBC04", "22", "0"}, {"Netflix", "#E50914", "15", "0"},
                {"Snapchat", "#FFC400", "6", "0"}, {"X", "#111111", "3", "0"}};
        List<com.guilttrip.app.ui.LimitsScreen.App> list = new ArrayList<>();
        for (String[] a : apps) list.add(new com.guilttrip.app.ui.LimitsScreen.App(a[0], a[0], appIcon(c, a[0], a[1]),
                Long.parseLong(a[2]) * M, Integer.parseInt(a[3])));
        com.guilttrip.app.ui.LimitsScreen s = new com.guilttrip.app.ui.LimitsScreen(c, list,
                new com.guilttrip.app.ui.LimitsScreen.Actions() { public void onBack() {} public void onPick(com.guilttrip.app.ui.LimitsScreen.App a) {} });
        paparazzi.snapshot(s.view(), "app_limits", 0L);
    }

    @Test public void allowList() {
        Context c = paparazzi.getContext();
        String[][] apps = {{"Amazon Music", "#00A8E1"}, {"Google Maps", "#34A853"}, {"Phone", "#1A73E8"},
                {"PhonePe", "#5F259F"}, {"Spotify", "#1DB954"}, {"Chrome", "#FBBC04"}, {"Instagram", "#E1306C"},
                {"Netflix", "#E50914"}, {"WhatsApp", "#25D366"}, {"YouTube", "#FF0000"}};
        List<AllowListScreen.App> list = new ArrayList<>();
        for (String[] a : apps) list.add(new AllowListScreen.App(a[0], a[0], appIcon(c, a[0], a[1])));
        AllowListScreen s = new AllowListScreen(c, list,
                new HashSet<>(Arrays.asList("Amazon Music", "Google Maps", "Phone", "PhonePe", "Spotify")),
                new AllowListScreen.Actions() { public void onBack() {} public void onChanged() {} });
        paparazzi.snapshot(s.view(), "allow_list", 0L);
    }
}
