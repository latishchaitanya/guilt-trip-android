package com.guilttrip.app.ui;

import android.content.Context;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.guilttrip.app.R;

import java.util.ArrayList;
import java.util.List;

/** Friends: turn it on with a nickname, share your code, add friends by theirs. */
public class FriendsScreen {

    /** Everything the screen shows. */
    public static class State {
        public boolean available = true;   // false: this build has no online features
        public boolean on;                 // Friends turned on
        public String busy;                // non-null: show this instead of buttons ("Adding…")
        public String nick = "";
        public String code = "";           // pretty form, "ABC 23X"
        public boolean loading;            // friends list still loading
        public List<String> names = new ArrayList<>();
        public List<String> since = new ArrayList<>();
        public String message;             // last result, e.g. "Added Ravi 🎉"
        public boolean messageBad;
        public String emptyRoast = "";     // shown when there are no friends yet
        // v0.7b: leaderboard
        public int boardMode;              // 0 today, 1 this week
        public boolean boardLoading = true;
        public List<Row> board = new ArrayList<>();
        public String boardRoast;
        // v0.7c: alerts
        public boolean shareGoal = true, friendAlerts = true;
        // v0.7d
        public String dinnerLine;          // e.g. "You're in a dinner challenge · tap to open", or null
    }

    /** One leaderboard line. */
    public static class Row {
        public int rank;                   // 1, 2, 3…, or 0 for "no data yet"
        public String name, value, sub;
        public boolean me;
        public int color;
        public Row(int rank, String name, boolean me, String value, String sub, int color) {
            this.rank = rank; this.name = name; this.me = me; this.value = value; this.sub = sub; this.color = color;
        }
    }

    public interface Actions {
        void onBack();
        void onTurnOn(String nick);
        void onShareCode();
        void onNewCode();
        void onAdd(String code);
        void onRemove(int index);
        void onEditNick();
        void onPrivacy();
        void onDelete();
        // v0.7b-d
        void onBoardMode(int mode);
        void onNudge(int index);
        void onShareGoal(boolean on);
        void onFriendAlerts(boolean on);
        void onDinner();
    }

    private static final int[] AVATAR = {0xFFFF7043, 0xFF42A5F5, 0xFF66BB6A, 0xFFAB47BC, 0xFFFFCA28, 0xFF26C6DA, 0xFFEC407A};

    private final Context c;
    private final Actions a;
    private final LinearLayout root;
    private final LinearLayout body;
    private final EditText nickInput, codeInput;

    public FriendsScreen(Context c, Actions a) {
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
        TextView title = Ui.text(c, "Friends", 20, Ui.TEXT, Ui.BOLD);
        title.setPadding(dp(6), 0, 0, 0);
        bar.addView(title, Ui.weight(1));
        root.addView(bar);

        ScrollView scroll = new ScrollView(c);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        body = Ui.column(c);
        body.setPadding(dp(20), dp(8), dp(20), dp(32));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        nickInput = input("Your nickname", 20, false);
        nickInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        codeInput = input("Friend's code", 12, true);
        codeInput.setImeOptions(EditorInfo.IME_ACTION_GO);
        codeInput.setOnEditorActionListener((v, id, e) -> { a.onAdd(codeInput.getText().toString()); return true; });
    }

    public View view() { return root; }

