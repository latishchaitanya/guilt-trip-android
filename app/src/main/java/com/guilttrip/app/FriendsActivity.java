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
    private List<Board.Entry> boardEntries = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        screen = new FriendsScreen(this, actions);
        setContentView(screen.view());
        st.available = Online.available(this);
        st.on = Online.on(this);
        st.emptyRoast = Guilt.friendLine(this, "friends_empty", null);
        render();
        if (st.on) {
            Social.syncSoon(this, 10 * 60_000L);   // your latest numbers, before reading everyone's
            Push.saveToken(this);
            reload();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (st.on) render();   // dinner status may have changed
    }

    private void render() {
        st.nick = Prefs.nick(this);
        st.code = FriendCode.pretty(Prefs.myCode(this));
        st.shareGoal = Prefs.shareGoalAlerts(this);
        st.friendAlerts = Prefs.friendAlerts(this);
        st.dinnerLine = Prefs.dinnerId(this).isEmpty() ? null : "You're in one right now · tap to open";
        screen.bind(st);
    }

    private void loadBoard() {
        st.boardLoading = true;
        Social.loadBoard(this, new Online.Done<List<Board.Entry>>() {
            @Override public void ok(List<Board.Entry> all) {
                if (isFinishing()) return;
                boardEntries = all;
                st.boardLoading = false;
                fillBoard();
                render();
            }
            @Override public void fail(String why) {
                if (isFinishing()) return;
                st.boardLoading = false;
                boardEntries = new ArrayList<>();
                fillBoard();
                render();
            }
        });
    }

    private void fillBoard() {
        boolean week = st.boardMode == 1;
        List<Board.Entry> ranked = week ? Board.week(boardEntries) : Board.today(boardEntries);
        int n = Board.ranked(ranked, week);
        st.board = new ArrayList<>();
        for (int i = 0; i < ranked.size(); i++) {
            Board.Entry e = ranked.get(i);
            boolean has = i < n;
            String value, sub;
            int color;
            if (!has) {
                value = "–";
                sub = "No numbers yet";
                color = Ui.FAINT;
            } else if (week) {
                long avg = e.weekAvg();
                value = ScreenTime.format(avg);
                sub = "avg a day · " + e.weekDays + (e.weekDays == 1 ? " day" : " days");
                color = Guilt.TIER_COLORS[Guilt.tier(avg, e.goal)];
            } else {
                value = ScreenTime.format(e.today);
                if (e.goal <= 0) sub = "Goal: zero";
                else if (e.today <= e.goal) sub = "Under goal";
                else sub = "Over goal by " + ScreenTime.format(e.today - e.goal);
                if (e.streak >= 2) sub += " · 🔥 " + e.streak + " days";
                color = Guilt.TIER_COLORS[Math.max(0, Math.min(4, e.tier))];
            }
            st.board.add(new FriendsScreen.Row(has ? i + 1 : 0, e.nick, e.me, value, sub, color));
        }
        st.boardRoast = null;
        if (n >= 2) {
            Board.Entry last = ranked.get(n - 1);
            st.boardRoast = last.me ? Guilt.friendLine(this, "board_me_last", null)
                    : Guilt.friendLine(this, "board_last", last.nick);
        } else if (n == 1 && friends.size() > 0) {
            st.boardRoast = "Your friends haven't shared any numbers yet. They need this version of the app.";
        }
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
                loadBoard();
                OverlayService.poke(FriendsActivity.this);
            }
            @Override public void fail(String why) {
                if (isFinishing()) return;
                st.loading = false;
                st.boardLoading = false;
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

        @Override public void onBoardMode(int mode) { st.boardMode = mode; fillBoard(); render(); }
        @Override public void onNudge(int i) { nudge(i); }
        @Override public void onShareGoal(boolean on) { Prefs.setShareGoalAlerts(FriendsActivity.this, on); }
        @Override public void onFriendAlerts(boolean on) { Prefs.setFriendAlerts(FriendsActivity.this, on); }
        @Override public void onDinner() { startActivity(new Intent(FriendsActivity.this, DinnerActivity.class)); }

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
                    loadBoard();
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
                    loadBoard();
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
                            loadBoard();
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

    private void nudge(int i) {
        if (i < 0 || i >= friends.size()) return;
        Online.Friend f = friends.get(i);
        say("Nudging " + f.nick + "…", false);
        render();
        Push.send(this, "nudge", f.uid, new Online.Done<String>() {
            @Override public void ok(String m) { say("Nudged " + f.nick + ". They'll get a roast from you 👉", false); render(); }
            @Override public void fail(String why) { say(why, true); render(); }
        });
    }

    private AlertDialog.Builder dialog() {
        return new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert);
    }
}
