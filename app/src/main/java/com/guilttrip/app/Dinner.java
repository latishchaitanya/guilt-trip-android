package com.guilttrip.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * v0.7d: the dinner challenge. Everyone at the table joins by QR code, the host taps Start,
 * phones go down, and the first to unlock loses (and pays). Each phone records its own unlock;
 * if there's no signal, Firestore keeps it and sends it when the phone is back online.
 */
public final class Dinner {
    private Dinner() {}

    public static final String QR_PREFIX = "https://github.com/latishchaitanya/guilt-trip-android?dinner=";
    public static final int[] MINUTES = {30, 60, 90, 120};

    /** One snapshot of a challenge and its players. */
    public static class State {
        public String id, host, hostNick, stake, status = "lobby";
        public int minutes;
        public long startAt, endAt, endedAt;
        public boolean exists = true;
        public final List<DinnerRules.Player> players = new ArrayList<>();

        public boolean live() { return "live".equals(status); }
        public boolean ended(long now) {
            return "ended".equals(status) || (live() && endAt > 0 && now >= endAt);
        }
    }

    public interface Listener { void changed(State s); }

    private static FirebaseFirestore db() { return FirebaseFirestore.getInstance(); }

    static String uid() {
        return FirebaseAuth.getInstance().getCurrentUser() == null ? null : FirebaseAuth.getInstance().getCurrentUser().getUid();
    }

    /** "ABC23X", a pasted code or a scanned QR link → a challenge id, or null. */
    public static String parse(String typed) {
        if (typed == null) return null;
        String t = typed.trim();
        int i = t.indexOf("dinner=");
        if (i >= 0) t = t.substring(i + 7);
        return FriendCode.normalize(t);
    }

    // ------------------------------------------------------------------ host / join

    public static void create(Context c, String stake, int minutes, Online.Done<String> done) {
        create(c.getApplicationContext(), stake, minutes, 0, done);
    }

    private static void create(Context c, String stake, int minutes, int attempt, Online.Done<String> done) {
        String me = uid();
        if (me == null) { done.fail("Turn on Friends first."); return; }
        String id = FriendCode.generate();
        String s = stake == null || stake.trim().isEmpty() ? "Pays the bill" : stake.trim();
        if (s.length() > 60) s = s.substring(0, 60);
        Map<String, Object> ch = new HashMap<>();
        ch.put("host", me);
        ch.put("hostNick", Prefs.nick(c));
        ch.put("stake", s);
        ch.put("minutes", (long) minutes);
        ch.put("status", "lobby");
        ch.put("created", System.currentTimeMillis());
        String stakeFinal = s;
        db().collection("challenges").document(id).set(ch)
                .addOnSuccessListener(v -> addMe(c, id, stakeFinal, done))
                .addOnFailureListener(e -> {
                    if (attempt < 4) create(c, stake, minutes, attempt + 1, done); // id taken: try another
                    else done.fail(Online.why(e));
                });
    }

    public static void join(Context c, String typed, Online.Done<String> done) {
        Context app = c.getApplicationContext();
        String id = parse(typed);
        if (id == null) { done.fail("That's not a dinner code. They're 6 letters and numbers."); return; }
        if (uid() == null) { done.fail("Turn on Friends first."); return; }
        db().collection("challenges").document(id).get()
                .addOnSuccessListener(d -> {
                    if (!d.exists()) { done.fail("No dinner with that code. Check it with the host."); return; }
                    if (!"lobby".equals(d.getString("status"))) { done.fail("Too late: that one already started."); return; }
                    addMe(app, id, d.getString("stake"), done);
                })
                .addOnFailureListener(e -> done.fail(Online.why(e)));
    }

    private static void addMe(Context c, String id, String stake, Online.Done<String> done) {
        Map<String, Object> p = new HashMap<>();
        p.put("nick", Prefs.nick(c).isEmpty() ? "Someone" : Prefs.nick(c));
        p.put("joined", System.currentTimeMillis());
        db().collection("challenges").document(id).collection("players").document(uid()).set(p)
                .addOnSuccessListener(v -> {
                    Prefs.setDinner(c, id, stake == null ? "" : stake);
                    OverlayService.poke(c);
                    done.ok(id);
                })
                .addOnFailureListener(e -> done.fail(Online.why(e)));
    }

