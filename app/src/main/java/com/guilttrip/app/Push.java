package com.guilttrip.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * v0.7c: push notifications between friends. The phone never sends pushes itself: it asks
 * the push worker (backend/worker), which checks you're really friends and limits how often.
 */
public final class Push {
    private Push() {}

    public static final String WORKER = "https://guilt-trip-push.sailatishtab.workers.dev";

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** Saves where to reach this phone (only you and the push server can read it). */
    public static void saveToken(Context c) {
        if (!Online.on(c)) return;
        Context app = c.getApplicationContext();
        try {
            FirebaseMessaging.getInstance().getToken().addOnSuccessListener(t -> saveToken(app, t));
        } catch (Exception ignored) {
            // no Google Play services: friends work, pushes don't
        }
    }

    static void saveToken(Context c, String token) {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null || token == null || token.isEmpty() || !Online.on(c)) return;
        if (token.equals(Prefs.savedToken(c))) return;
        Map<String, Object> m = new HashMap<>();
        m.put("token", token);
        m.put("updated", System.currentTimeMillis());
        FirebaseFirestore.getInstance().collection("users").document(u.getUid()).collection("private").document("push")
                .set(m).addOnSuccessListener(v -> Prefs.setSavedToken(c, token));
    }

    /** Stop pushes to this phone (when Friends is turned off). */
    static void forgetToken() {
        try { FirebaseMessaging.getInstance().deleteToken(); } catch (Exception ignored) {}
    }

    /**
     * Asks the worker to send a push: "nudge" (to one friend) or "goal" (to all your friends).
     * `done` may be null; it's called on the main thread.
     */
    public static void send(Context c, String type, String toUid, Online.Done<String> done) {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) { if (done != null) done.fail("Turn on Friends first."); return; }
        u.getIdToken(false).addOnSuccessListener(tok -> IO.execute(() -> {
            String[] res = post(type, toUid, tok.getToken());
            if (done == null) return;
            MAIN.post(() -> { if (res[0] != null) done.ok(res[0]); else done.fail(res[1]); });
        })).addOnFailureListener(e -> { if (done != null) done.fail(Online.why(e)); });
    }

    /** {ok, null} or {null, why}. */
    private static String[] post(String type, String toUid, String idToken) {
        HttpURLConnection h = null;
        try {
            JSONObject body = new JSONObject();
            if (toUid != null) body.put("to", toUid);
            h = (HttpURLConnection) new URL(WORKER + "/" + type).openConnection();
            h.setRequestMethod("POST");
            h.setConnectTimeout(10_000);
            h.setReadTimeout(15_000);
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "application/json");
            h.setRequestProperty("User-Agent", "GuiltTrip-Android");
            h.setRequestProperty("Authorization", "Bearer " + idToken);
            try (OutputStream o = h.getOutputStream()) { o.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
            int code = h.getResponseCode();
            String text = read(code < 400 ? h.getInputStream() : h.getErrorStream());
            JSONObject r = text.isEmpty() ? new JSONObject() : new JSONObject(text);
            if (code < 300) return new String[]{r.optString("message", "Sent."), null};
            String why = r.optString("message", "");
            if (code == 429) return new String[]{null, why.isEmpty() ? "That's enough nudging for today." : why};
            if (code == 403) return new String[]{null, why.isEmpty() ? "You're not friends any more." : why};
            return new String[]{null, why.isEmpty() ? "Couldn't send it. Try again in a bit." : why};
        } catch (java.io.IOException e) {
            return new String[]{null, "No internet right now. Try again when you're online."};
        } catch (Exception e) {
            return new String[]{null, "Couldn't send it. Try again in a bit."};
        } finally {
            if (h != null) h.disconnect();
        }
    }

    private static String read(InputStream in) throws java.io.IOException {
        if (in == null) return "";
        try (InputStream i = in; ByteArrayOutputStream b = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = i.read(buf)) > 0 && b.size() < 65536) b.write(buf, 0, n);
            return b.toString("UTF-8");
        }
    }
}
