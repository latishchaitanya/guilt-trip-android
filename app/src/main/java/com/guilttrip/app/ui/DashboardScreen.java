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
        // v0.4
        public String challenge = "none";    // none / armed / running
        public int challengeLen = 1;          // index into CHALLENGE
        public int wins, losses;
        public String lastResult;             // e.g. "Last time: lasted 12m of 30m"
        public int limitCount;
        public boolean gate = true, vibrate = true, pulse = true;
        // v0.5
        public long[] hours;
        public String peak;                  // "Worst hour: 10 pm" or null
        public long coachTarget = -1, coachAvg;
        public int achCount;
        public boolean bedtimeOn, quietOn, speak;
        public String bedtimeText = "", quietText = "";
        // v0.7
        public boolean friendsOn;
        public int friendCount;
        public String friendCode = "";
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
        // v0.4
        void onShare();
        void onChallengeLength(int i);
        void onChallengeStart();
        void onChallengeCancel();
        void onAppLimits();
        void onGate(boolean on);
        void onVibrate(boolean on);
        void onPulse(boolean on);
        // v0.5
        void onCoachAccept();
        void onCoachDismiss();
        void onAchievements();
        void onBedtime(boolean on);
        void onEditBedtime();
        void onQuiet(boolean on);
        void onEditQuiet();
        void onSpeak(boolean on);
        void onSay();
        void onReportProblem();
        void onSuggestRoast();
        // v0.7
        void onFriends();
    }

    public static final String[] CHALLENGE = {"15 min", "30 min", "1 hour"};

    public static final String[] LANGS = {"English", "Tenglish", "Hinglish"};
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
    private Switch onlyOverSwitch, gateSwitch, vibrateSwitch, pulseSwitch;
    private Segmented challengeSeg;
    private TextView challengeBtn, challengeStatus, challengeRecord, limitsTrail;
    private LinearLayout coachCard;
    private TextView coachText, peakText, achTrail, bedSub, quietSub;
    private TextView friendsSub, friendsTrail;
    private BarsView bars;
    private Switch bedSwitch, quietSwitch, speakSwitch;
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

        // Goal coach (only shown when it has a suggestion)
        coachCard = Ui.card(c);
        coachCard.setBackground(Ui.outlined(c, Ui.alpha(Ui.GOOD, 0.08f), Ui.alpha(Ui.GOOD, 0.4f), 1, 22));
        LinearLayout ch1 = Ui.row(c);
        ch1.setGravity(Gravity.TOP);
        ch1.addView(Ui.iconTile(c, R.drawable.ic_target, Ui.GOOD, 40));
        coachText = Ui.text(c, "", 14, Ui.TEXT, Ui.MEDIUM);
        coachText.setLineSpacing(0, 1.2f);
        coachText.setPadding(dp(14), 0, 0, 0);
        ch1.addView(coachText, Ui.weight(1));
        coachCard.addView(ch1);
        LinearLayout ch2 = Ui.row(c);
        ch2.setGravity(Gravity.END);
        TextView later = Ui.text(c, "Not now", 14, Ui.MUTED, Ui.MEDIUM);
        later.setPadding(dp(16), dp(10), dp(16), dp(10));
        later.setOnClickListener(v -> a.onCoachDismiss());
        ch2.addView(later);
        TextView setIt = Ui.text(c, "Set it", 14, 0xFFFFFFFF, Ui.MEDIUM);
        setIt.setPadding(dp(20), dp(10), dp(20), dp(10));
        setIt.setBackground(Ui.ripple(c, Ui.round(c, Ui.GOOD, 16), 16));
        setIt.setOnClickListener(v -> a.onCoachAccept());
        ch2.addView(setIt);
        coachCard.addView(ch2, Ui.matchWrap(c, 12, 0));
        col.addView(coachCard, Ui.matchWrap(c, 0, 14));

        // Pill preview
        LinearLayout pillCard = Ui.card(c);
        LinearLayout pillHead = Ui.row(c);
        pillHead.addView(Ui.text(c, "On your screen now", 14, Ui.TEXT, Ui.MEDIUM), Ui.weight(1));
        ImageView say = Ui.icon(c, R.drawable.ic_volume, Ui.MUTED, 20);
        say.setOnClickListener(v -> a.onSay());
        LinearLayout.LayoutParams sayL = new LinearLayout.LayoutParams(dp(20), dp(20));
        sayL.rightMargin = dp(16);
        pillHead.addView(say, sayL);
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
        TextView share = Ui.text(c, "Share my roast", 14, 0xFFFFFFFF, Ui.MEDIUM);
        share.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_share, 0, 0, 0);
        share.setCompoundDrawablePadding(dp(8));
        share.setCompoundDrawableTintList(ColorStateList.valueOf(0xFFFFFFFF));
        share.setGravity(Gravity.CENTER);
        share.setPadding(dp(18), dp(10), dp(18), dp(10));
        share.setBackground(Ui.ripple(c, Ui.gradient(c, Ui.ACCENT, Ui.ACCENT2, 20), 20));
        share.setOnClickListener(v -> a.onShare());
        LinearLayout.LayoutParams shl = Ui.wrap();
        shl.gravity = Gravity.CENTER_HORIZONTAL;
        shl.topMargin = dp(14);
        pillCard.addView(share, shl);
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
        col.addView(stats, Ui.matchWrap(c, 0, 14));

        // Today by hour
        LinearLayout hourCard = Ui.card(c);
        LinearLayout hh = Ui.row(c);
        hh.addView(Ui.text(c, "Today by hour", 14, Ui.TEXT, Ui.MEDIUM), Ui.weight(1));
        peakText = Ui.text(c, "", 12, Ui.lighten(Ui.ACCENT, 0.2f), Ui.MEDIUM);
        hh.addView(peakText);
        hourCard.addView(hh);
        bars = new BarsView(c);
        hourCard.addView(bars, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(90)));
        ((LinearLayout.LayoutParams) bars.getLayoutParams()).topMargin = dp(14);
        col.addView(hourCard, Ui.matchWrap(c, 0, 26));

        // Friends (v0.7)
        col.addView(Ui.sectionTitle(c, "Friends"), Ui.matchWrap(c, 0, 10));
        LinearLayout fr = Ui.column(c);
        fr.setBackground(Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 22));
        friendsTrail = trail();
        View frRow = settingRow(R.drawable.ic_users, Ui.ACCENT, "Roast each other",
                "", friendsTrail, v -> a.onFriends());
        friendsSub = (TextView) ((LinearLayout) ((LinearLayout) frRow).getChildAt(1)).getChildAt(1);
        fr.addView(frRow);
        col.addView(fr, Ui.matchWrap(c, 0, 26));

        // Phone-down challenge
        col.addView(Ui.sectionTitle(c, "Phone-down challenge"), Ui.matchWrap(c, 0, 10));
        LinearLayout ch = Ui.card(c);
        LinearLayout chHead = Ui.row(c);
        chHead.setGravity(Gravity.TOP);
        chHead.addView(Ui.iconTile(c, R.drawable.ic_timer, 0xFF4DD0E1, 40));
        LinearLayout chText = Ui.column(c);
        chText.setPadding(dp(14), 0, 0, 0);
        chText.addView(Ui.text(c, "Put it down. Don't touch it.", 15, Ui.TEXT, Ui.MEDIUM));
        TextView chSub = Ui.text(c, "Starts when you lock your phone. Unlock early and you get roasted.", 12, Ui.MUTED, Ui.REGULAR);
        chSub.setLineSpacing(0, 1.2f);
        chSub.setPadding(0, dp(4), 0, 0);
        chText.addView(chSub);
        chHead.addView(chText, Ui.weight(1));
        ch.addView(chHead);
        challengeSeg = new Segmented(c, CHALLENGE, i -> { if (!binding) a.onChallengeLength(i); });
        ch.addView(challengeSeg.view(), Ui.matchWrap(c, 16, 12));
        challengeStatus = Ui.text(c, "", 13, Ui.lighten(0xFF4DD0E1, 0.3f), Ui.MEDIUM);
        challengeStatus.setGravity(Gravity.CENTER);
        ch.addView(challengeStatus, Ui.matchWrap(c, 0, 10));
        challengeBtn = Ui.primaryButton(c, "");
        ch.addView(challengeBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));
        challengeRecord = Ui.text(c, "", 12, Ui.FAINT, Ui.REGULAR);
        challengeRecord.setGravity(Gravity.CENTER);
        ch.addView(challengeRecord, Ui.matchWrap(c, 12, 0));
        col.addView(ch, Ui.matchWrap(c, 0, 26));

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
        onlyOverSwitch = toggle(on -> a.onOnlyOver(on));
        gateSwitch = toggle(on -> a.onGate(on));
        vibrateSwitch = toggle(on -> a.onVibrate(on));
        pulseSwitch = toggle(on -> a.onPulse(on));
        bedSwitch = toggle(on -> a.onBedtime(on));
        quietSwitch = toggle(on -> a.onQuiet(on));
        speakSwitch = toggle(on -> a.onSpeak(on));
        list.addView(settingRow(R.drawable.ic_eye_off, 0xFF90A4AE, "Only when over goal",
                "Keep the pill hidden until you've earned it", onlyOverSwitch, v -> onlyOverSwitch.toggle()));
        list.addView(Ui.divider(c, 72));
        achTrail = trail();
        list.addView(settingRow(R.drawable.ic_trophy, Ui.WARN, "Achievements",
                "12 badges to earn", achTrail, v -> a.onAchievements()));
        list.addView(Ui.divider(c, 72));
        View bedRow = settingRow(R.drawable.ic_moon, 0xFF9575CD, "Bedtime mode",
                "", bedSwitch, v -> a.onEditBedtime());
        bedSub = (TextView) ((LinearLayout) ((LinearLayout) bedRow).getChildAt(1)).getChildAt(1);
        list.addView(bedRow);
        list.addView(Ui.divider(c, 72));
        View quietRow = settingRow(R.drawable.ic_eye_off, 0xFF4DB6AC, "Quiet hours",
                "", quietSwitch, v -> a.onEditQuiet());
        quietSub = (TextView) ((LinearLayout) ((LinearLayout) quietRow).getChildAt(1)).getChildAt(1);
        list.addView(quietRow);
        list.addView(Ui.divider(c, 72));
        list.addView(settingRow(R.drawable.ic_volume, 0xFF64B5F6, "Say roasts out loud",
                "At your goal, doomscrolls and challenges", speakSwitch, v -> speakSwitch.toggle()));
        list.addView(Ui.divider(c, 72));
        limitsTrail = trail();
        list.addView(settingRow(R.drawable.ic_timer, Ui.ACCENT2, "App limits",
                "A daily allowance per app", limitsTrail, v -> a.onAppLimits()));
        list.addView(Ui.divider(c, 72));
        list.addView(settingRow(R.drawable.ic_hand, Ui.ACCENT, "\"Are you sure?\" screen",
                "Before Instagram, YouTube & co. once you're over", gateSwitch, v -> gateSwitch.toggle()));
        list.addView(Ui.divider(c, 72));
        list.addView(settingRow(R.drawable.ic_vibrate, 0xFF64B5F6, "Vibrate when I cross my goal",
                "A buzz at your goal, a longer one at double", vibrateSwitch, v -> vibrateSwitch.toggle()));
        list.addView(Ui.divider(c, 72));
        list.addView(settingRow(R.drawable.ic_pulse, 0xFFBA68C8, "Pulse when way over",
                "The pill blinks when a harsh roast lands", pulseSwitch, v -> pulseSwitch.toggle()));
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

        // Feedback
        LinearLayout fb = Ui.column(c);
        fb.setBackground(Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 22));
        fb.addView(settingRow(R.drawable.ic_bug, Ui.ACCENT, "Report a problem",
                "Opens GitHub with your phone details filled in", trail(), v -> a.onReportProblem()));
        fb.addView(Ui.divider(c, 72));
        fb.addView(settingRow(R.drawable.ic_sparkle, Ui.ACCENT2, "Suggest a roast",
                "Any language. The best ones ship in the next version", trail(), v -> a.onSuggestRoast()));
        col.addView(fb, Ui.matchWrap(c, 0, 26));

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

    private interface OnToggle { void on(boolean on); }

    private Switch toggle(OnToggle t) {
        Switch sw = new Switch(c);
        sw.setThumbTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}}, new int[]{0xFFFFFFFF, 0xFFB0B0BA}));
        sw.setTrackTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}}, new int[]{Ui.ACCENT, Ui.STROKE}));
        sw.setOnCheckedChangeListener((b, on) -> { if (!binding) t.on(on); });
        return sw;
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

        // challenge
        challengeSeg.select(s.challengeLen);
        if ("armed".equals(s.challenge)) {
            challengeStatus.setText("Armed. Lock your phone to start the clock ⏳");
            challengeStatus.setVisibility(View.VISIBLE);
            challengeBtn.setText("Cancel challenge");
            challengeBtn.setTextColor(Ui.TEXT);
            challengeBtn.setBackground(Ui.ripple(c, Ui.outlined(c, Ui.SURFACE2, Ui.STROKE, 1, 16), 16));
            challengeBtn.setOnClickListener(v -> a.onChallengeCancel());
        } else {
            challengeStatus.setVisibility(View.GONE);
            boolean can = s.ready && s.enabled;
            challengeBtn.setText(can ? "Start " + CHALLENGE[s.challengeLen] + " challenge" : "Start the guilt first");
            challengeBtn.setTextColor(can ? 0xFFFFFFFF : Ui.MUTED);
            challengeBtn.setBackground(can ? Ui.ripple(c, Ui.gradient(c, 0xFF26A69A, 0xFF4DD0E1, 16), 16)
                    : Ui.round(c, Ui.SURFACE2, 16));
            challengeBtn.setOnClickListener(can ? v -> a.onChallengeStart() : null);
        }
        String rec = "Won " + s.wins + " · Lost " + s.losses;
        challengeRecord.setText(s.lastResult == null ? rec : rec + "\n" + s.lastResult);

        // settings
        onlyOverSwitch.setChecked(s.onlyOver);
        gateSwitch.setChecked(s.gate);
        vibrateSwitch.setChecked(s.vibrate);
        pulseSwitch.setChecked(s.pulse);
        limitsTrail.setText(s.limitCount == 0 ? "None" : s.limitCount + (s.limitCount == 1 ? " app" : " apps"));
        // v0.5
        if (s.coachTarget > 0) {
            coachCard.setVisibility(View.VISIBLE);
            coachText.setText("Goal coach: you've averaged " + fmt(s.coachAvg) + " a day this week. Try a goal of "
                    + fmt(s.coachTarget) + "?");
        } else {
            coachCard.setVisibility(View.GONE);
        }
        bars.setHours(s.hours, -1);
        if (s.hours != null) {
            int pk = -1; long mx = 0;
            for (int i = 0; i < 24; i++) if (s.hours[i] > mx) { mx = s.hours[i]; pk = i; }
            bars.setHours(s.hours, pk);
        }
        peakText.setText(s.peak == null ? "" : s.peak);
        achTrail.setText(s.achCount + " / 12");
        if (s.friendsOn) {
            friendsSub.setText(s.friendCount == 0 ? "No friends yet · your code " + s.friendCode
                    : (s.friendCount == 1 ? "1 friend" : s.friendCount + " friends") + " · code " + s.friendCode);
            friendsTrail.setText("On");
        } else {
            friendsSub.setText("Add friends with a code · off until you turn it on");
            friendsTrail.setText("Off");
        }
        bedSwitch.setChecked(s.bedtimeOn);
        bedSub.setText(s.bedtimeText);
        quietSwitch.setChecked(s.quietOn);
        quietSub.setText(s.quietText);
        speakSwitch.setChecked(s.speak);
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

    public static String levelName(int tier, boolean zeroGoal) {
        return (zeroGoal ? ZERO_LEVEL_NAMES : LEVEL_NAMES)[Math.max(0, Math.min(4, tier))];
    }

    public static String fmt(long ms) {
        long mins = Math.max(0, ms) / 60_000L;
        long h = mins / 60, m = mins % 60;
        if (h == 0) return m + "m";
        if (m == 0) return h + "h";
        return h + "h " + m + "m";
    }
}
