package com.guilttrip.app.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.guilttrip.app.R;

import java.util.ArrayList;
import java.util.List;

/** The dinner challenge: host or join, the lobby with its QR code, the game, and the result. */
public class DinnerScreen {

    public static final String[] STAKES = {"Pays the bill", "Buys chai for everyone", "Buys dessert", "Does the dishes"};
    public static final String[] LENGTHS = {"30 min", "1 hour", "1.5 h", "2 hours"};

    /** "needs_friends", "needs_pill", "start", "lobby", "live", "ended" */
    public static class State {
        public String mode = "start";
        public String busy, message;
        public boolean messageBad;
        // start
        public int stake, length = 1;
        // lobby / live / ended
        public String code = "", stakeText = "", hostNick = "";
        public boolean amHost;
        public Bitmap qr;
        public String headline = "", subline = "";   // live: "Phones down" / "Ends at 9:40 pm"
        public String banner;                         // ended: "Ravi pays: the bill"
        public String roast;
        public List<String[]> players = new ArrayList<>(); // {name, status, icon}
    }

    public interface Actions {
        void onBack();
        void onOpenFriends();
        void onOpenApp();
        void onStake(int i);
        void onLength(int i);
        void onCreate(String customStake);
        void onJoin(String code);
        void onScan();
        void onStart();
        void onLeave();
        void onEnd();
        void onShare();
        void onDone();
    }

    private final Context c;
    private final Actions a;
    private final LinearLayout body;
    private final LinearLayout root;
    private final EditText stakeInput, codeInput;

