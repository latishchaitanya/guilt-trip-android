package com.guilttrip.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import com.guilttrip.app.ui.FriendsScreen;
import com.guilttrip.app.ui.Ui;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Friends: off by default. Turning it on signs in anonymously with a nickname. */
public class FriendsActivity extends Activity {

    public static final String PRIVACY_URL =
            "https://github.com/latishchaitanya/guilt-trip-android/blob/main/docs/PRIVACY.md";

    private FriendsScreen screen;
    private final FriendsScreen.State st = new FriendsScreen.State();
    private List<Online.Friend> friends = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        screen = new FriendsScreen(this, actions);
        setContentView(screen.view());
        st.available = Online.available(this);
        st.on = Online.on(this);
        st.emptyRoast = Guilt.friendLine(this, "friends_empty", null);
        render();
        if (st.on) reload();
    }

    private void render() {
        st.nick = Prefs.nick(this);
        st.code = FriendCode.pretty(Prefs.myCode(this));
        screen.bind(st);
    }

    private void say(String msg, boolean bad) {
        st.message = msg;
        st.messageBad = bad;
    }

    private void reload() {
        st.loading = true;
        render();
        Online.loadFriends(this, new Online.Done<List<Online.Friend>>() {
            @Override public void ok(List<Online.Friend> list) {
                if (isFinishing()) return;
                friends = list;
                st.loading = false;
                fillList();
                render();
                OverlayService.poke(FriendsActivity.this);
            }
            @Override public void fail(String why) {
                if (isFinishing()) return;
                st.loading = false;
                say(why, true);
                render();
            }
        });
    }

    private void fillList() {
        st.names = new ArrayList<>();
        st.since = new ArrayList<>();
        SimpleDateFormat df = new SimpleDateFormat("d MMM yyyy", Locale.getDefault());
        for (Online.Friend f : friends) {
            st.names.add(f.nick);
            st.since.add(f.since > 0 ? "Friends since " + df.format(new Date(f.since)) : "Friend");
        }
    }

    private final FriendsScreen.Actions actions = new FriendsScreen.Actions() {
        @Override public void onBack() { finish(); }

        @Override public void onTurnOn(String nick) {
            if (FriendCode.cleanNick(nick).isEmpty()) {
                say("Pick a nickname first. Your friends will see it.", true);
                render();
                return;
            }
            st.busy = "Turning on…";
            say(null, false);
            render();
            Online.turnOn(FriendsActivity.this, nick, new Online.Done<String>() {
                @Override public void ok(String code) {
                    st.busy = null;
                    st.on = true;
                    friends = new ArrayList<>();
                    fillList();
                    say("You're in. Share your code so friends can add you.", false);
                    render();
                    OverlayService.poke(FriendsActivity.this);
                }
                @Override public void fail(String why) {
                    st.busy = null;
                    say(why, true);
                    render();
                }
            });
        }

        @Override public void onShareCode() {
            String code = FriendCode.pretty(Prefs.myCode(FriendsActivity.this));
            String text = "Add me on Guilt Trip, the app that roasts your screen time 🔥\n"
                    + "Get it: https://github.com/latishchaitanya/guilt-trip-android\n"
                    + "My friend code: " + code.replace(" ", "");
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(send, "Share your friend code"));
        }

        @Override public void onNewCode() {
            dialog().setTitle("Get a new code?")
                    .setMessage("Your old code stops working, so no one new can add you with it. Friends you already have stay.")
                    .setPositiveButton("New code", (d, w) -> {
                        st.busy = "Wait…";
                        render();
                        Online.newCode(FriendsActivity.this, new Online.Done<String>() {
                            @Override public void ok(String code) { st.busy = null; say("New code ready. The old one is dead.", false); render(); }
                            @Override public void fail(String why) { st.busy = null; say(why, true); render(); }
                        });
                    })
                    .setNegativeButton("Cancel", null).show();
        }

        @Override public void onAdd(String code) {
            if (st.busy != null) return;
            st.busy = "Adding…";
            say(null, false);
            render();
            Online.addFriend(FriendsActivity.this, code, new Online.Done<Online.Friend>() {
                @Override public void ok(Online.Friend f) {
                    st.busy = null;
                    friends.add(f);
                    java.util.Collections.sort(friends, (x, y) -> x.nick.compareToIgnoreCase(y.nick));
                    fillList();
                    screen.clearCode();
                    say(Guilt.friendLine(FriendsActivity.this, "friend_added", f.nick), false);
                    render();
                    OverlayService.poke(FriendsActivity.this);
                }
                @Override public void fail(String why) {
                    st.busy = null;
                    say(why, true);
                    render();
                }
            });
        }

        @Override public void onRemove(int i) {
            if (i < 0 || i >= friends.size()) return;
            Online.Friend f = friends.get(i);
            dialog().setTitle("Remove " + f.nick + "?")
                    .setMessage("You'll disappear from each other's lists. They can add you again with your code.")
                    .setPositiveButton("Remove", (d, w) -> Online.removeFriend(FriendsActivity.this, f.uid, new Online.Done<Void>() {
                        @Override public void ok(Void v) {
                            friends.remove(f);
                            fillList();
                            say(f.nick + " removed.", false);
                            render();
                            OverlayService.poke(FriendsActivity.this);
                        }
                        @Override public void fail(String why) { say(why, true); render(); }
                    }))
                    .setNegativeButton("Cancel", null).show();
        }

        @Override public void onEditNick() {
            EditText e = new EditText(FriendsActivity.this);
            e.setText(Prefs.nick(FriendsActivity.this));
            e.setSingleLine(true);
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(20)});
            e.setSelection(e.getText().length());
            FrameLayout box = new FrameLayout(FriendsActivity.this);
            int p = Ui.dp(FriendsActivity.this, 20);
            box.setPadding(p, p / 2, p, 0);
            box.addView(e);
            dialog().setTitle("Your nickname").setView(box)
                    .setPositiveButton("Save", (d, w) -> Online.setNick(FriendsActivity.this, e.getText().toString(), new Online.Done<String>() {
                        @Override public void ok(String n) { say("Your friends now see you as " + n + ".", false); render(); }
                        @Override public void fail(String why) { say(why, true); render(); }
                    }))
                    .setNegativeButton("Cancel", null).show();
        }

        @Override public void onPrivacy() {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL)));
            } catch (Exception e) {
                Toast.makeText(FriendsActivity.this, "Couldn't open the browser", Toast.LENGTH_SHORT).show();
            }
        }

        @Override public void onDelete() {
            dialog().setTitle("Turn off Friends?")
                    .setMessage("This deletes your nickname, code and friendships from the server, and removes you from your friends' lists. It can't be undone.")
                    .setPositiveButton("Delete everything", (d, w) -> {
                        st.busy = "Deleting…";
                        render();
                        Online.deleteEverything(FriendsActivity.this, new Online.Done<Void>() {
                            @Override public void ok(Void v) {
                                st.busy = null;
                                st.on = false;
                                friends = new ArrayList<>();
                                fillList();
                                say("Done. Everything about you is gone from the server.", false);
                                render();
                                OverlayService.poke(FriendsActivity.this);
                            }
                            @Override public void fail(String why) { st.busy = null; say(why, true); render(); }
                        });
                    })
                    .setNegativeButton("Cancel", null).show();
        }
    };

    private AlertDialog.Builder dialog() {
        return new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert);
    }
}
