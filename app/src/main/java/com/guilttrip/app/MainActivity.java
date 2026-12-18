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
    };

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
