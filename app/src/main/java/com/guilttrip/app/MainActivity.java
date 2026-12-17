package com.guilttrip.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/** One screen: today's numbers, setup, roast settings, goal, on/off. Built in code, no XML. */
public class MainActivity extends Activity {

    private static final int BG = 0xFF111114, CARD = 0xFF1D1D22, TEXT = 0xFFF2F2F5,
            MUTED = 0xFF9A9AA5, ACCENT = 0xFFFF5A4E, OK = 0xFF66BB6A;

    private static final int[] ROTATE_SECS = {30, 60, 120, 300};
    private static final String[] ROTATE_NAMES = {"30 sec", "1 min", "2 min", "5 min"};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView bigTime, goalLine, unlocksStat, streakStat, preview, goalValue, allowBtnText;
    private Button usageBtn, overlayBtn, notifBtn, batteryBtn, brandBtn, toggleBtn;
    private Button[] langBtns, toneBtns, rotateBtns;
    private Switch onlyOver;

    private final Runnable ticker = new Runnable() {
        @Override public void run() { refresh(); handler.postDelayed(this, 30_000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        setContentView(buildUi());
    }

    @Override protected void onResume() {
        super.onResume();
        // Brings the pill back after an update or if the phone killed it.
        if (Prefs.enabled(this) && usageOk() && overlayOk()) {
            OverlayService.start(this);
            ReportReceiver.schedule(this);
        }
        handler.post(ticker);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(ticker);
        super.onPause();
    }

    // ---------- state ----------

    private boolean usageOk() { return ScreenTime.hasUsageAccess(this); }
    private boolean overlayOk() { return Settings.canDrawOverlays(this); }
    private boolean notifOk() {
        return Build.VERSION.SDK_INT < 33
                || checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
    }

    private void refresh() {
        long goalMs = Prefs.goalMinutes(this) * 60_000L;
        goalValue.setText(ScreenTime.format(goalMs));

        if (usageOk()) {
            ScreenTime.Result r = ScreenTime.today(this);
            int tier = Guilt.tier(r.totalMs, goalMs);
            bigTime.setText(ScreenTime.format(r.totalMs));
            bigTime.setTextColor(lighten(Guilt.TIER_COLORS[tier]));
            String top = r.topAppLabel == null ? "" :
                    "  ·  top: " + r.topAppLabel + " (" + ScreenTime.format(r.topAppMs) + ")";
            goalLine.setText("today, goal " + ScreenTime.format(goalMs) + top);
            unlocksStat.setText(String.valueOf(r.unlocks));
            int streak = ScreenTime.streakBeforeToday(this, goalMs);
            streakStat.setText(streak + (streak == 1 ? " day" : " days"));
            preview.setText(Guilt.message(this, r));
            ((GradientDrawable) preview.getBackground()).setColor(Guilt.TIER_COLORS[tier]);
        } else {
            bigTime.setText("—");
            bigTime.setTextColor(MUTED);
            goalLine.setText("Allow usage access below so I can start judging you.");
            unlocksStat.setText("—");
            streakStat.setText("—");
            preview.setText("3h 12m. Your phone has seen more of you than your family.");
        }

        styleStep(usageBtn, usageOk(), "1. Allow usage access", "✓ Usage access allowed");
        styleStep(overlayBtn, overlayOk(), "2. Allow display over other apps", "✓ Can display over apps");
        styleStep(notifBtn, notifOk(), "3. Allow notifications", "✓ Notifications allowed");
        styleStep(batteryBtn, KeepAlive.isExempt(this), "4. Let it run in the background", "✓ Runs in the background");

        select(langBtns, indexOf(Guilt.LANG_CODES, Prefs.lang(this)));
        select(toneBtns, Prefs.tone(this));
        select(rotateBtns, indexOf(ROTATE_SECS, Prefs.rotateSec(this)));
        onlyOver.setChecked(Prefs.onlyOverGoal(this));
        allowBtnText.setText("Apps that don't count (" + Prefs.allowList(this).size() + ")");

        boolean ready = usageOk() && overlayOk();
        boolean on = Prefs.enabled(this);
        toggleBtn.setEnabled(ready);
        toggleBtn.setText(!ready ? "Finish steps 1 and 2 first" : on ? "Turn off the guilt" : "Start the guilt");
        toggleBtn.setBackground(round(!ready ? CARD : on ? 0xFF3A3A44 : ACCENT, 28));
        toggleBtn.setTextColor(ready ? 0xFFFFFFFF : MUTED);
    }

    /** After any roast setting changes: new line now, in the app and on the pill. */
    private void settingsChanged() {
        Guilt.reshuffle();
        OverlayService.poke(this);
        refresh();
    }

    // ---------- actions ----------

    private void toggle() {
        boolean on = !Prefs.enabled(this);
        Prefs.setEnabled(this, on);
        if (on) {
            OverlayService.start(this);
            ReportReceiver.schedule(this);
        } else {
            OverlayService.stop(this);
        }
        refresh();
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        refresh();
    }

    // ---------- UI ----------

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(22), dp(36), dp(22), dp(32));
        scroll.addView(col);

        TextView title = text("GUILT TRIP", 14, MUTED);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(0.14f);
        col.addView(title);

        bigTime = text("—", 64, TEXT);
        bigTime.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        col.addView(bigTime, lp(0, dp(2)));
        goalLine = text("", 14, MUTED);
        col.addView(goalLine);

        // Stats
        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        unlocksStat = statCard(stats, "Unlocks today", false);
        streakStat = statCard(stats, "Streak under goal", true);
        col.addView(stats, lp(dp(16), 0));

        // Preview
        col.addView(label("Your pill right now · tap for another"), lp(dp(26), dp(10)));
        preview = text("", 13, 0xFFFFFFFF);
        preview.setPadding(dp(16), dp(8), dp(16), dp(8));
        preview.setGravity(Gravity.CENTER);
        preview.setBackground(round(Guilt.TIER_COLORS[2], 18));
        preview.setOnClickListener(v -> settingsChanged());
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(preview, plp);

        // Setup
        col.addView(label("Setup"), lp(dp(30), dp(10)));
        usageBtn = stepButton(v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        overlayBtn = stepButton(v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));
        notifBtn = stepButton(v -> {
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7);
            }
        });
        batteryBtn = stepButton(v -> KeepAlive.requestExemption(this));
        col.addView(usageBtn, lp(0, dp(8)));
        col.addView(overlayBtn, lp(0, dp(8)));
        col.addView(notifBtn, lp(0, dp(8)));
        col.addView(batteryBtn, lp(0, dp(8)));

        String brand = KeepAlive.brandName();
        if (brand != null) {
            brandBtn = stepButton(v -> KeepAlive.openBrandSettings(this));
            brandBtn.setText("5. Extra step for " + brand + " phones");
            brandBtn.setTextColor(TEXT);
            brandBtn.setBackground(round(CARD, 14));
            col.addView(brandBtn, lp(0, dp(4)));
            col.addView(text(KeepAlive.brandSteps(), 12, MUTED), lp(0, dp(4)));
        }
        col.addView(text("Can't switch on usage access? Settings › Apps › Guilt Trip › ⋮ › "
                + "Allow restricted settings, then try again.", 12, MUTED), lp(dp(4), 0));

        // Roasts
        col.addView(label("Roast language"), lp(dp(30), dp(10)));
        langBtns = segmented(col, Guilt.LANG_NAMES, i -> Prefs.setLang(this, Guilt.LANG_CODES[i]));
        col.addView(text("Telugu and Hinglish roasts are written in English letters. Menus stay in English.",
                12, MUTED), lp(dp(6), 0));

        col.addView(label("How mean should it be?"), lp(dp(24), dp(10)));
        toneBtns = segmented(col, Guilt.TONE_NAMES, i -> Prefs.setTone(this, i));

        col.addView(label("New roast every"), lp(dp(24), dp(10)));
        rotateBtns = segmented(col, ROTATE_NAMES, i -> Prefs.setRotateSec(this, ROTATE_SECS[i]));

        // Goal
        LinearLayout goalRow = new LinearLayout(this);
        goalRow.setOrientation(LinearLayout.HORIZONTAL);
        goalRow.addView(label("Daily goal"), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        goalValue = text("", 15, TEXT);
        goalValue.setTypeface(Typeface.DEFAULT_BOLD);
        goalRow.addView(goalValue);
        col.addView(goalRow, lp(dp(28), dp(6)));

        SeekBar goal = new SeekBar(this);
        goal.setMax(22); // 30 min .. 6 h in 15-min steps
        goal.setProgress((Prefs.goalMinutes(this) - 30) / 15);
        goal.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (fromUser) { Prefs.setGoalMinutes(MainActivity.this, 30 + p * 15); refresh(); }
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) { settingsChanged(); }
        });
        col.addView(goal);

        // Options
        col.addView(label("Options"), lp(dp(26), dp(10)));
        onlyOver = new Switch(this);
        onlyOver.setText("Only show the pill once I'm over my goal");
        onlyOver.setTextColor(TEXT);
        onlyOver.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        onlyOver.setPadding(dp(16), dp(14), dp(16), dp(14));
        onlyOver.setBackground(round(CARD, 14));
        onlyOver.setThumbTintList(ColorStateList.valueOf(ACCENT));
        onlyOver.setOnClickListener(v -> {
            Prefs.setOnlyOverGoal(this, onlyOver.isChecked());
            settingsChanged();
        });
        col.addView(onlyOver, lp(0, dp(8)));

        Button allow = optionButton(v -> startActivity(new Intent(this, AllowListActivity.class)));
        allowBtnText = allow;
        col.addView(allow, lp(0, dp(8)));

        Button report = optionButton(v -> {
            if (!usageOk()) return;
            ReportReceiver.post(this);
            Toast.makeText(this, "Report card sent to your notifications", Toast.LENGTH_SHORT).show();
        });
        report.setText("Preview tonight's report card (comes at 10 pm)");
        col.addView(report, lp(0, 0));

        // Toggle
        toggleBtn = new Button(this);
        toggleBtn.setAllCaps(false);
        toggleBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        toggleBtn.setTypeface(Typeface.DEFAULT_BOLD);
        toggleBtn.setStateListAnimator(null);
        toggleBtn.setOnClickListener(v -> toggle());
        LinearLayout.LayoutParams tgl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
        tgl.topMargin = dp(32);
        col.addView(toggleBtn, tgl);

        TextView foot = text("The pill sits under the status bar, never blocks your taps, and hides "
                + "during full-screen videos. Use the notification to hide it for 15 minutes.", 12, MUTED);
        foot.setGravity(Gravity.CENTER);
        col.addView(foot, lp(dp(12), 0));

        return scroll;
    }

    private interface Pick { void on(int i); }

    private Button[] segmented(LinearLayout parent, String[] names, Pick pick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button[] out = new Button[names.length];
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setAllCaps(false);
            b.setText(names[i]);
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, names.length > 3 ? 13 : 14);
            b.setPadding(0, 0, 0, 0);
            b.setStateListAnimator(null);
            b.setOnClickListener(v -> { pick.on(idx); settingsChanged(); });
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, dp(44), 1);
            if (i > 0) l.leftMargin = dp(6);
            row.addView(b, l);
            out[i] = b;
        }
        parent.addView(row);
        return out;
    }

    private void select(Button[] btns, int sel) {
        for (int i = 0; i < btns.length; i++) {
            boolean s = i == sel;
            btns[i].setBackground(round(s ? ACCENT : CARD, 20));
            btns[i].setTextColor(s ? 0xFFFFFFFF : MUTED);
        }
    }

    private TextView statCard(LinearLayout row, String name, boolean last) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(round(CARD, 14));
        TextView v = text("—", 22, TEXT);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(v);
        card.addView(text(name, 12, MUTED));
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        if (last) l.leftMargin = dp(10);
        row.addView(card, l);
        return v;
    }

    private Button stepButton(View.OnClickListener l) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        b.setPadding(dp(16), 0, dp(16), 0);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setStateListAnimator(null);
        b.setMinHeight(dp(52));
        b.setOnClickListener(l);
        return b;
    }

    private Button optionButton(View.OnClickListener l) {
        Button b = stepButton(l);
        b.setTextColor(TEXT);
        b.setBackground(round(CARD, 14));
        return b;
    }

    private void styleStep(Button b, boolean done, String todo, String doneText) {
        b.setText(done ? doneText : todo);
        b.setTextColor(done ? OK : TEXT);
        GradientDrawable bg = round(CARD, 14);
        bg.setStroke(dp(1), done ? 0x5543A047 : ACCENT);
        b.setBackground(bg);
        b.setEnabled(!done);
    }

    private TextView label(String s) {
        TextView t = text(s.toUpperCase(), 12, MUTED);
        t.setLetterSpacing(0.08f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView text(String s, float sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        return t;
    }

    private LinearLayout.LayoutParams lp(int top, int bottom) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        l.topMargin = top;
        l.bottomMargin = bottom;
        return l;
    }

    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private static int indexOf(String[] a, String v) {
        for (int i = 0; i < a.length; i++) if (a[i].equals(v)) return i;
        return 0;
    }

    private static int indexOf(int[] a, int v) {
        for (int i = 0; i < a.length; i++) if (a[i] == v) return i;
        return 1;
    }

    private static int lighten(int c) {
        int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
        r = r + (255 - r) * 2 / 5; g = g + (255 - g) * 2 / 5; b = b + (255 - b) * 2 / 5;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
