package com.guilttrip.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.guilttrip.app.R;

/** The main screen. Built once; bind() refreshes it with the latest numbers and settings. */
public class DashboardScreen {

    /** Everything the screen shows. */
    public static class State {
        public boolean hasData;
        public long totalMs, goalMs;
        public int tier;               // 0..4
        public int tierColor;
        public int unlocks;
        public int streak;
        public String topApp;          // may be null
        public long topAppMs;
        public String pillText;
        public int lang, tone, rotate; // selected indexes
        public boolean onlyOver;
        public int allowCount;
        public boolean enabled;        // guilt on
        public boolean ready;          // required permissions granted
        public boolean protectedBg;    // battery exemption granted
        public boolean allPermissions; // every setup step done
        public String version = "";
    }

    public interface Actions {
        void onLanguage(int i);
        void onTone(int i);
        void onRotate(int i);
        void onGoalChanging(int minutes);
        void onGoalChanged(int minutes);
        void onOnlyOver(boolean on);
        void onAllowList();
        void onReportPreview();
        void onBackground();
        void onPermissions();
        void onToggle();
        void onShuffle();
    }

    public static final String[] LANGS = {"English", "Telugu", "Hinglish"};
    public static final String[] TONE_NAMES = {"Gentle", "Honest", "Savage", "Pro Max"};
    private static final String[] TONE_EMOJI = {"🌱", "🪞", "🔪", "🔥"};
    private static final String[] TONE_DESC = {"Kind nudges", "Dry facts", "Mean but funny", "No mercy"};
    public static final String[] ROTATE = {"30s", "1 min", "2 min", "5 min"};
    private static final String[] LEVEL_NAMES = {"On track", "Getting there", "Over goal", "Way over", "Double trouble"};
    private static final String[] ZERO_LEVEL_NAMES = {"Almost clean", "Slipping", "Drifting", "Way off", "Lost cause"};

    private final Context c;
    private final Actions a;
    private final ScrollView root;

    private TextView statusChip, ringTime, ringSub, levelChip, levelLine, pill;
    private RingView ring;
    private TextView unlocksVal, streakVal, topVal, topSub;
    private Segmented langSeg, rotateSeg;
    private final LinearLayout[] toneCards = new LinearLayout[4];
    private TextView goalVal, goalSub;
    private SeekBar goalBar;
    private Switch onlyOverSwitch;
    private TextView allowTrail, bgTrail, permTrail;
    private TextView cta, footer;
    private boolean binding;

    public DashboardScreen(Context c, Actions a) {
        this.c = c;
        this.a = a;
        root = new ScrollView(c);
        root.setBackgroundColor(Ui.BG);
        root.setFillViewport(true);
        root.setVerticalScrollBarEnabled(false);
        root.addView(build());
    }

    public View view() { return root; }

    private int dp(float v) { return Ui.dp(c, v); }

    // ------------------------------------------------------------------ build

    private View build() {
        LinearLayout col = Ui.column(c);
        col.setPadding(dp(20), dp(20), dp(20), dp(28));

        // Top bar
        LinearLayout top = Ui.row(c);
        top.addView(Ui.logo(c, 34));
        TextView title = Ui.text(c, "Guilt Trip", 20, Ui.TEXT, Ui.BOLD);
        title.setPadding(dp(10), 0, 0, 0);
        top.addView(title, Ui.weight(1));
        statusChip = Ui.text(c, "", 12, Ui.TEXT, Ui.MEDIUM);
        statusChip.setPadding(dp(12), dp(7), dp(12), dp(7));
        top.addView(statusChip);
        col.addView(top, Ui.matchWrap(c, 4, 18));

        // Hero: ring
        LinearLayout hero = Ui.card(c);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(18), dp(24), dp(18), dp(20));
        FrameLayout ringBox = new FrameLayout(c);
        ring = new RingView(c);
        ringBox.addView(ring, new FrameLayout.LayoutParams(dp(196), dp(196)));
        LinearLayout ringText = Ui.column(c);
        ringText.setGravity(Gravity.CENTER);
        ringTime = Ui.text(c, "", 38, Ui.TEXT, Ui.BLACK);
        ringTime.setGravity(Gravity.CENTER);
        ringSub = Ui.text(c, "", 13, Ui.MUTED, Ui.REGULAR);
        ringSub.setGravity(Gravity.CENTER);
        ringSub.setPadding(0, dp(6), 0, 0);
        ringText.addView(ringTime);
        ringText.addView(ringSub);
        ringBox.addView(ringText, new FrameLayout.LayoutParams(dp(196), dp(196), Gravity.CENTER));
        hero.addView(ringBox, Ui.wrap());
        levelChip = Ui.chip(c, "", Ui.ACCENT);
        LinearLayout.LayoutParams lc = Ui.wrap();
        lc.topMargin = dp(18);
        hero.addView(levelChip, lc);
        levelLine = Ui.text(c, "", 14, Ui.MUTED, Ui.REGULAR);
        levelLine.setGravity(Gravity.CENTER);
        levelLine.setPadding(0, dp(10), 0, 0);
        hero.addView(levelLine);
        col.addView(hero, Ui.matchWrap(c, 0, 14));

