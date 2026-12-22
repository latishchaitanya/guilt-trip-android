# Guilt Trip privacy policy

*Last updated: 22 December 2026 (v0.7)*

Guilt Trip is an open-source Android app that shows your own screen time in a small pill at the top of your screen and roasts you about it. This page says what the app stores, where, and who can see it.

## The short version

- **By default, nothing leaves your phone.** Screen time, the apps you use, your roasts, goals and settings all stay on your device.
- **Friends is optional and off until you turn it on.** Only then does the app use the internet.
- **Which apps you use never leaves your phone,** not even with Friends on.
- **No ads, no analytics, no tracking, no selling data.**
- **Turning Friends off deletes everything about you from the server,** straight away.

## On your phone (always)

The app reads your phone's usage statistics (with the *Usage access* permission you grant) to count your screen time, unlocks and the app you are using. It keeps these on your phone only, in the app's private storage, to show the pill, the dashboard, the nightly report and the weekly report. Uninstalling the app removes them.

## Online, only if you turn on Friends

Friends lets you add people with a 6-letter friend code. When you turn it on, the app creates an account with **Firebase** (a Google service) and stores:

| What | Why | Who can see it |
|---|---|---|
| A random account ID | To know which data is yours. It is anonymous: no email, phone number, name or contacts | Only the server |
| The nickname you choose | So friends know who you are | You and your friends |
| Your friend code | So people you give it to can add you | Anyone who has the code can look up the account it belongs to and add you |
| Your language setting | For roasts in the right language (later versions) | You and your friends |
| Your friends list, with the date you became friends | So friendships work both ways | You and that friend |
| Each day's **total screen time, unlock count, roast tier, goal and streak** (numbers only) | For the leaderboard. Sent a few times a day, and when your level changes | You and your friends |
| A push notification address for this phone | So friends' nudges and alerts reach you | Only you and the push server |
| Dinner challenges you join: your nickname and, if you unlock during the game, the time you did | To run the game and show who lost | The people in that challenge |

**Which apps you used is never sent,** not even to the leaderboard.

### Push notifications

Nudges and "crossed my goal" alerts go through a small server program, the *push worker*, run on **Cloudflare Workers**. Its code is [public](../backend/worker/src/index.js). For each request it checks that you are signed in and that you and the other person are friends, counts how many nudges you've sent today (to limit spam), and asks Firebase Cloud Messaging to deliver a short message containing only the type of alert and your nickname. It does not keep any other record. The "Tell friends when I cross my goal" and "Alerts from friends" switches on the Friends screen turn these off.

### Who you share with

Anyone you give your friend code to can add you as a friend, and friendships work both ways. If a code gets passed around, tap **New code** on the Friends screen. The old code stops working; friends you already have stay. You can remove any friend at any time.

### How it's protected

Data is sent over encrypted connections (HTTPS) and stored by Google Firebase (Cloud Firestore). Database rules, [published in this repository](../backend/firestore.rules) and tested automatically, make sure that:

- only you can change your own data;
- only your friends can read your nickname and totals;
- no one can list users or friend codes;
- only the people in a dinner challenge can see who's in it;
- app names and anything not in the list above are refused by the server.

### Deleting your data

On the Friends screen, tap **Turn off and delete my data**. This immediately deletes your nickname, friend code, friendships (on both sides), daily totals, push address, your entries in dinner challenges you joined from this phone, and your anonymous account. (Daily nudge counters kept by the push server hold only an account ID and a number, and are not tied to anything once your account is gone.) Uninstalling the app without doing this leaves your nickname and friendships on the server; to have them removed, open an issue (below) with your friend code.

## Services used

- **Google Firebase** (Authentication, Cloud Firestore and Cloud Messaging), only while Friends is on. See [Firebase's privacy information](https://firebase.google.com/support/privacy).
- **Cloudflare Workers**, for the push worker described above. See [Cloudflare's privacy policy](https://www.cloudflare.com/privacypolicy/).
- **Google's code scanner** (Google Play services), only when you tap "Scan the host's QR code". It runs on your phone; the app gets only the scanned text.

## Children

Guilt Trip is not aimed at children under 13 and does not knowingly collect data from them.

## Changes

Changes to this policy are made in this file, so the full history is public on GitHub. The date at the top shows the latest change.

## Contact

Questions or deletion requests: [open an issue](https://github.com/latishchaitanya/guilt-trip-android/issues/new) on GitHub.