    /** Host only: phones down in 15 seconds, ends after the chosen time. */
    public static void start(Context c, State s, Online.Done<Void> done) {
        long startAt = System.currentTimeMillis() + DinnerRules.COUNTDOWN_MS;
        long endAt = startAt + s.minutes * 60_000L;
        Map<String, Object> m = new HashMap<>();
        m.put("status", "live");
        m.put("startAt", startAt);
        m.put("endAt", endAt);
        Context app = c.getApplicationContext();
        db().collection("challenges").document(s.id).update(m)
                .addOnSuccessListener(v -> { Prefs.setDinnerTimes(app, startAt, endAt); OverlayService.poke(app); done.ok(null); })
                .addOnFailureListener(e -> done.fail(Online.why(e)));
    }

    /** Ends it now: the host before it starts, or any player once it's on ("the bill is here"). */
    public static void end(Context c, State s, Online.Done<Void> done) {
        Map<String, Object> m = new HashMap<>();
        m.put("status", "ended");
        m.put("endedAt", System.currentTimeMillis());
        db().collection("challenges").document(s.id).update(m)
                .addOnSuccessListener(v -> done.ok(null))
                .addOnFailureListener(e -> done.fail(Online.why(e)));
    }

    /** Leave before it starts (removes you), or just forget a finished one. */
    public static void leave(Context c, State s) {
        Context app = c.getApplicationContext();
        String me = uid();
        if (s != null && "lobby".equals(s.status) && me != null) {
            db().collection("challenges").document(s.id).collection("players").document(me).delete();
        }
        Prefs.clearDinner(app);
        OverlayService.poke(app);
    }

    /** Records your unlock. Works offline: it's sent as soon as there's signal. */
    static void recordLoss(Context c, long t) {
        String id = Prefs.dinnerId(c), me = uid();
        Prefs.setDinnerLost(c, t);
        if (id.isEmpty() || me == null) return;
        Map<String, Object> m = new HashMap<>();
        m.put("lostAt", t);
        db().collection("challenges").document(id).collection("players").document(me).update(m);
    }

    // ------------------------------------------------------------------ watching

    /** Live updates for one challenge. Call remove() on the result when done. */
    public static ListenerRegistration[] watch(String id, Listener l) {
        State s = new State();
        s.id = id;
        Handler main = new Handler(Looper.getMainLooper());
        ListenerRegistration a = db().collection("challenges").document(id).addSnapshotListener((d, e) -> {
            if (d == null) return;
            if (!d.exists()) { s.exists = false; l.changed(s); return; }
            read(d, s);
            main.post(() -> l.changed(s));
        });
        ListenerRegistration b = db().collection("challenges").document(id).collection("players").addSnapshotListener((q, e) -> {
            if (q == null) return;
            s.players.clear();
            for (DocumentSnapshot p : q.getDocuments()) {
                Long lost = p.getLong("lostAt");
                s.players.add(new DinnerRules.Player(p.getId(), p.getString("nick") == null ? "?" : p.getString("nick"),
                        lost == null ? 0 : lost));
            }
            main.post(() -> l.changed(s));
        });
        return new ListenerRegistration[]{a, b};
    }

    private static void read(DocumentSnapshot d, State s) {
        s.host = d.getString("host");
        s.hostNick = d.getString("hostNick");
        s.stake = d.getString("stake");
        s.status = d.getString("status") == null ? "lobby" : d.getString("status");
        s.minutes = d.getLong("minutes") == null ? 60 : d.getLong("minutes").intValue();
        s.startAt = d.getLong("startAt") == null ? 0 : d.getLong("startAt");
        s.endAt = d.getLong("endAt") == null ? 0 : d.getLong("endAt");
        s.endedAt = d.getLong("endedAt") == null ? 0 : d.getLong("endedAt");
    }

    public static void stop(ListenerRegistration[] r) {
        if (r == null) return;
        for (ListenerRegistration x : r) if (x != null) x.remove();
    }

    // ------------------------------------------------------------------ in the background service

    /** Runs inside OverlayService: notices unlocks, tells you who lost, and posts the result. */
    public static class Watcher {
        private final Context c;
        private final Runnable buzz;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private String watching;
        private ListenerRegistration[] regs;
        private State last;
        private final Set<String> announced = new HashSet<>();
        private boolean resultShown;
        private long scheduledStart;

        public Watcher(Context c, Runnable buzz) { this.c = c; this.buzz = buzz; }

        /** Start or stop watching to match the challenge this phone is in. */
        public void sync() {
            String id = Online.on(c) ? Prefs.dinnerId(c) : "";
            if (id.equals(watching == null ? "" : watching)) return;
            stop(regs);
            regs = null;
            last = null;
            announced.clear();
            resultShown = false;
            scheduledStart = 0;
            handler.removeCallbacksAndMessages(null);
            watching = id.isEmpty() ? null : id;
            if (watching != null) regs = watch(watching, this::changed);
        }

        public void shutdown() {
            stop(regs);
            regs = null;
            watching = null;
            handler.removeCallbacksAndMessages(null);
        }