    public String typedCode() { return codeInput.getText().toString(); }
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
        if (caps) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            e.setLetterSpacing(0.12f);
            e.setTypeface(Ui.MEDIUM);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        }
        e.setBackground(Ui.outlined(c, Ui.SURFACE2, Ui.STROKE, 1, 16));
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        return e;
    }

    private static void detach(View v) {
        if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
    }

    // ------------------------------------------------------------------ bind

    public void bind(State s) {
        body.removeAllViews();
        detach(nickInput);
        detach(codeInput);
        if (!s.available) { unavailable(); return; }
        if (!s.on) off(s); else on(s);
    }

    private void unavailable() {
        LinearLayout card = Ui.card(c);
        card.addView(Ui.iconTile(c, R.drawable.ic_users, 0xFF64B5F6, 44));
        TextView t = Ui.text(c, "Friends aren't in this build", 17, Ui.TEXT, Ui.BOLD);
        t.setPadding(0, dp(14), 0, dp(6));
        card.addView(t);
        card.addView(Ui.body(c, "This copy of the app was built without the online part. "
                + "Get the latest APK from the GitHub page to roast your friends."));
        body.addView(card, Ui.matchWrap(c, 8, 0));
    }

    private void off(State s) {
        // Hero
        LinearLayout hero = Ui.column(c);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(8), dp(12), dp(8), dp(8));
        hero.addView(Ui.iconTile(c, R.drawable.ic_users, Ui.ACCENT, 64));
        TextView h = Ui.text(c, "Roast each other", 26, Ui.TEXT, Ui.BLACK);
        h.setGravity(Gravity.CENTER);
        h.setPadding(0, dp(16), 0, dp(8));
        hero.addView(h);
        TextView sub = Ui.body(c, "Add friends with a 6-letter code. See who has the least screen time, "
                + "nudge each other, and play the dinner challenge.");
        sub.setGravity(Gravity.CENTER);
        sub.setTextSize(14);
        hero.addView(sub);
        body.addView(hero, Ui.matchWrap(c, 0, 22));

        // What gets shared
        body.addView(Ui.sectionTitle(c, "What your friends get"), Ui.matchWrap(c, 0, 10));
        LinearLayout card = Ui.card(c);
        card.addView(fact(true, "The nickname you pick below"));
        card.addView(fact(true, "Your daily total, unlocks, roast tier and streak"));
        card.addView(fact(false, "Never which apps you use"));
        card.addView(fact(false, "No email, phone number or contacts"));
        body.addView(card, Ui.matchWrap(c, 0, 22));

        body.addView(Ui.sectionTitle(c, "Your nickname"), Ui.matchWrap(c, 0, 10));
        body.addView(nickInput, Ui.matchWrap(c, 0, 16));
        message(s);
        if (s.busy != null) {
            body.addView(busy(s.busy), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));
        } else {
            TextView go = Ui.primaryButton(c, "Turn on Friends");
            go.setOnClickListener(v -> a.onTurnOn(nickInput.getText().toString()));
            body.addView(go, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));
        }
        TextView fine = Ui.body(c, "Off until you turn it on. Turning it off later deletes everything about you from the server.");
        fine.setGravity(Gravity.CENTER);
        fine.setTextSize(12);
        fine.setPadding(dp(8), dp(14), dp(8), dp(6));
        body.addView(fine);
        TextView privacy = Ui.text(c, "Privacy policy", 13, Ui.lighten(Ui.ACCENT, 0.2f), Ui.MEDIUM);
        privacy.setGravity(Gravity.CENTER);
        privacy.setPadding(0, dp(8), 0, dp(8));
        privacy.setOnClickListener(v -> a.onPrivacy());
        body.addView(privacy, Ui.matchWrap(c, 0, 0));
    }

    private void on(State s) {
        // Your code
        LinearLayout codeCard = Ui.column(c);
        codeCard.setBackground(Ui.gradient(c, Ui.alpha(Ui.ACCENT, 0.22f), Ui.alpha(Ui.ACCENT2, 0.12f), 22));
        codeCard.setPadding(dp(20), dp(18), dp(20), dp(18));
        TextView lbl = Ui.text(c, "YOUR FRIEND CODE", 12, Ui.lighten(Ui.ACCENT, 0.35f), Ui.MEDIUM);
        lbl.setLetterSpacing(0.08f);
        codeCard.addView(lbl);
        TextView code = Ui.text(c, s.code, 40, Ui.TEXT, Ui.BLACK);
        code.setLetterSpacing(0.1f);
        code.setPadding(0, dp(10), 0, dp(4));
        code.setTextIsSelectable(true);
        codeCard.addView(code);
        codeCard.addView(Ui.text(c, "Signed in as " + s.nick, 13, Ui.MUTED, Ui.REGULAR));
        LinearLayout btns = Ui.row(c);
        TextView share = Ui.primaryButton(c, "Share my code");
        share.setTextSize(15);
        share.setOnClickListener(v -> a.onShareCode());
        btns.addView(share, new LinearLayout.LayoutParams(0, dp(48), 1));
        FrameLayout renew = new FrameLayout(c);
        renew.setBackground(Ui.ripple(c, Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 16), 16));
        renew.addView(Ui.icon(c, R.drawable.ic_refresh, Ui.TEXT, 20), new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER));
        renew.setContentDescription("New code");
        renew.setOnClickListener(v -> a.onNewCode());
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(dp(48), dp(48));
        rl.leftMargin = dp(10);
        btns.addView(renew, rl);
        codeCard.addView(btns, Ui.matchWrap(c, 16, 0));
        body.addView(codeCard, Ui.matchWrap(c, 4, 22));

        // Dinner challenge
        LinearLayout din = Ui.row(c);
        din.setBackground(Ui.ripple(c, Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 22), 22));
        din.setPadding(dp(16), dp(14), dp(14), dp(14));
        din.addView(Ui.iconTile(c, R.drawable.ic_timer, 0xFF4DD0E1, 44));
        LinearLayout dt = Ui.column(c);
        dt.setPadding(dp(14), 0, dp(10), 0);
        dt.addView(Ui.text(c, "Dinner challenge", 16, Ui.TEXT, Ui.MEDIUM));
        TextView ds = Ui.text(c, s.dinnerLine != null ? s.dinnerLine : "Phones down at the table. First to touch theirs pays.",
                12, s.dinnerLine != null ? Ui.lighten(0xFF4DD0E1, 0.3f) : Ui.MUTED, Ui.REGULAR);
        ds.setLineSpacing(0, 1.2f);
        ds.setPadding(0, dp(4), 0, 0);
        dt.addView(ds);
        din.addView(dt, Ui.weight(1));
        din.addView(Ui.icon(c, R.drawable.ic_chevron, Ui.FAINT, 20));
        din.setOnClickListener(v -> a.onDinner());
        body.addView(din, Ui.matchWrap(c, 0, 22));

        // Leaderboard
        body.addView(Ui.sectionTitle(c, "Leaderboard · least screen time wins"), Ui.matchWrap(c, 0, 10));
        Segmented seg = new Segmented(c, new String[]{"Today", "This week"}, i -> a.onBoardMode(i));
        seg.select(s.boardMode);
        body.addView(seg.view(), Ui.matchWrap(c, 0, 10));
        if (s.boardLoading) {
            TextView l = Ui.body(c, "Loading…");
            l.setPadding(dp(4), dp(4), 0, dp(4));
            body.addView(l, Ui.matchWrap(c, 0, 22));
        } else {
            LinearLayout board = Ui.column(c);
            board.setBackground(Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 22));
            for (int i = 0; i < s.board.size(); i++) {
                if (i > 0) board.addView(Ui.divider(c, 16));
                board.addView(boardRow(s.board.get(i), i == s.board.size() - 1));
            }
            if (s.boardRoast != null && !s.boardRoast.isEmpty()) {
                board.addView(Ui.divider(c, 0));
                TextView r = Ui.text(c, s.boardRoast, 14, Ui.lighten(Ui.ACCENT, 0.3f), Ui.MEDIUM);
                r.setLineSpacing(0, 1.25f);
                r.setPadding(dp(16), dp(14), dp(16), dp(16));
                board.addView(r);
            }
            body.addView(board, Ui.matchWrap(c, 0, 22));
        }

        // Add a friend
        body.addView(Ui.sectionTitle(c, "Add a friend"), Ui.matchWrap(c, 0, 10));
        LinearLayout add = Ui.row(c);
        add.addView(codeInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (s.busy != null) {
            TextView b = busy(s.busy);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(dp(92), dp(52));
            bl.leftMargin = dp(10);
            add.addView(b, bl);
        } else {
            TextView go = Ui.primaryButton(c, "Add");
            go.setOnClickListener(v -> a.onAdd(codeInput.getText().toString()));
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(dp(92), dp(52));
            gl.leftMargin = dp(10);
            add.addView(go, gl);
        }
        body.addView(add, Ui.matchWrap(c, 0, 10));
        message(s);

        // Friends
        String head = s.loading ? "Your friends" : "Your friends · " + s.names.size();
        body.addView(Ui.sectionTitle(c, head), Ui.matchWrap(c, 14, 10));
        if (s.loading) {
            TextView l = Ui.body(c, "Loading…");
            l.setPadding(dp(4), dp(4), 0, dp(4));
            body.addView(l, Ui.matchWrap(c, 0, 22));
        } else if (s.names.isEmpty()) {
            LinearLayout empty = Ui.card(c);
            TextView r = Ui.text(c, s.emptyRoast, 15, Ui.TEXT, Ui.MEDIUM);
            r.setLineSpacing(0, 1.25f);
            empty.addView(r);
            TextView hint = Ui.body(c, "Share your code, or type theirs above. Friendships work both ways.");
            hint.setPadding(0, dp(8), 0, 0);
            empty.addView(hint);
            body.addView(empty, Ui.matchWrap(c, 0, 22));
        } else {
            LinearLayout list = Ui.column(c);
            list.setBackground(Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 22));
            for (int i = 0; i < s.names.size(); i++) {
                if (i > 0) list.addView(Ui.divider(c, 72));
                list.addView(friendRow(i, s.names.get(i), i < s.since.size() ? s.since.get(i) : ""));
            }
            body.addView(list, Ui.matchWrap(c, 0, 22));
        }

        // Settings
        LinearLayout set = Ui.column(c);
        set.setBackground(Ui.outlined(c, Ui.SURFACE, Ui.STROKE, 1, 22));
        set.addView(switchRow(R.drawable.ic_bell, Ui.WARN, "Tell friends when I cross my goal", "Once a day, the moment you go over",
                s.shareGoal, on -> a.onShareGoal(on)));
        set.addView(Ui.divider(c, 72));
        set.addView(switchRow(R.drawable.ic_notif, 0xFF64B5F6, "Alerts from friends", "When a friend crosses their goal. Nudges always come",
                s.friendAlerts, on -> a.onFriendAlerts(on)));
        set.addView(Ui.divider(c, 72));
        set.addView(row(R.drawable.ic_sparkle, Ui.ACCENT2, "Nickname", s.nick, v -> a.onEditNick()));
        set.addView(Ui.divider(c, 72));
        set.addView(row(R.drawable.ic_shield, 0xFFBA68C8, "Privacy policy", "What's stored and who sees it", v -> a.onPrivacy()));
        set.addView(Ui.divider(c, 72));
        View del = row(R.drawable.ic_close, Ui.ACCENT, "Turn off and delete my data", "Removes you from your friends' lists too", v -> a.onDelete());
        set.addView(del);
        body.addView(set, Ui.matchWrap(c, 0, 0));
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

    private View fact(boolean yes, String text) {
        LinearLayout r = Ui.row(c);
        r.setPadding(0, dp(6), 0, dp(6));
        FrameLayout dot = new FrameLayout(c);
        int col = yes ? Ui.GOOD : Ui.ACCENT;
        dot.setBackground(Ui.round(c, Ui.alpha(col, 0.18f), 12));
        dot.addView(Ui.icon(c, yes ? R.drawable.ic_check : R.drawable.ic_close, Ui.lighten(col, 0.2f), 14),
                new FrameLayout.LayoutParams(dp(14), dp(14), Gravity.CENTER));
        r.addView(dot, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView t = Ui.text(c, text, 14, Ui.TEXT, Ui.REGULAR);
        t.setPadding(dp(12), 0, 0, 0);
        r.addView(t, Ui.weight(1));
        return r;
    }

    private View friendRow(int i, String name, String since) {
        LinearLayout r = Ui.row(c);
        r.setPadding(dp(16), dp(12), dp(8), dp(12));
        int col = AVATAR[Math.abs(name.hashCode()) % AVATAR.length];
        TextView av = Ui.text(c, initial(name), 17, 0xFFFFFFFF, Ui.BOLD);
        av.setGravity(Gravity.CENTER);
        av.setBackground(Ui.round(c, col, 20));
        r.addView(av, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout t = Ui.column(c);
        t.setPadding(dp(14), 0, dp(10), 0);
        t.addView(Ui.oneLine(Ui.text(c, name, 15, Ui.TEXT, Ui.MEDIUM)));
        TextView s = Ui.text(c, since, 12, Ui.MUTED, Ui.REGULAR);
        s.setPadding(0, dp(4), 0, 0);
        t.addView(s);
        r.addView(t, Ui.weight(1));
        TextView nudge = Ui.text(c, "Nudge", 13, Ui.lighten(Ui.ACCENT, 0.3f), Ui.MEDIUM);
        nudge.setGravity(Gravity.CENTER);
        nudge.setBackground(Ui.ripple(c, Ui.round(c, Ui.alpha(Ui.ACCENT, 0.16f), 16), 16));
        nudge.setPadding(dp(12), dp(8), dp(12), dp(8));
        nudge.setContentDescription("Nudge " + name);
        nudge.setOnClickListener(v -> a.onNudge(i));
        r.addView(nudge);
        FrameLayout x = new FrameLayout(c);
        x.setBackground(Ui.ripple(c, Ui.round(c, 0x00000000, 20), 20));
        x.addView(Ui.icon(c, R.drawable.ic_close, Ui.FAINT, 18), new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        x.setContentDescription("Remove " + name);
        x.setOnClickListener(v -> a.onRemove(i));
        r.addView(x, new LinearLayout.LayoutParams(dp(44), dp(44)));
        return r;
    }

    private View row(int icon, int color, String title, String sub, View.OnClickListener click) {
        LinearLayout r = Ui.row(c);
        r.setPadding(dp(16), dp(14), dp(14), dp(14));
        r.addView(Ui.iconTile(c, icon, color, 40));
        LinearLayout t = Ui.column(c);
        t.setPadding(dp(14), 0, dp(10), 0);
        t.addView(Ui.oneLine(Ui.text(c, title, 15, Ui.TEXT, Ui.MEDIUM)));
        TextView s = Ui.oneLine(Ui.text(c, sub, 12, Ui.MUTED, Ui.REGULAR));
        s.setPadding(0, dp(4), 0, 0);
        t.addView(s);
        r.addView(t, Ui.weight(1));
        ImageView ch = Ui.icon(c, R.drawable.ic_chevron, Ui.FAINT, 20);
        r.addView(ch);
        r.setBackground(Ui.ripple(c, Ui.round(c, 0x00000000, 22), 22));
        r.setOnClickListener(click);
        return r;
    }

    private View boardRow(Row b, boolean last) {
        LinearLayout r = Ui.row(c);
        r.setPadding(dp(14), dp(12), dp(16), dp(12));
        if (b.me) r.setBackground(Ui.round(c, Ui.alpha(Ui.ACCENT, 0.08f), 0));
        String medal = b.rank == 1 ? "🥇" : b.rank == 2 ? "🥈" : b.rank == 3 ? "🥉" : b.rank == 0 ? "–" : String.valueOf(b.rank);
        if (b.rank > 1 && last) medal = "💀";
        TextView rk = Ui.text(c, medal, b.rank >= 1 && b.rank <= 3 || "💀".equals(medal) ? 20 : 15, Ui.MUTED, Ui.BOLD);
        rk.setGravity(Gravity.CENTER);
        r.addView(rk, new LinearLayout.LayoutParams(dp(32), ViewGroup.LayoutParams.WRAP_CONTENT));
        int col = AVATAR[Math.abs(b.name.hashCode()) % AVATAR.length];
        TextView av = Ui.text(c, initial(b.name), 15, 0xFFFFFFFF, Ui.BOLD);
        av.setGravity(Gravity.CENTER);
        av.setBackground(Ui.round(c, col, 17));
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(dp(34), dp(34));
        al.leftMargin = dp(6);
        r.addView(av, al);
        LinearLayout t = Ui.column(c);
        t.setPadding(dp(12), 0, dp(10), 0);
        t.addView(Ui.oneLine(Ui.text(c, b.me ? b.name + " (you)" : b.name, 15, Ui.TEXT, Ui.MEDIUM)));
        TextView sub = Ui.oneLine(Ui.text(c, b.sub, 12, Ui.MUTED, Ui.REGULAR));
        sub.setPadding(0, dp(3), 0, 0);
        t.addView(sub);
        r.addView(t, Ui.weight(1));
        TextView v = Ui.text(c, b.value, 16, b.rank == 0 ? Ui.FAINT : Ui.lighten(b.color, 0.25f), Ui.BOLD);
        r.addView(v);
        return r;
    }

    public interface OnSwitch { void on(boolean on); }

    private View switchRow(int icon, int color, String title, String sub, boolean checked, OnSwitch t) {
        LinearLayout r = Ui.row(c);
        r.setPadding(dp(16), dp(14), dp(14), dp(14));
        r.addView(Ui.iconTile(c, icon, color, 40));
        LinearLayout col = Ui.column(c);
        col.setPadding(dp(14), 0, dp(10), 0);
        col.addView(Ui.text(c, title, 15, Ui.TEXT, Ui.MEDIUM));
        TextView st = Ui.text(c, sub, 12, Ui.MUTED, Ui.REGULAR);
        st.setPadding(0, dp(4), 0, 0);
        col.addView(st);
        r.addView(col, Ui.weight(1));
        android.widget.Switch sw = new android.widget.Switch(c);
        sw.setThumbTintList(new android.content.res.ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}}, new int[]{0xFFFFFFFF, 0xFFB0B0BA}));
        sw.setTrackTintList(new android.content.res.ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}}, new int[]{Ui.ACCENT, Ui.STROKE}));
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((bt, on) -> t.on(on));
        r.addView(sw);
        r.setBackground(Ui.ripple(c, Ui.round(c, 0x00000000, 22), 22));
        r.setOnClickListener(v -> sw.toggle());
        return r;
    }

    static String initial(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        String n = name.trim();
        return n.substring(0, n.offsetByCodePoints(0, 1)).toUpperCase();
    }
}