        // Pill preview
        LinearLayout pillCard = Ui.card(c);
        LinearLayout pillHead = Ui.row(c);
        pillHead.addView(Ui.text(c, "On your screen now", 14, Ui.TEXT, Ui.MEDIUM), Ui.weight(1));
        ImageView shuffle = Ui.icon(c, R.drawable.ic_shuffle, Ui.MUTED, 18);
        pillHead.addView(shuffle);
        pillCard.addView(pillHead);
        pill = Ui.text(c, "", 13, 0xFFFFFFFF, Ui.MEDIUM);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(dp(16), dp(9), dp(16), dp(9));
        pill.setMaxLines(2);
        pill.setBackground(Ui.round(c, Ui.ACCENT, 20));
        LinearLayout.LayoutParams pl = Ui.wrap();
        pl.gravity = Gravity.CENTER_HORIZONTAL;
        pl.topMargin = dp(16);
        pl.bottomMargin = dp(12);
        pillCard.addView(pill, pl);
        TextView hint = Ui.text(c, "Tap for another roast", 12, Ui.FAINT, Ui.REGULAR);
        hint.setGravity(Gravity.CENTER);
        pillCard.addView(hint);
        pillCard.setBackground(Ui.ripple(c, Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 22), 22));
        pillCard.setOnClickListener(v -> a.onShuffle());
        col.addView(pillCard, Ui.matchWrap(c, 0, 14));

        // Stats
        LinearLayout stats = Ui.row(c);
        stats.setGravity(Gravity.TOP);
        unlocksVal = stat(stats, R.drawable.ic_unlock, 0xFF64B5F6, "Unlocks", false, null);
        streakVal = stat(stats, R.drawable.ic_flame, Ui.ACCENT2, "Day streak", true, null);
        TextView[] top2 = new TextView[1];
        topVal = stat(stats, R.drawable.ic_phone, 0xFFBA68C8, "Top app", true, top2);
        topSub = top2[0];
        col.addView(stats, Ui.matchWrap(c, 0, 26));

        // Roast style
        col.addView(Ui.sectionTitle(c, "Roast style"), Ui.matchWrap(c, 0, 10));
        LinearLayout style = Ui.card(c);
        style.addView(label(R.drawable.ic_globe, "Language"));
        langSeg = new Segmented(c, LANGS, i -> { if (!binding) a.onLanguage(i); });
        style.addView(langSeg.view(), Ui.matchWrap(c, 10, 20));

        style.addView(label(R.drawable.ic_sparkle, "How mean?"));
        LinearLayout grid = Ui.column(c);
        for (int r = 0; r < 2; r++) {
            LinearLayout line = Ui.row(c);
            for (int k = 0; k < 2; k++) {
                int i = r * 2 + k;
                LinearLayout card = toneCard(i);
                LinearLayout.LayoutParams l = Ui.weight(1);
                if (k == 1) l.leftMargin = dp(10);
                line.addView(card, l);
                toneCards[i] = card;
            }
            grid.addView(line, Ui.matchWrap(c, r == 0 ? 10 : 10, 0));
        }
        style.addView(grid, Ui.matchWrap(c, 0, 20));

        style.addView(label(R.drawable.ic_clock, "New roast every"));
        rotateSeg = new Segmented(c, ROTATE, i -> { if (!binding) a.onRotate(i); });
        style.addView(rotateSeg.view(), Ui.matchWrap(c, 10, 0));
        col.addView(style, Ui.matchWrap(c, 0, 26));

        // Daily goal
        col.addView(Ui.sectionTitle(c, "Daily goal"), Ui.matchWrap(c, 0, 10));
        LinearLayout goal = Ui.card(c);
        LinearLayout gHead = Ui.row(c);
        gHead.addView(Ui.iconTile(c, R.drawable.ic_target, Ui.GOOD, 40));
        LinearLayout gText = Ui.column(c);
        gText.setPadding(dp(14), 0, 0, 0);
        goalVal = Ui.text(c, "", 24, Ui.TEXT, Ui.BOLD);
        gText.addView(goalVal);
        goalSub = Ui.text(c, "", 12, Ui.MUTED, Ui.REGULAR);
        TextView gSub = goalSub;
        gSub.setPadding(0, dp(4), 0, 0);
        gText.addView(gSub);
        gHead.addView(gText, Ui.weight(1));
        goal.addView(gHead);
        goalBar = new SeekBar(c);
        goalBar.setMax(24); // 0 .. 6 h in 15-min steps
        goalBar.setProgressTintList(ColorStateList.valueOf(Ui.ACCENT));
        goalBar.setProgressBackgroundTintList(ColorStateList.valueOf(Ui.STROKE));
        goalBar.setThumbTintList(ColorStateList.valueOf(0xFFFFFFFF));
        goalBar.setPadding(dp(4), 0, dp(4), 0);
        goalBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (user) a.onGoalChanging(p * 15);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) { a.onGoalChanged(s.getProgress() * 15); }
        });
        goal.addView(goalBar, Ui.matchWrap(c, 18, 6));
        LinearLayout ends = Ui.row(c);
        ends.addView(Ui.text(c, "Zero", 11, Ui.FAINT, Ui.REGULAR), Ui.weight(1));
        ends.addView(Ui.text(c, "6h", 11, Ui.FAINT, Ui.REGULAR));
        goal.addView(ends);
        col.addView(goal, Ui.matchWrap(c, 0, 26));

        // Settings rows
        col.addView(Ui.sectionTitle(c, "Settings"), Ui.matchWrap(c, 0, 10));
        LinearLayout list = Ui.column(c);
        list.setBackground(Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 22));
        onlyOverSwitch = new Switch(c);
        onlyOverSwitch.setThumbTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}}, new int[]{0xFFFFFFFF, 0xFFB0B0BA}));
        onlyOverSwitch.setTrackTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}}, new int[]{Ui.ACCENT, Ui.STROKE}));
        onlyOverSwitch.setOnCheckedChangeListener((b, on) -> { if (!binding) a.onOnlyOver(on); });
        list.addView(settingRow(R.drawable.ic_eye_off, 0xFF90A4AE, "Only when over goal",
                "Keep the pill hidden until you've earned it", onlyOverSwitch, v -> onlyOverSwitch.toggle()));
        list.addView(Ui.divider(c, 72));
        allowTrail = trail();
        list.addView(settingRow(R.drawable.ic_check_box, Ui.GOOD, "Apps that don't count",
                "Calls, maps, music, payments…", allowTrail, v -> a.onAllowList()));
        list.addView(Ui.divider(c, 72));
        list.addView(settingRow(R.drawable.ic_report, 0xFF64B5F6, "Nightly report card",
                "Arrives at 10 pm · tap to preview", trail("Preview"), v -> a.onReportPreview()));
        list.addView(Ui.divider(c, 72));
        bgTrail = trail();
        list.addView(settingRow(R.drawable.ic_battery, Ui.WARN, "Background protection",
                "Stops your phone from killing the pill", bgTrail, v -> a.onBackground()));
        list.addView(Ui.divider(c, 72));
        permTrail = trail();
        list.addView(settingRow(R.drawable.ic_shield, 0xFFBA68C8, "Permissions",
                "What the app needs and why", permTrail, v -> a.onPermissions()));
        col.addView(list, Ui.matchWrap(c, 0, 26));

        // Main button
        cta = Ui.primaryButton(c, "");
        cta.setOnClickListener(v -> a.onToggle());
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58));
        col.addView(cta, cl);

        footer = Ui.text(c, "", 12, Ui.FAINT, Ui.REGULAR);
        footer.setGravity(Gravity.CENTER);
        footer.setLineSpacing(0, 1.3f);
        col.addView(footer, Ui.matchWrap(c, 18, 0));
        return col;
    }

    private TextView stat(LinearLayout parent, int icon, int color, String name, boolean gap, TextView[] subOut) {
        LinearLayout card = Ui.card(c);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.addView(Ui.iconTile(c, icon, color, 34));
        TextView v = Ui.oneLine(Ui.text(c, "—", 20, Ui.TEXT, Ui.BOLD));
        v.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(26));
        vl.topMargin = dp(12);
        card.addView(v, vl);
        TextView n = Ui.oneLine(Ui.text(c, name, 12, Ui.MUTED, Ui.REGULAR));
        n.setPadding(0, dp(4), 0, 0);
        card.addView(n);
        if (subOut != null) subOut[0] = n;
        LinearLayout.LayoutParams l = Ui.weight(1);
        if (gap) l.leftMargin = dp(10);
        parent.addView(card, l);
        return v;
    }

    private View label(int icon, String s) {
        LinearLayout r = Ui.row(c);
        r.addView(Ui.icon(c, icon, Ui.MUTED, 16));
        TextView t = Ui.text(c, s, 14, Ui.TEXT, Ui.MEDIUM);
        t.setPadding(dp(8), 0, 0, 0);
        r.addView(t);
        return r;
    }

    private LinearLayout toneCard(int i) {
        LinearLayout card = Ui.column(c);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        TextView e = Ui.text(c, TONE_EMOJI[i], 20, Ui.TEXT, Ui.REGULAR);
        card.addView(e);
        TextView n = Ui.text(c, TONE_NAMES[i], 15, Ui.TEXT, Ui.MEDIUM);
        n.setPadding(0, dp(8), 0, 0);
        card.addView(n);
        TextView d = Ui.text(c, TONE_DESC[i], 12, Ui.MUTED, Ui.REGULAR);
        d.setPadding(0, dp(3), 0, 0);
        card.addView(d);
        card.setClickable(true);
        card.setOnClickListener(v -> a.onTone(i));
        return card;
    }

    private View settingRow(int icon, int color, String title, String sub, View trailing, View.OnClickListener click) {
        LinearLayout r = Ui.row(c);
        r.setPadding(dp(16), dp(14), dp(14), dp(14));
        r.addView(Ui.iconTile(c, icon, color, 40));
        LinearLayout t = Ui.column(c);
        t.setPadding(dp(14), 0, dp(10), 0);
        t.addView(Ui.oneLine(Ui.text(c, title, 15, Ui.TEXT, Ui.MEDIUM)));
        TextView s = Ui.text(c, sub, 12, Ui.MUTED, Ui.REGULAR);
        s.setPadding(0, dp(4), 0, 0);
        t.addView(s);
        r.addView(t, Ui.weight(1));
        if (trailing != null) r.addView(trailing);
        r.setBackground(Ui.ripple(c, Ui.round(c, 0x00000000, 22), 22));
        r.setOnClickListener(click);
        return r;
    }

    private TextView trail() { return trail(""); }

    private TextView trail(String s) {
        TextView t = Ui.text(c, s, 13, Ui.MUTED, Ui.MEDIUM);
        t.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_chevron, 0);
        t.setCompoundDrawablePadding(dp(2));
        t.setCompoundDrawableTintList(ColorStateList.valueOf(Ui.FAINT));
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    // ------------------------------------------------------------------ bind

    public void bind(State s) {
        binding = true;
        int col = s.tierColor;

        // status chip
        String st; int stColor;
        if (!s.ready) { st = "● Setup needed"; stColor = Ui.WARN; }
        else if (s.enabled) { st = "● Active"; stColor = Ui.GOOD; }
        else { st = "● Paused"; stColor = Ui.FAINT; }
        statusChip.setText(st);
        statusChip.setTextColor(Ui.lighten(stColor, 0.2f));
        statusChip.setBackground(Ui.round(c, Ui.alpha(stColor, 0.16f), 20));

        // ring
        if (s.hasData) {
            ringTime.setText(fmt(s.totalMs));
            boolean zero = s.goalMs <= 0;
            ringSub.setText(zero ? "Goal: zero" : "of " + fmt(s.goalMs) + " goal");
            ring.setColor(Ui.lighten(col, 0.15f));
            // With a zero goal the ring fills over 3 hours instead.
            ring.setProgress(zero ? s.totalMs / (180f * 60_000f) : (float) s.totalMs / s.goalMs);
            levelChip.setText("Level " + (s.tier + 1) + " · " + (zero ? ZERO_LEVEL_NAMES : LEVEL_NAMES)[s.tier]);
            levelChip.setTextColor(Ui.lighten(col, 0.45f));
            levelChip.setBackground(Ui.round(c, Ui.alpha(col, 0.25f), 20));
            levelChip.setVisibility(View.VISIBLE);
            long diff = s.goalMs - s.totalMs;
            if (zero) levelLine.setText(s.totalMs < 60_000L ? "Perfect so far. Keep it at zero."
                    : "Every minute counts against you");
            else levelLine.setText(diff > 0 ? fmt(diff) + " left before you hit your goal"
                    : fmt(-diff) + " over your goal today");
        } else {
            ringTime.setText("—");
            ringSub.setText("Allow usage access to start");
            ring.setColor(Ui.FAINT);
            ring.setProgress(0);
            levelChip.setVisibility(View.GONE);
            levelLine.setText("Finish setup so I can start judging you.");
        }

        // pill
        pill.setText(s.pillText);
        ((GradientDrawable) pill.getBackground()).setColor(s.hasData ? col : Ui.ACCENT);

        // stats
        unlocksVal.setText(s.hasData ? String.valueOf(s.unlocks) : "—");
        streakVal.setText(s.hasData ? String.valueOf(s.streak) : "—");
        if (s.hasData && s.topApp != null) {
            topVal.setText(s.topApp);
            // Long app names get a smaller size so they fit the tile.
            int len = s.topApp.length();
            topVal.setTextSize(len <= 6 ? 20 : len <= 9 ? 16 : 14);
            topSub.setText("Top · " + fmt(s.topAppMs));
        } else {
            topVal.setText("—");
            topVal.setTextSize(20);
            topSub.setText("Top app");
        }

        // style
        langSeg.select(s.lang);
        rotateSeg.select(s.rotate);
        for (int i = 0; i < 4; i++) {
            boolean sel = i == s.tone;
            toneCards[i].setBackground(Ui.ripple(c, sel
                    ? Ui.outlined(c, Ui.alpha(Ui.ACCENT, 0.14f), Ui.ACCENT, 1.5f, 16)
                    : Ui.outlined(c, Ui.SURFACE2, Ui.SURFACE2, 1, 16), 16));
        }

        // goal
        goalVal.setText(s.goalMs <= 0 ? "Zero" : fmt(s.goalMs));
        goalSub.setText(s.goalMs <= 0 ? "Hard mode: every minute gets roasted" : "Roasts get harsher as you pass it");
        goalBar.setProgress((int) (s.goalMs / 60_000L / 15));

        // settings
        onlyOverSwitch.setChecked(s.onlyOver);
        allowTrail.setText(s.allowCount + " apps");
        bgTrail.setText(s.protectedBg ? "On" : "Turn on");
        bgTrail.setTextColor(s.protectedBg ? Ui.GOOD : Ui.WARN);
        permTrail.setText(s.allPermissions ? "All set" : "Review");
        permTrail.setTextColor(s.allPermissions ? Ui.GOOD : Ui.WARN);

        // button
        if (!s.ready) {
            cta.setText("Finish setup");
            cta.setTextColor(0xFFFFFFFF);
            cta.setBackground(Ui.ripple(c, Ui.gradient(c, Ui.ACCENT, Ui.ACCENT2, 18), 18));
        } else if (s.enabled) {
            cta.setText("Pause the guilt");
            cta.setTextColor(Ui.TEXT);
            cta.setBackground(Ui.ripple(c, Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 18), 18));
        } else {
            cta.setText("Start the guilt  🔥");
            cta.setTextColor(0xFFFFFFFF);
            cta.setBackground(Ui.ripple(c, Ui.gradient(c, Ui.ACCENT, Ui.ACCENT2, 18), 18));
        }
        footer.setText("Version " + s.version + "\nNo internet. Everything stays on your phone.");
        binding = false;
    }

    public static String fmt(long ms) {
        long mins = Math.max(0, ms) / 60_000L;
        long h = mins / 60, m = mins % 60;
        if (h == 0) return m + "m";
        if (m == 0) return h + "h";
        return h + "h " + m + "m";
    }
}