    public DinnerScreen(Context c, Actions a) {
        this.c = c;
        this.a = a;
        root = Ui.column(c);
        root.setBackgroundColor(Ui.BG);
        LinearLayout bar = Ui.row(c);
        bar.setPadding(dp(12), dp(14), dp(20), dp(8));
        FrameLayout back = new FrameLayout(c);
        back.setBackground(Ui.ripple(c, Ui.round(c, 0x00000000, 22), 22));
        back.addView(Ui.icon(c, R.drawable.ic_back, Ui.TEXT, 24), new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        back.setOnClickListener(v -> a.onBack());
        bar.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView title = Ui.text(c, "Dinner challenge", 20, Ui.TEXT, Ui.BOLD);
        title.setPadding(dp(6), 0, 0, 0);
        bar.addView(title, Ui.weight(1));
        root.addView(bar);
        ScrollView sc = new ScrollView(c);
        sc.setFillViewport(true);
        sc.setVerticalScrollBarEnabled(false);
        body = Ui.column(c);
        body.setPadding(dp(20), dp(8), dp(20), dp(32));
        sc.addView(body);
        root.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        stakeInput = input("Or your own, like \"Buys biryani\"", 60, false);
        codeInput = input("Code, like ABC 23X", 12, true);
    }

    public View view() { return root; }
    public void clearCode() { codeInput.setText(""); }

    private int dp(float v) { return Ui.dp(c, v); }

    private EditText input(String hint, int max, boolean caps) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(Ui.FAINT);
        e.setTextColor(Ui.TEXT);
        e.setTextSize(16);
        e.setSingleLine(true);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        e.setInputType(caps ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setBackground(Ui.outlined(c, Ui.SURFACE2, Ui.STROKE, 1, 16));
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        return e;
    }

    private static void detach(View v) {
        if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
    }

    public void bind(State s) {
        body.removeAllViews();
        detach(stakeInput);
        detach(codeInput);
        switch (s.mode) {
            case "needs_friends": needs("Turn on Friends first", "The dinner challenge uses your Friends nickname. It takes 10 seconds.",
                    "Set up Friends", v -> a.onOpenFriends()); break;
            case "needs_pill": needs("Turn on Guilt Trip first", "The challenge watches for unlocks through the pill, so it has to be running.",
                    "Open Guilt Trip", v -> a.onOpenApp()); break;
            case "lobby": lobby(s); break;
            case "live": live(s); break;
            case "ended": ended(s); break;
            default: start(s); break;
        }
    }

    private void needs(String t, String sub, String btn, View.OnClickListener go) {
        LinearLayout card = Ui.card(c);
        card.addView(Ui.iconTile(c, R.drawable.ic_timer, 0xFF4DD0E1, 44));
        TextView h = Ui.text(c, t, 17, Ui.TEXT, Ui.BOLD);
        h.setPadding(0, dp(14), 0, dp(6));
        card.addView(h);
        card.addView(Ui.body(c, sub));
        TextView b = Ui.primaryButton(c, btn);
        b.setOnClickListener(go);
        card.addView(b, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
        ((LinearLayout.LayoutParams) b.getLayoutParams()).topMargin = dp(18);
        body.addView(card, Ui.matchWrap(c, 8, 0));
    }

    private void start(State s) {
        LinearLayout hero = Ui.column(c);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(8), dp(4), dp(8), dp(4));
        TextView big = Ui.text(c, "🍽️📵", 44, Ui.TEXT, Ui.REGULAR);
        big.setGravity(Gravity.CENTER);
        hero.addView(big);
        TextView h = Ui.text(c, "Phones down. First to touch it pays.", 20, Ui.TEXT, Ui.BLACK);
        h.setGravity(Gravity.CENTER);
        h.setPadding(0, dp(12), 0, dp(6));
        hero.addView(h);
        TextView sub = Ui.body(c, "Everyone at the table scans your QR code. You tap Start, phones go face down, "
                + "and the first person to unlock theirs loses. Answering a call doesn't count.");
        sub.setGravity(Gravity.CENTER);
        hero.addView(sub);
        body.addView(hero, Ui.matchWrap(c, 0, 22));

        body.addView(Ui.sectionTitle(c, "Host one"), Ui.matchWrap(c, 0, 10));
        LinearLayout host = Ui.card(c);
        host.addView(Ui.text(c, "The loser…", 13, Ui.MUTED, Ui.MEDIUM));
        LinearLayout chips = Ui.column(c);
        for (int row = 0; row < 2; row++) {
            LinearLayout r = Ui.row(c);
            for (int k = 0; k < 2; k++) {
                int i = row * 2 + k;
                TextView chip = Ui.text(c, STAKES[i], 13, i == s.stake ? 0xFFFFFFFF : Ui.TEXT, Ui.MEDIUM);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(dp(8), dp(10), dp(8), dp(10));
                chip.setBackground(Ui.ripple(c, i == s.stake ? Ui.gradient(c, Ui.ACCENT, Ui.ACCENT2, 14)
                        : Ui.outlined(c, Ui.SURFACE2, Ui.STROKE, 1, 14), 14));
                chip.setOnClickListener(v -> a.onStake(i));
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
                if (k == 1) l.leftMargin = dp(8);
                r.addView(chip, l);
            }
            chips.addView(r, Ui.matchWrap(c, row == 0 ? 10 : 8, 0));
        }
        host.addView(chips);
        host.addView(stakeInput, Ui.matchWrap(c, 10, 0));
        host.addView(Ui.text(c, "How long?", 13, Ui.MUTED, Ui.MEDIUM), Ui.matchWrap(c, 16, 10));
        Segmented len = new Segmented(c, LENGTHS, i -> a.onLength(i));
        len.select(s.length);
        host.addView(len.view());
        if (s.busy != null) {
            host.addView(busy(s.busy), lp(52, 16));
        } else {
            TextView go = Ui.primaryButton(c, "Create the table");
            go.setOnClickListener(v -> a.onCreate(stakeInput.getText().toString()));
            host.addView(go, lp(52, 16));
        }
        body.addView(host, Ui.matchWrap(c, 0, 14));
        message(s);

        body.addView(Ui.sectionTitle(c, "Or join one"), Ui.matchWrap(c, 8, 10));
        LinearLayout join = Ui.card(c);
        TextView scan = Ui.primaryButton(c, "Scan the host's QR code");
        scan.setOnClickListener(v -> a.onScan());
        join.addView(scan, lp(52, 0));
        LinearLayout r = Ui.row(c);
        r.addView(codeInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView j = Ui.secondaryButton(c, "Join");
        j.setOnClickListener(v -> a.onJoin(codeInput.getText().toString()));
        LinearLayout.LayoutParams jl = new LinearLayout.LayoutParams(dp(88), dp(52));
        jl.leftMargin = dp(10);
        r.addView(j, jl);
        join.addView(r, Ui.matchWrap(c, 12, 0));
        body.addView(join, Ui.matchWrap(c, 0, 0));
    }

    private void lobby(State s) {
        LinearLayout card = Ui.column(c);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(Ui.gradient(c, Ui.alpha(Ui.ACCENT, 0.18f), Ui.alpha(Ui.ACCENT2, 0.10f), 22));
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        if (s.qr != null) {
            ImageView q = new ImageView(c);
            q.setImageBitmap(s.qr);
            q.setBackground(Ui.round(c, 0xFFFFFFFF, 18));
            q.setPadding(dp(12), dp(12), dp(12), dp(12));
            card.addView(q, new LinearLayout.LayoutParams(dp(220), dp(220)));
        }
        TextView code = Ui.text(c, s.code, 30, Ui.TEXT, Ui.BLACK);
        code.setGravity(Gravity.CENTER);
        code.setLetterSpacing(0.1f);
        code.setPadding(0, dp(14), 0, dp(4));
        card.addView(code);
        TextView st = Ui.text(c, "Loser " + s.stakeText.toLowerCase() + " · " + s.subline, 13, Ui.MUTED, Ui.REGULAR);
        st.setGravity(Gravity.CENTER);
        card.addView(st);
        body.addView(card, Ui.matchWrap(c, 4, 18));

        body.addView(Ui.sectionTitle(c, "At the table · " + s.players.size()), Ui.matchWrap(c, 0, 10));
        body.addView(playerList(s), Ui.matchWrap(c, 0, 16));
        message(s);
        if (s.busy != null) {
            body.addView(busy(s.busy), lp(56, 0));
        } else if (s.amHost) {
            TextView go = Ui.primaryButton(c, s.players.size() < 2 ? "Waiting for players…" : "Start: phones down in 15 s");
            go.setAlpha(s.players.size() < 2 ? 0.5f : 1f);
            go.setOnClickListener(v -> a.onStart());
            body.addView(go, lp(56, 0));
        } else {
            TextView w = Ui.text(c, "Waiting for " + s.hostNick + " to start…", 15, Ui.MUTED, Ui.MEDIUM);
            w.setGravity(Gravity.CENTER);
            body.addView(w, Ui.matchWrap(c, 6, 6));
        }
        TextView leave = Ui.text(c, s.amHost ? "Cancel the challenge" : "Leave", 14, Ui.lighten(Ui.ACCENT, 0.2f), Ui.MEDIUM);
        leave.setGravity(Gravity.CENTER);
        leave.setPadding(0, dp(14), 0, dp(8));
        leave.setOnClickListener(v -> a.onLeave());
        body.addView(leave, Ui.matchWrap(c, 0, 0));
    }

    private void live(State s) {
        LinearLayout card = Ui.column(c);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(Ui.gradient(c, Ui.alpha(0xFF4DD0E1, 0.18f), Ui.alpha(0xFF4DD0E1, 0.06f), 22));
        card.setPadding(dp(20), dp(24), dp(20), dp(24));
        TextView h = Ui.text(c, s.headline, 24, Ui.TEXT, Ui.BLACK);
        h.setGravity(Gravity.CENTER);
        card.addView(h);
        TextView sub = Ui.text(c, s.subline, 14, Ui.MUTED, Ui.REGULAR);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(8), 0, 0);
        card.addView(sub);
        body.addView(card, Ui.matchWrap(c, 4, 18));
        if (s.roast != null && !s.roast.isEmpty()) {
            TextView r = Ui.text(c, s.roast, 15, Ui.lighten(Ui.ACCENT, 0.3f), Ui.MEDIUM);
            r.setLineSpacing(0, 1.25f);
            body.addView(r, Ui.matchWrap(c, 0, 16));
        }
        body.addView(Ui.sectionTitle(c, "At the table"), Ui.matchWrap(c, 0, 10));
        body.addView(playerList(s), Ui.matchWrap(c, 0, 16));
        message(s);
        TextView end = Ui.secondaryButton(c, "The bill's here: end it");
        end.setOnClickListener(v -> a.onEnd());
        body.addView(end, lp(52, 0));
    }

    private void ended(State s) {
        if (s.banner != null) {
            LinearLayout b = Ui.column(c);
            b.setGravity(Gravity.CENTER_HORIZONTAL);
            b.setBackground(Ui.gradient(c, Ui.ACCENT, Ui.ACCENT2, 22));
            b.setPadding(dp(20), dp(22), dp(20), dp(22));
            TextView t = Ui.text(c, s.banner, 22, 0xFFFFFFFF, Ui.BLACK);
            t.setGravity(Gravity.CENTER);
            b.addView(t);
            if (s.roast != null && !s.roast.isEmpty()) {
                TextView r = Ui.text(c, s.roast, 14, 0xF0FFFFFF, Ui.MEDIUM);
                r.setGravity(Gravity.CENTER);
                r.setLineSpacing(0, 1.2f);
                r.setPadding(0, dp(10), 0, 0);
                b.addView(r);
            }
            body.addView(b, Ui.matchWrap(c, 4, 18));
        }
        body.addView(Ui.sectionTitle(c, "Results"), Ui.matchWrap(c, 0, 10));
        body.addView(playerList(s), Ui.matchWrap(c, 0, 18));
        TextView share = Ui.primaryButton(c, "Share the results");
        share.setOnClickListener(v -> a.onShare());
        body.addView(share, lp(54, 0));
        TextView done = Ui.secondaryButton(c, "Done");
        done.setOnClickListener(v -> a.onDone());
        body.addView(done, lp(54, 10));
    }

    private View playerList(State s) {
        LinearLayout list = Ui.column(c);
        list.setBackground(Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 22));
        for (int i = 0; i < s.players.size(); i++) {
            String[] p = s.players.get(i);
            if (i > 0) list.addView(Ui.divider(c, 16));
            LinearLayout r = Ui.row(c);
            r.setPadding(dp(16), dp(12), dp(16), dp(12));
            TextView ic = Ui.text(c, p[2], 18, Ui.TEXT, Ui.REGULAR);
            ic.setGravity(Gravity.CENTER);
            r.addView(ic, new LinearLayout.LayoutParams(dp(30), ViewGroup.LayoutParams.WRAP_CONTENT));
            r.addView(Ui.oneLine(Ui.text(c, p[0], 15, Ui.TEXT, Ui.MEDIUM)), Ui.weight(1));
            r.addView(Ui.text(c, p[1], 13, Ui.MUTED, Ui.REGULAR));
            list.addView(r);
        }
        return list;
    }

    private void message(State s) {
        if (s.message == null || s.message.isEmpty()) return;
        TextView m = Ui.text(c, s.message, 13, s.messageBad ? Ui.lighten(Ui.ACCENT, 0.25f) : Ui.lighten(Ui.GOOD, 0.3f), Ui.MEDIUM);
        m.setLineSpacing(0, 1.2f);
        m.setPadding(dp(4), 0, dp(4), 0);
        body.addView(m, Ui.matchWrap(c, 0, 14));
    }

    private TextView busy(String text) {
        TextView b = Ui.text(c, text, 15, Ui.MUTED, Ui.MEDIUM);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 18));
        return b;
    }

    private LinearLayout.LayoutParams lp(int h, int top) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(h));
        l.topMargin = dp(top);
        return l;
    }
}
