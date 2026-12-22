package com.guilttrip.app;

import android.content.Context;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Friends, online. Off until the user turns it on. Stores a nickname, a friend code, the
 * friends list and daily totals. App names never leave the phone.
 *
 * Database layout (see backend/firestore.rules):
 *   codes/{CODE}                 → { uid }
 *   users/{uid}                  → { nick, code, lang, created, updated }
 *   users/{uid}/friends/{fid}    → { code, since }   saved on both sides
 *   users/{uid}/days/{yyyy-mm-dd}→ totals, read by friends (v0.7b)
 *   users/{uid}/private/push     → push token, read only by the push server (v0.7c)
 *   challenges/{ID}/players/{uid}→ dinner challenges (v0.7d)
 */
public final class Online {
    private Online() {}

    public interface Done<T> {
        void ok(T value);
        void fail(String why);
    }

    public static class Friend {
        public final String uid, nick;
        public final long since;
        public Friend(String uid, String nick, long since) { this.uid = uid; this.nick = nick; this.since = since; }
    }

    /** False when this build has no Firebase config: the Friends screen then says so. */
    public static boolean available(Context c) {
        try {
            return !FirebaseApp.getApps(c.getApplicationContext()).isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean on(Context c) { return Prefs.onlineOn(c) && available(c); }

    private static FirebaseFirestore db() { return FirebaseFirestore.getInstance(); }

    private static String uid() {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        return u == null ? null : u.getUid();
    }

    // ------------------------------------------------------------------ turn on

    /** Signs in (anonymously, no email or phone number), picks a friend code and saves the profile. */
    public static void turnOn(Context c, String nickname, Done<String> done) {
        Context app = c.getApplicationContext();
        String nick = FriendCode.cleanNick(nickname);
        if (nick.isEmpty()) { done.fail("Pick a nickname first."); return; }
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            createProfile(app, auth.getCurrentUser().getUid(), nick, 0, done);
            return;
        }
        auth.signInAnonymously()
                .addOnSuccessListener(r -> createProfile(app, r.getUser().getUid(), nick, 0, done))
                .addOnFailureListener(e -> done.fail(why(e)));
    }

    private static void createProfile(Context c, String uid, String nick, int attempt, Done<String> done) {
        String code = FriendCode.generate();
        long now = System.currentTimeMillis();
        Map<String, Object> profile = new HashMap<>();
        profile.put("nick", nick);
        profile.put("code", code);
        profile.put("lang", langIndex(c));
        profile.put("created", now);
        profile.put("updated", now);
        WriteBatch b = db().batch();
        b.set(db().collection("codes").document(code), Collections.singletonMap("uid", uid));
        b.set(db().collection("users").document(uid), profile);
        b.commit()
                .addOnSuccessListener(v -> {
                    Prefs.setOnlineOn(c, true);
                    Prefs.setNick(c, nick);
                    Prefs.setMyCode(c, code);
                    Prefs.setFriendCount(c, 0);
                    Push.saveToken(c);
                    Social.syncSoon(c, 0);
                    done.ok(code);
                })
                .addOnFailureListener(e -> {
                    // A taken code is refused by the rules: try another (1 in a billion, but still).
                    if (denied(e) && attempt < 4) createProfile(c, uid, nick, attempt + 1, done);
                    else done.fail(why(e));
                });
    }

    // ------------------------------------------------------------------ friends

    public static void loadFriends(Context c, Done<List<Friend>> done) {
        String me = uid();
        if (me == null) { done.fail("You're signed out. Turn Friends off and on again."); return; }
        Context app = c.getApplicationContext();
        db().collection("users").document(me).collection("friends").get()
                .addOnSuccessListener(snap -> {
                    List<QueryDocumentSnapshot> docs = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) docs.add(d);
                    if (docs.isEmpty()) {
                        Prefs.setFriendCount(app, 0);
                        done.ok(new ArrayList<>());
                        return;
                    }
                    List<Friend> out = new ArrayList<>();
                    int[] left = {docs.size()};
                    for (QueryDocumentSnapshot d : docs) {
                        long since = d.getLong("since") == null ? 0 : d.getLong("since");
                        db().collection("users").document(d.getId()).get()
                                .addOnCompleteListener(t -> {
                                    String nick = "Friend";
                                    if (t.isSuccessful() && t.getResult() != null && t.getResult().getString("nick") != null) {
                                        nick = t.getResult().getString("nick");
                                    }
                                    if (t.isSuccessful() && t.getResult() != null && t.getResult().exists()) {
                                        out.add(new Friend(d.getId(), nick, since));
                                    }
                                    if (--left[0] == 0) {
                                        Collections.sort(out, (x, y) -> x.nick.compareToIgnoreCase(y.nick));
                                        Prefs.setFriendCount(app, out.size());
                                        done.ok(out);
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> done.fail(why(e)));
    }

    /** Adds a friend by their code. Saved on both sides, so they see you too. */
    public static void addFriend(Context c, String typed, Done<Friend> done) {
        String me = uid();
        if (me == null) { done.fail("You're signed out. Turn Friends off and on again."); return; }
        String code = FriendCode.normalize(typed);
        if (code == null) { done.fail("Codes are 6 letters and numbers, like ABC 23X."); return; }
        if (code.equals(Prefs.myCode(c))) { done.fail("That's your own code. Nice try."); return; }
        Context app = c.getApplicationContext();
        db().collection("codes").document(code).get()
                .addOnSuccessListener(cd -> {
                    String them = cd.exists() ? cd.getString("uid") : null;
                    if (them == null) { done.fail("No one has that code. Check it with your friend."); return; }
                    if (them.equals(me)) { done.fail("That's your own code. Nice try."); return; }
                    DocumentReference mine = db().collection("users").document(me).collection("friends").document(them);
                    mine.get().addOnCompleteListener(existing -> {
                        if (existing.isSuccessful() && existing.getResult() != null && existing.getResult().exists()) {
                            done.fail("You're already friends.");
                            return;
                        }
                        long now = System.currentTimeMillis();
                        Map<String, Object> f = new HashMap<>();
                        f.put("code", code);
                        f.put("since", now);
                        WriteBatch b = db().batch();
                        b.set(mine, f);
                        b.set(db().collection("users").document(them).collection("friends").document(me), f);
                        b.commit()
                                .addOnSuccessListener(v -> db().collection("users").document(them).get()
                                        .addOnCompleteListener(p -> {
                                            String nick = p.isSuccessful() && p.getResult() != null
                                                    && p.getResult().getString("nick") != null ? p.getResult().getString("nick") : "Friend";
                                            Prefs.setFriendCount(app, Prefs.friendCount(app) + 1);
                                            done.ok(new Friend(them, nick, now));
                                        }))
                                .addOnFailureListener(e -> done.fail(why(e)));
                    });
                })
                .addOnFailureListener(e -> done.fail(why(e)));
    }

    public static void removeFriend(Context c, String them, Done<Void> done) {
        String me = uid();
        if (me == null) { done.fail("You're signed out."); return; }
        Context app = c.getApplicationContext();
        WriteBatch b = db().batch();
        b.delete(db().collection("users").document(me).collection("friends").document(them));
        b.delete(db().collection("users").document(them).collection("friends").document(me));
        b.commit()
                .addOnSuccessListener(v -> {
                    Prefs.setFriendCount(app, Math.max(0, Prefs.friendCount(app) - 1));
                    done.ok(null);
                })
                .addOnFailureListener(e -> done.fail(why(e)));
    }

    // ------------------------------------------------------------------ profile

    public static void setNick(Context c, String nickname, Done<String> done) {
        String me = uid();
        String nick = FriendCode.cleanNick(nickname);
        if (nick.isEmpty()) { done.fail("A nickname can't be empty."); return; }
        if (me == null) { done.fail("You're signed out."); return; }
        Context app = c.getApplicationContext();
        Map<String, Object> m = new HashMap<>();
        m.put("nick", nick);
        m.put("updated", System.currentTimeMillis());
        db().collection("users").document(me).update(m)
                .addOnSuccessListener(v -> { Prefs.setNick(app, nick); done.ok(nick); })
                .addOnFailureListener(e -> done.fail(why(e)));
    }

    /** A fresh code, so an old one that got passed around stops working. Existing friends stay. */
    public static void newCode(Context c, Done<String> done) {
        newCode(c.getApplicationContext(), 0, done);
    }

    private static void newCode(Context c, int attempt, Done<String> done) {
        String me = uid();
        if (me == null) { done.fail("You're signed out."); return; }
        String old = Prefs.myCode(c);
        String code = FriendCode.generate();
        Map<String, Object> m = new HashMap<>();
        m.put("code", code);
        m.put("updated", System.currentTimeMillis());
        WriteBatch b = db().batch();
        b.set(db().collection("codes").document(code), Collections.singletonMap("uid", me));
        b.update(db().collection("users").document(me), m);
        if (FriendCode.valid(old)) b.delete(db().collection("codes").document(old));
        b.commit()
                .addOnSuccessListener(v -> { Prefs.setMyCode(c, code); done.ok(code); })
                .addOnFailureListener(e -> {
                    if (denied(e) && attempt < 4) newCode(c, attempt + 1, done);
                    else done.fail(why(e));
                });
    }

    // ------------------------------------------------------------------ turn off

    /** Deletes everything about you from the server: friendships (both sides), totals, code, profile, sign-in. */
    public static void deleteEverything(Context c, Done<Void> done) {
        Context app = c.getApplicationContext();
        String me = uid();
        if (me == null) { Prefs.clearOnline(app); done.ok(null); return; }
        DocumentReference user = db().collection("users").document(me);
        user.collection("friends").get().addOnSuccessListener(friends ->
                user.collection("days").get().addOnSuccessListener(days -> {
                    WriteBatch b = db().batch();
                    for (DocumentSnapshot f : friends) {
                        b.delete(f.getReference());
                        b.delete(db().collection("users").document(f.getId()).collection("friends").document(me));
                    }
                    for (DocumentSnapshot d : days) b.delete(d.getReference());
                    b.delete(user.collection("private").document("push"));
                    for (String cid : Prefs.dinnersJoined(app)) {
                        if (FriendCode.valid(cid)) b.delete(db().collection("challenges").document(cid).collection("players").document(me));
                    }
                    String code = Prefs.myCode(app);
                    if (FriendCode.valid(code)) b.delete(db().collection("codes").document(code));
                    b.delete(user);
                    b.commit().addOnSuccessListener(v -> {
                        Push.forgetToken();
                        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
                        Runnable finish = () -> { Prefs.clearOnline(app); done.ok(null); };
                        if (u == null) { finish.run(); return; }
                        u.delete().addOnCompleteListener(t -> {
                            FirebaseAuth.getInstance().signOut();
                            finish.run();
                        });
                    }).addOnFailureListener(e -> done.fail(why(e)));
                }).addOnFailureListener(e -> done.fail(why(e)))
        ).addOnFailureListener(e -> done.fail(why(e)));
    }

    // ------------------------------------------------------------------ helpers

    private static int langIndex(Context c) {
        String l = Prefs.lang(c);
        for (int i = 0; i < Guilt.LANG_CODES.length; i++) if (Guilt.LANG_CODES[i].equals(l)) return i;
        return 0;
    }

    private static boolean denied(Exception e) {
        return e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.PERMISSION_DENIED;
    }

    /** Errors in plain words. */
    static String why(Exception e) {
        if (e instanceof FirebaseFirestoreException) {
            switch (((FirebaseFirestoreException) e).getCode()) {
                case UNAVAILABLE: case DEADLINE_EXCEEDED:
                    return "No internet right now. Try again when you're online.";
                case PERMISSION_DENIED:
                    return "The server said no. Update the app, or turn Friends off and on again.";
                case RESOURCE_EXHAUSTED:
                    return "Too many people roasting today. Try again tomorrow.";
                default:
                    break;
            }
        }
        String m = e == null ? null : e.getMessage();
        if (m != null && (m.contains("network") || m.contains("Unable to resolve") || m.contains("timeout"))) {
            return "No internet right now. Try again when you're online.";
        }
        return "Something went wrong. Try again in a bit.";
    }
}
