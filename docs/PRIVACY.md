# Guilt Trip privacy policy

*Last updated: 22 December 2026 (v0.7a)*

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

From the next update (v0.7b) the app will also share **your daily total screen time, unlock count, roast tier, goal and streak** with your friends. It will never share which apps you used.

### Who you share with

Anyone you give your friend code to can add you as a friend, and friendships work both ways. If a code gets passed around, tap **New code** on the Friends screen. The old code stops working; friends you already have stay. You can remove any friend at any time.

### How it's protected

Data is sent over encrypted connections (HTTPS) and stored by Google Firebase (Cloud Firestore). Database rules, [published in this repository](../backend/firestore.rules) and tested automatically, make sure that:

- only you can change your own data;
- only your friends can read your nickname and totals;
- no one can list users or friend codes;
- app names and anything not in the list above are refused by the server.

### Deleting your data

On the Friends screen, tap **Turn off and delete my data**. This immediately deletes your nickname, friend code, friendships (on both sides), any daily totals and your anonymous account. Uninstalling the app without doing this leaves your nickname and friendships on the server; to have them removed, open an issue (below) with your friend code.

## Services used

- **Google Firebase** (Authentication and Cloud Firestore), only while Friends is on. See [Firebase's privacy information](https://firebase.google.com/support/privacy).

## Children

Guilt Trip is not aimed at children under 13 and does not knowingly collect data from them.

## Changes

Changes to this policy are made in this file, so the full history is public on GitHub. The date at the top shows the latest change.

## Contact

Questions or deletion requests: [open an issue](https://github.com/latishchaitanya/guilt-trip-android/issues/new) on GitHub.
