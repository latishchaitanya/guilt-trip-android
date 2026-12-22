package com.guilttrip.app;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/** Receives pushes from friends and turns them into roasts, in your own language and tone. */
public class PushService extends FirebaseMessagingService {

    @Override public void onNewToken(@NonNull String token) {
        Push.saveToken(this, token);
    }

    @Override public void onMessageReceived(@NonNull RemoteMessage msg) {
        if (!Online.on(this)) return;
        Map<String, String> d = msg.getData();
        String type = d.get("type");
        String from = d.get("from");
        if (from == null || from.isEmpty()) from = "A friend";
        if ("nudge".equals(type)) {
            Social.alert(this, 4200 + Math.abs(from.hashCode() % 100), from + " nudged you 👉",
                    Guilt.friendLine(this, "nudge", from), FriendsActivity.class);
        } else if ("goal".equals(type) && Prefs.friendAlerts(this)) {
            Social.alert(this, 4300 + Math.abs(from.hashCode() % 100), from + " crossed their goal 🚨",
                    Guilt.friendLine(this, "friend_goal", from), FriendsActivity.class);
        }
    }
}
