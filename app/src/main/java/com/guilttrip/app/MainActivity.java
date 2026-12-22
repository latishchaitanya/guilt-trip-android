package com.guilttrip.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Toast;

import com.guilttrip.app.ui.DashboardScreen;
import com.guilttrip.app.ui.SetupScreen;

/** Shows the setup screen until the required permissions are in, then the dashboard. */
public class MainActivity extends Activity {

    private static final int[] ROTATE_SECS = {30, 60, 120, 300};
    public static final String ACTION_SHARE = "com.guilttrip.app.SHARE_ROAST";
    private int challengeLen = 1; // index into Challenge.LENGTHS_MIN
    private boolean shareWhenReady;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private DashboardScreen dashboard;
    private SetupScreen setup;
    private boolean showingSetup;
    private boolean setupFromDashboard;

    private final Runnable ticker = new Runnable() {
        @Override public void run() { refresh(); handler.postDelayed(this, 30_000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        dashboard = new DashboardScreen(this, dashboardActions);
        setup = new SetupScreen(this, setupActions);
        long len = Prefs.challengeLenMs(this) / 60_000L;
        for (int i = 0; i < Challenge.LENGTHS_MIN.length; i++) if (Challenge.LENGTHS_MIN[i] == len) challengeLen = i;
        shareWhenReady = ACTION_SHARE.equals(getIntent().getAction());
    }

    @Override protected void onResume() {
        super.onResume();
        boolean ready = usageOk() && overlayOk();
        // Brings the pill back after an update or if the phone killed it.
        if (Prefs.enabled(this) && ready) {
            OverlayService.start(this);
            ReportReceiver.schedule(this);
        }
        if (!ready || !Prefs.setupDone(this)) showSetup(false);
        else if (!showingSetup) showDashboard();
        handler.post(ticker);
        if (shareWhenReady && !showingSetup) {   // opened from the report card's "Share" button
            shareWhenReady = false;
            Share.today(this);
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (ACTION_SHARE.equals(intent.getAction())) shareWhenReady = true;
    }

    @Override protected void onPause() {
        handler.removeCallbacks(ticker);
        super.onPause();
    }

    @Override public void onBackPressed() {
        if (showingSetup && setupFromDashboard) showDashboard();
        else super.onBackPressed();
    }

    // ---------- screens ----------

    private void showSetup(boolean fromDashboard) {
        setupFromDashboard = fromDashboard;
        if (!showingSetup) setContentView(setup.view());
        showingSetup = true;
        refresh();
    }

    private void showDashboard() {
        showingSetup = false;
        setContentView(dashboard.view());
        refresh();
    }

    private boolean usageOk() { return ScreenTime.hasUsageAccess(this); }
    private boolean overlayOk() { return Settings.canDrawOverlays(this); }
    private boolean notifOk() {
        return Build.VERSION.SDK_INT < 33
                || checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
    }

    private void refresh() {
        if (showingSetup) {
            SetupScreen.State s = new SetupScreen.State();
            s.usage = usageOk();
            s.overlay = overlayOk();
            s.notifications = notifOk();
            s.background = KeepAlive.isExempt(this);
            s.brand = KeepAlive.brandName();
            s.brandSteps = KeepAlive.brandSteps();
            s.fromDashboard = setupFromDashboard;
            setup.bind(s);
            return;
        }

        DashboardScreen.State s = new DashboardScreen.State();
        long goalMs = Prefs.goalMinutes(this) * 60_000L;
        s.goalMs = goalMs;
        s.hasData = usageOk();
        if (s.hasData) {
            ScreenTime.Result r = ScreenTime.today(this);
            s.totalMs = r.totalMs;
            s.tier = Guilt.tier(r.totalMs, goalMs);
            s.tierColor = Guilt.TIER_COLORS[s.tier];
            s.unlocks = r.unlocks;
            s.streak = ScreenTime.streakBeforeToday(this, goalMs);
            s.topApp = r.topAppLabel;
            s.topAppMs = r.topAppMs;
            s.pillText = Guilt.message(this, r);
        } else {
            s.pillText = "3h 12m. Your phone has seen more of you than your family.";
        }
        s.lang = indexOf(Guilt.LANG_CODES, Prefs.lang(this));
        s.tone = Prefs.tone(this);
        s.rotate = indexOf(ROTATE_SECS, Prefs.rotateSec(this));
        s.onlyOver = Prefs.onlyOverGoal(this);
        s.allowCount = Prefs.allowList(this).size();
        s.enabled = Prefs.enabled(this);
        s.ready = usageOk() && overlayOk();
        s.protectedBg = KeepAlive.isExempt(this);
        s.allPermissions = s.ready && notifOk() && s.protectedBg;
        s.version = versionName();
        // v0.4
        s.challenge = Prefs.challengeState(this);
        s.challengeLen = challengeLen;
        s.wins = Prefs.challengeWins(this);
        s.losses = Prefs.challengeLosses(this);
        String res = Prefs.challengeResult(this);
        if ("win".equals(res)) {
            s.lastResult = "Last time: " + ScreenTime.format(Prefs.challengeLenMs(this)) + " phone-free 🏆";
        } else if ("fail".equals(res)) {
            s.lastResult = "Last time: lasted " + RoastPicker.fmtShort(Prefs.challengeLasted(this))
                    + " of " + ScreenTime.format(Prefs.challengeLenMs(this)) + " 💀";
        }
        s.limitCount = Prefs.appLimits(this).size();
        s.gate = Prefs.gateEnabled(this);
        s.vibrate = Prefs.vibrateEnabled(this);
        s.pulse = Prefs.pulseEnabled(this);
        // v0.5
        if (s.hasData) {
            ScreenTime.Result r5 = ScreenTime.today(this);
            s.hours = r5.hours;
            int pk = Habits.peakHour(r5.hours);
            s.peak = pk < 0 ? null : "Worst hour: " + Habits.hourName(pk);
            s.tier = Guilt.tier(this, r5);
            s.tierColor = Guilt.TIER_COLORS[s.tier];
            s.coachTarget = HabitsRunner.coach(this);
            s.coachAvg = HabitsRunner.recentAverage(this);
        }
        s.achCount = Prefs.achievements(this).size();
        s.bedtimeOn = Prefs.bedtimeOn(this);
        s.bedtimeText = "Counts double from " + Habits.hourName(Prefs.bedtimeStart(this)) + " to "
                + Habits.hourName(Prefs.bedtimeWake(this)) + " · tap to change";
        s.quietOn = Prefs.quietOn(this);
        s.quietText = "No pill " + (Prefs.quietWeekdaysOnly(this) ? "on weekdays " : "every day ") + Habits.hourName(Prefs.quietStart(this))
                + " to " + Habits.hourName(Prefs.quietEnd(this)) + " · tap to change";
        s.speak = Prefs.speakOn(this);
        // v0.7
        s.friendsOn = Online.on(this);
        s.friendCount = Prefs.friendCount(this);
        s.friendCode = FriendCode.pretty(Prefs.myCode(this));
        dashboard.bind(s);
    }

    /** After any roast setting changes: new line now, in the app and on the pill. */
    private void settingsChanged() {
        Guilt.reshuffle();
        OverlayService.poke(this);
        refresh();
    }

    // ---------- actions ----------

    private final DashboardScreen.Actions dashboardActions = new DashboardScreen.Actions() {
        @Override public void onLanguage(int i) { Prefs.setLang(MainActivity.this, Guilt.LANG_CODES[i]); settingsChanged(); }
        @Override public void onTone(int i) { Prefs.setTone(MainActivity.this, i); settingsChanged(); }
        @Override public void onRotate(int i) { Prefs.setRotateSec(MainActivity.this, ROTATE_SECS[i]); settingsChanged(); }
        @Override public void onGoalChanging(int m) { Prefs.setGoalMinutes(MainActivity.this, m); refresh(); }
        @Override public void onGoalChanged(int m) { Prefs.setGoalMinutes(MainActivity.this, m); settingsChanged(); }
        @Override public void onOnlyOver(boolean on) { Prefs.setOnlyOverGoal(MainActivity.this, on); settingsChanged(); }
        @Override public void onAllowList() { startActivity(new Intent(MainActivity.this, AllowListActivity.class)); }
        @Override public void onReportPreview() {
            if (!usageOk()) return;
            if (!notifOk()) {
                Toast.makeText(MainActivity.this, "Allow notifications first (Settings › Permissions)", Toast.LENGTH_SHORT).show();
                return;
            }
            ReportReceiver.post(MainActivity.this);
            Toast.makeText(MainActivity.this, "Check your notifications 👀", Toast.LENGTH_SHORT).show();
        }
        @Override public void onBackground() {
            if (!KeepAlive.isExempt(MainActivity.this)) KeepAlive.requestExemption(MainActivity.this);
            else if (KeepAlive.brandName() != null) KeepAlive.openBrandSettings(MainActivity.this);
            else Toast.makeText(MainActivity.this, "Already protected", Toast.LENGTH_SHORT).show();
        }
        @Override public void onPermissions() { showSetup(true); }
        @Override public void onToggle() {
            if (!(usageOk() && overlayOk())) { showSetup(false); return; }
            boolean on = !Prefs.enabled(MainActivity.this);
            Prefs.setEnabled(MainActivity.this, on);
            if (on) {
                OverlayService.start(MainActivity.this);
                ReportReceiver.schedule(MainActivity.this);
                Toast.makeText(MainActivity.this, "Guilt activated. Good luck. 🔥", Toast.LENGTH_SHORT).show();
            } else {
                OverlayService.stop(MainActivity.this);
            }
            refresh();
        }
        @Override public void onShuffle() { settingsChanged(); }

        // v0.4
        @Override public void onShare() { Share.today(MainActivity.this); }
        @Override public void onChallengeLength(int i) { challengeLen = i; refresh(); }
        @Override public void onChallengeStart() {
            Challenge.arm(MainActivity.this, Challenge.LENGTHS_MIN[challengeLen] * 60_000L);
            Toast.makeText(MainActivity.this, "Now lock your phone. The clock starts when the screen goes off.",
                    Toast.LENGTH_LONG).show();
            refresh();
        }
        @Override public void onChallengeCancel() { Challenge.cancel(MainActivity.this); refresh(); }
        @Override public void onAppLimits() { startActivity(new Intent(MainActivity.this, AppLimitsActivity.class)); }
        @Override public void onGate(boolean on) { Prefs.setGateEnabled(MainActivity.this, on); OverlayService.poke(MainActivity.this); }
        @Override public void onVibrate(boolean on) { Prefs.setVibrateEnabled(MainActivity.this, on); }
        @Override public void onPulse(boolean on) { Prefs.setPulseEnabled(MainActivity.this, on); }

        // v0.5
        @Override public void onCoachAccept() {
            long t = HabitsRunner.coach(MainActivity.this);
            if (t > 0) Prefs.setGoalMinutes(MainActivity.this, (int) (t / 60_000L));
            Prefs.snoozeCoach(MainActivity.this, System.currentTimeMillis() + 7 * 24 * 3_600_000L);
            settingsChanged();
        }
        @Override public void onCoachDismiss() {
            Prefs.snoozeCoach(MainActivity.this, System.currentTimeMillis() + 7 * 24 * 3_600_000L);
            refresh();
        }
        @Override public void onAchievements() {
            java.util.Map<String, Long> have = Prefs.achievements(MainActivity.this);
            java.util.List<String> rows = new java.util.ArrayList<>();
            for (Habits.Badge b : Habits.BADGES.values()) {
                rows.add((have.containsKey(b.id) ? b.emoji + "  " : "🔒  ") + b.name + "\n      " + b.desc);
            }
            new android.app.AlertDialog.Builder(MainActivity.this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Achievements · " + have.size() + " / " + Habits.BADGES.size())
                    .setItems(rows.toArray(new String[0]), null)
                    .setPositiveButton("Close", null).show();
        }
        @Override public void onBedtime(boolean on) {
            Prefs.setBedtime(MainActivity.this, on, Prefs.bedtimeStart(MainActivity.this), Prefs.bedtimeWake(MainActivity.this));
            settingsChanged();
        }
        @Override public void onEditBedtime() {
            pickHour("Bedtime starts at", Prefs.bedtimeStart(MainActivity.this), start ->
                    pickHour("Wake up at", Prefs.bedtimeWake(MainActivity.this), wake -> {
                        Prefs.setBedtime(MainActivity.this, true, start, wake);
                        settingsChanged();
                    }));
        }
        @Override public void onQuiet(boolean on) {
            Prefs.setQuiet(MainActivity.this, on, Prefs.quietStart(MainActivity.this), Prefs.quietEnd(MainActivity.this),
                    Prefs.quietWeekdaysOnly(MainActivity.this));
            settingsChanged();
        }
        @Override public void onEditQuiet() {
            pickHour("Quiet hours start at", Prefs.quietStart(MainActivity.this), start ->
                    pickHour("Quiet hours end at", Prefs.quietEnd(MainActivity.this), end ->
                            new android.app.AlertDialog.Builder(MainActivity.this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                                    .setTitle("Which days?")
                                    .setItems(new String[]{"Weekdays only", "Every day"}, (d, w) -> {
                                        Prefs.setQuiet(MainActivity.this, true, start, end, w == 0);
                                        settingsChanged();
                                    }).show()));
        }
        @Override public void onSpeak(boolean on) {
            Prefs.setSpeakOn(MainActivity.this, on);
            if (on) Speaker.say(MainActivity.this, "Okay. I'll say it out loud.");
        }
        @Override public void onSay() {
            if (usageOk()) Speaker.say(MainActivity.this, Guilt.message(MainActivity.this, ScreenTime.today(MainActivity.this)));
        }
        @Override public void onReportProblem() {
            String body = "**What happened?**\n\n\n**What did you expect?**\n\n\n---\nPhone: " + Build.MANUFACTURER + " " + Build.MODEL
                    + "\nAndroid: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\nGuilt Trip: " + versionName();
            openIssue("Problem: ", body);
        }
        @Override public void onFriends() { startActivity(new Intent(MainActivity.this, FriendsActivity.class)); }
        @Override public void onSuggestRoast() {
            openIssue("Roast suggestion: ", "**Language:** " + Guilt.LANG_NAMES[indexOf(Guilt.LANG_CODES, Prefs.lang(MainActivity.this))]
                    + "\n**Tone:** " + Guilt.TONE_NAMES[Prefs.tone(MainActivity.this)] + "\n**Roast:**\n\n");
        }
    };

    private interface HourPick { void on(int hour); }

    private void pickHour(String title, int hour, HourPick done) {
        android.app.TimePickerDialog d = new android.app.TimePickerDialog(this,
                android.R.style.Theme_DeviceDefault_Dialog_Alert, (v, h, m) -> done.on(h), hour, 0, false);
        d.setTitle(title);
        d.show();
    }

    private void openIssue(String title, String body) {
        try {
            String url = "https://github.com/latishchaitanya/guilt-trip-android/issues/new?title="
                    + java.net.URLEncoder.encode(title, "UTF-8") + "&body=" + java.net.URLEncoder.encode(body, "UTF-8");
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "Couldn't open the browser", Toast.LENGTH_SHORT).show();
        }
    }

    private final SetupScreen.Actions setupActions = new SetupScreen.Actions() {
        @Override public void onUsage() {
            startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
        }
        @Override public void onOverlay() {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        }
        @Override public void onNotifications() {
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7);
            }
        }
        @Override public void onBackground() { KeepAlive.requestExemption(MainActivity.this); }
        @Override public void onBrand() { KeepAlive.openBrandSettings(MainActivity.this); }
        @Override public void onContinue() {
            if (!(usageOk() && overlayOk())) return;
            Prefs.setSetupDone(MainActivity.this, true);
            showDashboard();
        }
    };

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        refresh();
    }

    // ---------- helpers ----------

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    private static int indexOf(String[] a, String v) {
        for (int i = 0; i < a.length; i++) if (a[i].equals(v)) return i;
        return 0;
    }

    private static int indexOf(int[] a, int v) {
        for (int i = 0; i < a.length; i++) if (a[i] == v) return i;
        return 1;
    }
}
