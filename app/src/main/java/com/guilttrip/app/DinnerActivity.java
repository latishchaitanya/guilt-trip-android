package com.guilttrip.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.google.firebase.firestore.ListenerRegistration;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;
import com.guilttrip.app.ui.DinnerScreen;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

import io.nayuki.qrcodegen.QrCode;

/** v0.7d: host or join a dinner challenge, watch it live, see who pays. */
public class DinnerActivity extends Activity {

    private DinnerScreen screen;
    private final DinnerScreen.State st = new DinnerScreen.State();
    private ListenerRegistration[] regs;
    private Dinner.State game;
    private String qrFor;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (game != null && game.live()) { show(game); handler.postDelayed(this, 1000); }
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        screen = new DinnerScreen(this, actions);
        setContentView(screen.view());
    }

    @Override protected void onResume() {
        super.onResume();
        if (!Online.on(this)) { st.mode = "needs_friends"; screen.bind(st); return; }
        if (!Prefs.enabled(this)) { st.mode = "needs_pill"; screen.bind(st); return; }
        String id = Prefs.dinnerId(this);
        if (id.isEmpty()) {
            if (!"start".equals(st.mode)) { st.mode = "start"; }
            screen.bind(st);
        } else if (regs == null) {
            st.mode = "lobby";
            st.busy = null;
            st.players = new ArrayList<>();
            st.code = FriendCode.pretty(id);
            screen.bind(st);
            watch(id);
        } else if (game != null) {
            show(game);
        }
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        Dinner.stop(regs);
        handler.removeCallbacksAndMessages(null);
    }

    private void watch(String id) {
        Dinner.stop(regs);
        regs = Dinner.watch(id, s -> {
            if (isFinishing()) return;
            if (!s.exists) {
                Prefs.clearDinner(this);
                Dinner.stop(regs);
                regs = null;
                game = null;
                st.mode = "start";
                say("That challenge doesn't exist any more.", true);
                screen.bind(st);
                return;
            }
            game = s;
            show(s);
            handler.removeCallbacks(ticker);
            if (s.live()) handler.postDelayed(ticker, 1000);
        });
    }

    private void say(String m, boolean bad) { st.message = m; st.messageBad = bad; }

    private void show(Dinner.State s) {
        long now = System.currentTimeMillis();
        String me = Dinner.uid();
        st.code = FriendCode.pretty(s.id);
        st.stakeText = s.stake == null ? "" : s.stake;
        st.hostNick = s.hostNick == null ? "the host" : s.hostNick;
        st.amHost = me != null && me.equals(s.host);
        st.players = new ArrayList<>();
        DinnerRules.Player loser = DinnerRules.loser(s.players, s.startAt, s.endAt, s.endedAt);
        if (s.ended(now)) {
            st.mode = "ended";
            handler.removeCallbacks(ticker);
            if (loser == null) {
                st.banner = "Nobody touched it! 🏆";
                st.roast = Guilt.dinnerLine(this, "dinner_win", null, null, s.stake);
            } else {
                boolean meLost = loser.uid.equals(me);
                st.banner = DinnerRules.owes(loser.nick, meLost, st.stakeText);
                String lasted = RoastPicker.fmtShort(loser.lostAt - s.startAt);
                st.roast = meLost ? Guilt.dinnerLine(this, "dinner_you_lost", null, lasted, s.stake)
                        : Guilt.dinnerLine(this, "dinner_lost", loser.nick, lasted, s.stake);
            }
            for (DinnerRules.Result r : DinnerRules.results(s.players, s.startAt, s.endAt, s.endedAt)) {
                boolean pays = loser != null && r.player.uid.equals(loser.uid);
                st.players.add(new String[]{name(r.player, me, s),
                        r.lost ? "lasted " + RoastPicker.fmtShort(r.lastedMs) + (pays ? " · pays" : "") : "held out 🏆",
                        r.lost ? (pays ? "💸" : "💀") : "🏆"});
            }
        } else if (s.live()) {
            st.mode = "live";
            String endText = new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date(s.endAt));
            long myLoss = Prefs.dinnerLost(this);
            if (now < s.startAt) {
                st.headline = "Phones down in " + Math.max(1, (s.startAt - now + 999) / 1000) + "…";
                st.subline = "Lock your phone and put it face down. Ends at " + endText + ".";
                st.roast = null;
            } else if (myLoss > 0 && DinnerRules.counts(myLoss, s.startAt, s.endAt, s.endedAt)) {
                boolean first = loser == null || loser.uid.equals(me);
                st.headline = "You touched it 💀";
                st.subline = "After " + RoastPicker.fmtShort(myLoss - s.startAt)
                        + (first ? ". " + DinnerRules.owes(null, true, st.stakeText) + "." : ". Someone beat you to it, though.");
                if (st.roast == null) st.roast = Guilt.dinnerLine(this, "dinner_you_lost", null,
                        RoastPicker.fmtShort(myLoss - s.startAt), s.stake);
            } else {
                int left = DinnerRules.holding(s.players, s.startAt, s.endAt, s.endedAt, now);
                st.headline = left + " still holding out";
                st.subline = "Ends at " + endText + " · " + ScreenTime.format(Math.max(0, s.endAt - now)) + " to go";
                st.roast = null;
            }
            for (DinnerRules.Player p : s.players) {
                boolean out = DinnerRules.counts(p.lostAt, s.startAt, s.endAt, s.endedAt);
                boolean pays = out && loser != null && loser.uid.equals(p.uid);
                st.players.add(new String[]{name(p, me, s),
                        out ? "touched it after " + RoastPicker.fmtShort(p.lostAt - s.startAt) + (pays ? " · pays" : "")
                                : now < s.startAt ? "getting ready" : "holding",
                        out ? (pays ? "💸" : "💀") : "✅"});
            }
        } else {
            st.mode = "lobby";
            st.subline = s.minutes >= 60 ? (s.minutes % 60 == 0 ? s.minutes / 60 + (s.minutes == 60 ? " hour" : " hours")
                    : s.minutes / 60 + "h " + s.minutes % 60 + "m") : s.minutes + " min";
            if (!s.id.equals(qrFor)) { st.qr = qr(Dinner.QR_PREFIX + s.id); qrFor = s.id; }
            for (DinnerRules.Player p : s.players) st.players.add(new String[]{name(p, me, s), "ready", "🙂"});
        }
        screen.bind(st);
    }

    private static String name(DinnerRules.Player p, String me, Dinner.State s) {
        String n = p.nick;
        if (p.uid.equals(me)) n += " (you)";
        else if (p.uid.equals(s.host)) n += " (host)";
        return n;
    }

    private static Bitmap qr(String text) {
        QrCode q = QrCode.encodeText(text, QrCode.Ecc.MEDIUM);
        int n = q.size, scale = Math.max(4, 600 / n);
        Bitmap b = Bitmap.createBitmap(n * scale, n * scale, Bitmap.Config.RGB_565);
        int[] row = new int[n * scale];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int col = q.getModule(x, y) ? 0xFF111114 : 0xFFFFFFFF;
                for (int k = 0; k < scale; k++) row[x * scale + k] = col;
            }
            for (int k = 0; k < scale; k++) b.setPixels(row, 0, n * scale, 0, y * scale + k, n * scale, 1);
        }
        return b;
    }

    private final DinnerScreen.Actions actions = new DinnerScreen.Actions() {
        @Override public void onBack() { finish(); }
        @Override public void onOpenFriends() { startActivity(new Intent(DinnerActivity.this, FriendsActivity.class)); }
        @Override public void onOpenApp() {
            startActivity(new Intent(DinnerActivity.this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
        }
        @Override public void onStake(int i) { st.stake = i; screen.bind(st); }
        @Override public void onLength(int i) { st.length = i; }

        @Override public void onCreate(String custom) {
            if (st.busy != null) return;
            String stake = custom == null || custom.trim().isEmpty() ? DinnerScreen.STAKES[st.stake] : custom.trim();
            st.busy = "Setting the table…";
            say(null, false);
            screen.bind(st);
            Dinner.create(DinnerActivity.this, stake, Dinner.MINUTES[st.length], new Online.Done<String>() {
                @Override public void ok(String id) { st.busy = null; st.mode = "lobby"; screen.bind(st); watch(id); }
                @Override public void fail(String why) { st.busy = null; say(why, true); screen.bind(st); }
            });
        }

        @Override public void onJoin(String code) {
            if (st.busy != null) return;
            say("Joining…", false);
            screen.bind(st);
            Dinner.join(DinnerActivity.this, code, new Online.Done<String>() {
                @Override public void ok(String id) { say(null, false); screen.clearCode(); st.mode = "lobby"; screen.bind(st); watch(id); }
                @Override public void fail(String why) { say(why, true); screen.bind(st); }
            });
        }

        @Override public void onScan() {
            try {
                GmsBarcodeScannerOptions o = new GmsBarcodeScannerOptions.Builder()
                        .setBarcodeFormats(Barcode.FORMAT_QR_CODE).build();
                GmsBarcodeScanner sc = GmsBarcodeScanning.getClient(DinnerActivity.this, o);
                sc.startScan()
                        .addOnSuccessListener(code -> onJoin(code.getRawValue()))
                        .addOnFailureListener(e -> { say("Couldn't open the scanner. Type the code instead.", true); screen.bind(st); });
            } catch (Exception e) {
                say("Couldn't open the scanner. Type the code instead.", true);
                screen.bind(st);
            }
        }

        @Override public void onStart() {
            if (game == null || st.busy != null) return;
            if (game.players.size() < 2) { say("Get at least one more person to scan your code.", true); screen.bind(st); return; }
            st.busy = "Starting…";
            screen.bind(st);
            Dinner.start(DinnerActivity.this, game, new Online.Done<Void>() {
                @Override public void ok(Void v) { st.busy = null; say(null, false); }
                @Override public void fail(String why) { st.busy = null; say(why, true); screen.bind(st); }
            });
        }

        @Override public void onLeave() {
            if (game != null && st.amHost && "lobby".equals(game.status)) {
                Dinner.end(DinnerActivity.this, game, new Online.Done<Void>() {
                    @Override public void ok(Void v) {}
                    @Override public void fail(String why) {}
                });
            }
            Dinner.leave(DinnerActivity.this, game);
            Dinner.stop(regs);
            regs = null;
            game = null;
            st.mode = "start";
            say(null, false);
            screen.bind(st);
        }

        @Override public void onEnd() {
            if (game == null) return;
            new AlertDialog.Builder(DinnerActivity.this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("End it for everyone?")
                    .setMessage("Use this when the bill arrives. Whoever touched their phone first still pays.")
                    .setPositiveButton("End it", (d, w) -> Dinner.end(DinnerActivity.this, game, new Online.Done<Void>() {
                        @Override public void ok(Void v) {}
                        @Override public void fail(String why) { say(why, true); screen.bind(st); }
                    }))
                    .setNegativeButton("Keep going", null).show();
        }

        @Override public void onShare() {
            StringBuilder t = new StringBuilder("🍽️📵 Guilt Trip dinner challenge\n");
            if (st.banner != null) t.append(st.banner).append("\n");
            for (String[] p : st.players) t.append(p[2]).append(' ').append(p[0]).append(": ").append(p[1]).append('\n');
            t.append("\nGet the app: https://github.com/latishchaitanya/guilt-trip-android");
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t.toString());
            startActivity(Intent.createChooser(send, "Share the results"));
        }

        @Override public void onDone() {
            Prefs.clearDinner(DinnerActivity.this);
            OverlayService.poke(DinnerActivity.this);
            Dinner.stop(regs);
            regs = null;
            game = null;
            st.mode = "start";
            st.banner = null;
            st.roast = null;
            say(null, false);
            screen.bind(st);
        }
    };
}