        private void changed(State s) {
            if (!s.id.equals(watching)) return;
            if (!s.exists) { Prefs.clearDinner(c); sync(); return; }
            last = s;
            long now = System.currentTimeMillis();
            if (s.live() && s.startAt > 0 && scheduledStart != s.startAt) {
                scheduledStart = s.startAt;
                Prefs.setDinnerTimes(c, s.startAt, s.endAt);
                handler.removeCallbacksAndMessages(null);
                if (s.startAt > now) {
                    Social.alert(c, 4400, "🍽️ Phones down!", "The dinner challenge starts in "
                            + Math.max(1, (s.startAt - now) / 1000) + " seconds. Lock your phone now.", DinnerActivity.class);
                }
                handler.postDelayed(this::atStart, Math.max(0, s.startAt - now) + 2_000);
                handler.postDelayed(this::atEnd, Math.max(0, s.endAt - now) + 1_000);
            }
            // Someone else unlocked
            String me = uid();
            DinnerRules.Player first = DinnerRules.loser(s.players, s.startAt, s.endAt, s.endedAt);
            for (DinnerRules.Player p : s.players) {
                if (p.uid.equals(me) || announced.contains(p.uid)) continue;
                if (!DinnerRules.counts(p.lostAt, s.startAt, s.endAt, s.endedAt)) continue;
                announced.add(p.uid);
                boolean pays = first != null && first.uid.equals(p.uid);
                String lasted = RoastPicker.fmtShort(p.lostAt - s.startAt);
                String line = Guilt.dinnerLine(c, "dinner_lost", p.nick, lasted, s.stake);
                Social.alert(c, 4410 + announced.size(), "💀 " + p.nick + " touched it after " + lasted,
                        line + (pays ? "\n" + DinnerRules.owes(p.nick, false, s.stake) + "." : ""), DinnerActivity.class);
                buzz.run();
            }
            if (s.ended(now)) showResult();
        }

        /** Called on every unlock. */
        public void onUnlock() {
            String id = Prefs.dinnerId(c);
            if (id.isEmpty() || !Online.on(c)) return;
            long now = System.currentTimeMillis();
            long start = Prefs.dinnerStart(c), end = Prefs.dinnerEnd(c);
            long endedAt = last == null ? 0 : last.endedAt;
            if (start == 0) return;                                   // not started yet
            if (DinnerRules.counts(now, start, end, endedAt) && Prefs.dinnerLost(c) == 0) {
                recordLoss(c, now);
                String lasted = RoastPicker.fmtShort(now - start);
                Social.alert(c, 4450, "💀 You touched it. " + lasted + ".",
                        Guilt.dinnerLine(c, "dinner_you_lost", null, lasted, Prefs.dinnerStake(c)), DinnerActivity.class);
                buzz.run();
            } else if (now >= DinnerRules.endOf(end, endedAt)) {
                showResult();
            }
        }

        /** At the start: a phone that's still unlocked and in use counts as touching it. */
        private void atStart() {
            if (Prefs.dinnerLost(c) != 0) return;
            android.os.PowerManager pm = c.getSystemService(android.os.PowerManager.class);
            android.app.KeyguardManager km = c.getSystemService(android.app.KeyguardManager.class);
            boolean inUse = pm != null && pm.isInteractive() && (km == null || !km.isKeyguardLocked());
            if (inUse) onUnlock();
        }

        private void atEnd() {
            if (last != null && "live".equals(last.status)) showResult();
        }

        private void showResult() {
            if (resultShown || last == null) return;
            resultShown = true;
            State s = last;
            DinnerRules.Player loser = DinnerRules.loser(s.players, s.startAt, s.endAt, s.endedAt);
            String me = uid();
            String title, text;
            if (loser == null) {
                title = "🍽️ Dinner challenge over. Nobody touched it!";
                text = Guilt.dinnerLine(c, "dinner_win", null, null, s.stake);
            } else if (loser.uid.equals(me)) {
                title = "🍽️ Over. " + DinnerRules.owes(null, true, s.stake) + ".";
                text = "You lasted " + RoastPicker.fmtShort(loser.lostAt - s.startAt) + ". Tap for the full results.";
            } else {
                title = "🍽️ Over. " + DinnerRules.owes(loser.nick, false, s.stake) + ".";
                text = (Prefs.dinnerLost(c) == 0 ? Guilt.dinnerLine(c, "dinner_win", loser.nick, null, s.stake) + "\n" : "")
                        + "Tap for the full results.";
            }
            Social.alert(c, 4460, title, text, DinnerActivity.class);
            buzz.run();
        }
    }
}
