<div align="center">

<img src="docs/hero.svg" alt="Guilt Trip: a pill under the status bar that roasts your screen time" width="100%"/>

# Guilt Trip 📱🔥

**A tiny pill under your status bar that roasts you for your screen time.**
In English, Tenglish or Hinglish. A new roast every minute. Harsher the longer you scroll.

![Android 8+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Version](https://img.shields.io/badge/version-0.7-ff5a4e)
![Roasts](https://img.shields.io/badge/roasts-1584-8e44ad)
![Languages](https://img.shields.io/badge/languages-English%20%C2%B7%20Tenglish%20%C2%B7%20Hinglish-orange)
![Offline by default](https://img.shields.io/badge/online-only%20if%20you%20turn%20on%20Friends-2ea44f)
![APK size](https://img.shields.io/badge/APK-~2.1%20MB-blue)
![License: MIT](https://img.shields.io/badge/license-MIT-lightgrey)
[![Build](https://github.com/latishchaitanya/guilt-trip-android/actions/workflows/build.yml/badge.svg)](https://github.com/latishchaitanya/guilt-trip-android/actions/workflows/build.yml)

<br/>

<a href="https://github.com/latishchaitanya/guilt-trip-android/raw/main/download/GuiltTrip.apk"><img src="https://img.shields.io/badge/Download%20APK-v0.7-ff5a4e?style=for-the-badge&logo=android&logoColor=white" alt="Download APK"/></a>

<br/><br/>

*"2h 15m. Goal ne divorce maang liya."*  ·  *"Amma ki call cheyyadaniki time ledu, kani phone ki 3h undha?"*  ·  *"Your thumbs filed a complaint."*

</div>

---

## 📚 Contents

- [Screenshots](#-screenshots)
- [What it does](#-what-it-does)
- [Pick your poison: tones and levels](#-pick-your-poison-tones-and-levels)
- [Roast samples](#-roast-samples)
- [Install](#-install)
- [Permissions, explained](#-permissions-explained)
- [Privacy](#-privacy)
- [Battery](#-battery)
- [How it works](#%EF%B8%8F-how-it-works)
- [Build from source](#%EF%B8%8F-build-from-source)
- [Add or fix roasts](#%EF%B8%8F-add-or-fix-roasts)
- [Roadmap](#%EF%B8%8F-roadmap)
- [FAQ](#-faq)
- [Version history](#-version-history)
- [License](#-license)

---

## 📸 Screenshots

<img src="docs/showcase.png" alt="Setup, dashboard, zero-goal mode and the allow-list screen" width="100%"/>

**New in v0.4**

<img src="docs/showcase-v04.png" alt="The Are you sure screen, the shareable roast card, the phone-down challenge and app limits" width="100%"/>

**New in v0.7: Friends, leaderboard and the dinner challenge**

<img src="docs/showcase-v07.png" alt="The leaderboard on the Friends screen, the dinner challenge lobby with its QR code, the live game, and the result" width="100%"/>

<details>
<summary><b>See the whole dashboard</b></summary>
<br/>
<div align="center"><img src="docs/screenshots/dashboard-full.png" width="320"/></div>
</details>

---

## ✨ What it does

| | Feature | Details |
|---|---|---|
| 💊 | **The pill** | Sits just under the status bar, over every app. Never blocks your taps. |
| 🔁 | **Fresh roast every minute** | Or every 30 s / 2 min / 5 min. Lines are never repeated until the pool runs out. |
| 🗣️ | **3 languages** | English, Tenglish and Hinglish. 528 roasts each. |
| 🌶️ | **4 tones** | Gentle → Honest → Savage → **Pro Max**. |
| 🎨 | **5 levels** | Colour and harshness climb as you go past your daily goal. |
| 0️⃣ | **Zero-goal mode** | Set your goal to zero and every minute gets roasted, with its own set of lines. |
| 🌀 | **Doomscroll detector** | 20 minutes nonstop on one app? *"26m of nonstop Reels. Blink."* Again every 10 minutes. |
| ⏱️ | **App limits** | Give Instagram 45 min a day. Go over and it gets its own roasts. |
| ✋ | **"Are you sure?" screen** | Once you're over your goal (or an app's limit), opening Instagram, YouTube & co. shows a full-screen pause first. "Open anyway" unlocks after 5 seconds. |
| ⏳ | **Phone-down challenge** | Pick 15 min, 30 min or 1 hour and lock your phone. Unlock early and you get roasted; make it and you get bragging rights. |
| 📸 | **Shareable roast card** | A story-sized image of your day and your roast, for WhatsApp status and Instagram stories. |
| 🎯 | **Goal coach** | Looks at your last 7 days and suggests a realistic goal, 10% under your average. |
| 📊 | **Today by hour** | A bar chart of your day, with your worst hour called out. |
| 🌙 | **Bedtime mode** | After your bedtime, every minute counts double and the roasts get sleepy. |
| 🤫 | **Quiet hours** | No pill during work or class hours, on weekdays or every day. |
| ☀️ | **Morning recap** | At your first unlock: *"Yesterday: 4h 10m, and YouTube got most of it. Today, take it back."* |
| 📅 | **Weekly report card** | Sunday at 10 pm: the week's grade, best and worst day, top app, and the trend vs last week. |
| 🏅 | **Achievements** | 12 badges, from "Early bird" to "Monk mode". |
| 🧩 | **Home-screen widget** | Today's ring, your streak and the current roast. |
| 🔊 | **Roasts out loud** | Your phone reads the roast aloud at key moments (off by default). |
| 👥 | **Friends** *(new, optional)* | Pick a nickname, share your 6-letter code, add friends by theirs. Off until you turn it on; turning it off deletes you from the server. |
| 🏆 | **Leaderboard** *(new)* | You and your friends, ranked by least screen time, today and this week. Last place gets roasted. A Sunday-night results notification. |
| 👉 | **Nudges and goal alerts** *(new)* | Nudge a friend and their phone roasts them in *their* language. Friends get a ping when you cross your goal (switchable). |
| 🍽️ | **Dinner challenge** *(new)* | Everyone at the table scans the host's QR code, phones go down, first to unlock pays the bill (or whatever you bet). Works on bad restaurant signal. |
| 🐞 | **Report a problem / Suggest a roast** | Opens GitHub with your phone details filled in. |
| 💓 | **Escalating pill** | A buzz when you cross your goal, a longer one at double, and the pill blinks when a harsh roast lands. |
| 🎯 | **App-specific roasts** | Instagram, YouTube, WhatsApp, Facebook, Snapchat, X, Netflix/Hotstar/Prime/JioCinema, and games. |
| 🔓 | **Unlock counter** | *"87 unlocks. Your fridge gets opened less."* |
| 🎬 | **Real-world equivalents** | *"5h. That's 2 full movies. With interval."* |
| 🔥 | **Streaks** | Days in a row under your goal, and a special roast when you break one. |
| 📝 | **Nightly report card** | A grade from A to F at 10 pm, with your worst app of the day. |
| ✅ | **Allow-list** | Calls, Maps, music (Amazon Music, Spotify, JioSaavn…) and UPI apps don't count. |
| 🙈 | **Knows when to hide** | Screen off, lock screen, landscape, full-screen videos and games. Or snooze it for 15 min. |
| 🎚️ | **Only when over goal** | Optional: keep the pill hidden until you've earned it. |

---

## 🌶️ Pick your poison: tones and levels

**Tones** (you choose)

| Gentle 🌱 | Honest 🪞 | Savage 🔪 | Pro Max 🔥 |
|---|---|---|---|
| Kind nudges and stretch breaks | Facts, delivered dryly | Mean, but funny | Brutal. No swearing, no low blows, just painfully true |

**Levels** (your screen time decides; with a **zero goal** they follow actual time: under 15 min, 15–45 min, 45 min–1.5 h, 1.5–3 h, 3 h+)

| Level | When | Pill colour |
|:-:|---|:-:|
| 1 | Under half your goal | ![](https://img.shields.io/badge/-%20%20%20%20%20%20-1B5E20) green |
| 2 | Half to full goal | ![](https://img.shields.io/badge/-%20%20%20%20%20%20-8D6E00) amber |
| 3 | Up to 1.5× your goal | ![](https://img.shields.io/badge/-%20%20%20%20%20%20-D84315) orange |
| 4 | 1.5× to 2× | ![](https://img.shields.io/badge/-%20%20%20%20%20%20-C62828) red |
| 5 | More than double | ![](https://img.shields.io/badge/-%20%20%20%20%20%20-6A1B9A) purple |

---

## 🗣️ Roast samples

Click a language to expand.

<details>
<summary><b>English</b></summary>

| Level | Gentle | Savage | Pro Max |
|:-:|---|---|---|
| 1 | *Only 25m. Your eyes say thank you.* | *25m. Don't get cocky.* | *Only 25m? Is your phone dead or are you sick?* |
| 2 | *1h 30m on screen. A glass of water sounds nice.* | *1h 30m. Instagram doesn't love you back.* | *1h 30m. The algorithm knows you better than your mother.* |
| 3 | *20m over. A short walk might feel good.* | *2h 20m. Discipline left the chat.* | *2h 20m. Your goal called. It wants a divorce.* |
| 4 | *3h 10m. How about some fresh air?* | *3h 10m. Your thumbs filed a complaint.* | *3h 10m. A sloth gets more done than you.* |
| 5 | *4h 40m today. The world outside misses you.* | *4h 40m. Your screen should charge you rent.* | *4h 40m. Archaeologists will find you still scrolling.* |

</details>

<details>
<summary><b>Tenglish</b></summary>

| Level | Gentle | Savage | Pro Max |
|:-:|---|---|---|
| 1 | *Ivvala 25m matrame. Super!* | *25m. Ekkuva happy avvaku ra.* | *Only 25m? Phone dead aa, leka neeku fever aa?* |
| 2 | *1h 30m screen meeda. Oka glass water tagu.* | *1h 30m. Instagram ninnu thirigi love cheyyadu ra.* | *1h 30m. Amma kanna algorithm ki ninnu baga telusu.* |
| 3 | *20m ekkuva ayindi. Konchem nadavu, bagunttundi.* | *2h 20m. Pakkana. Pettu. Ra.* | *2h 20m. Nee goal divorce adugutondi ra.* |
| 4 | *3h 10m. Bayataki velli fresh air teesko.* | *3h 10m. Nee thumbs complaint ichayi.* | *Ee screen time ni marks ga techukunte, eepatiki doctor ayyevadivi.* |
| 5 | *4h 40m ayindi. Bayata prapancham ninnu miss avtondi.* | *4h 40m. Ekkado oka book edustondi.* | *2h 40m ekkuva. Nee life buffering lo undi. Please wait.* |

</details>

<details>
<summary><b>Hinglish</b></summary>

| Level | Gentle | Savage | Pro Max |
|:-:|---|---|---|
| 1 | *Aaj sirf 25m. Badhiya!* | *25m. Zyada khush mat ho.* | *Sirf 25m? Phone dead hai ya bukhaar hai?* |
| 2 | *1h 30m screen pe. Ek glass paani pi lo.* | *1h 30m. Instagram tumse pyaar nahi karta.* | *1h 30m. Algorithm tumhe mummy se better jaanta hai.* |
| 3 | *20m zyada. Thoda tehel lo, accha lagega.* | *2h 20m. Rakh. Do. Phone.* | *2h 20m. Goal ne divorce maang liya.* |
| 4 | *3h 10m. Bahar jaake fresh hawa lo.* | *3h 10m. Thumbs ne complaint file ki hai.* | *Itna time padhai mein lagaya hota toh IAS ban jaate.* |
| 5 | *4h 40m ho gaye. Bahar ki duniya tumhe miss kar rahi hai.* | *4h 40m. Kahin ek kitaab ro rahi hai.* | *4h 40m. Aaj dhoop se zyada ads dekhe.* |

</details>

<details>
<summary><b>🎯 Bonus roasts</b> (doomscrolling, app limits, challenges, late night, unlocks, streaks, report card)</summary>

| Trigger | Example |
|---|---|
| Zero goal, 1h 10m used | *Goal: zero. Reality: 1h 10m. Bade sapne the.* |
| Nothing used yet today | *Clean so far. I'm watching.* |
| 20+ min nonstop on Instagram | *26m of nonstop Reels. Blink.* |
| Over an app's limit | *You gave YouTube 45m. It took 1h 10m.* |
| Quit a challenge early | *You lasted 12m of a 30m challenge. Weak.* |
| Finished a challenge | *30m phone-free. Who even are you?* |
| "Are you sure?" screen | *Open Instagram and lose another hour? Bold.* |
| Top app is Instagram (20+ min) | *1h 10m of Reels. Your attention span just packed its bags.* |
| Top app is YouTube | *50m on YouTube. Autoplay is not a life plan.* |
| Top app is WhatsApp | *40m on WhatsApp. Forwarding good-morning messages isn't a job.* |
| A game | *2h of gaming. Your rank went up. Your life didn't.* |
| 11 pm – 5 am | *Sleep is free. You're still scrolling.* |
| 5 – 9 am | *Phone before breakfast? Bold.* |
| 30+ unlocks | *64 unlocks. Separation anxiety, but for a phone.* |
| 1 h+ total | *3h. You could've read 90 pages. You read captions.* |
| Streak going | *4 days clean. One bad scroll and it's gone.* |
| Streak broken | *You threw away a 5-day streak for this?* |
| 10 pm report, grade F | *F. Phone wins. You lose.* |

</details>

---

## 📲 Install

> Guilt Trip isn't on the Play Store yet, so it's installed from an APK file.

1. **[Download the APK](https://github.com/latishchaitanya/guilt-trip-android/raw/main/download/GuiltTrip.apk)** on your phone (it's also in the [`download/`](download/) folder of this repo).
2. **Open it** and allow installing from that source when Android asks.
3. **Open Guilt Trip** and tap through the setup steps (see [permissions](#-permissions-explained)).
4. Pick your **language**, **tone** and **daily goal** (anything from zero to 6 hours).
5. Tap **Start the guilt**. 🔥

<details>
<summary><b>"Usage access" is greyed out?</b></summary>

Newer Android versions block some settings for apps installed outside the Play Store.
Go to **Settings › Apps › Guilt Trip › ⋮ (top right) › Allow restricted settings**, then try again.
</details>

<details>
<summary><b>Updating from an older version</b></summary>

Just install the new APK over the old one. Settings and permissions are kept, and from v0.3 the pill restarts by itself after an update.
</details>

---

## 🔐 Permissions, explained

| Permission | Why it's needed |
|---|---|
| **Usage access** | To read *how long* apps were open today. It can't see what's inside them. |
| **Display over other apps** | To draw the pill on top of whatever you're using. |
| **Notifications** | Android requires a small notification for anything that keeps running. It also carries the *Hide 15 min* button and the nightly report card. |
| **Run in the background** | Stops the battery saver from quietly killing the pill. |
| **Brand autostart** *(Xiaomi, Samsung, Oppo, Realme, OnePlus, Vivo)* | These phones have an extra battery killer. The app opens the right screen for you. |
| **Start at boot** | Brings the pill back after a restart, if it was on. |
| **Vibrate** | The buzz when you cross your goal (can be turned off). |
| **Internet** *(v0.7+)* | Only used if you turn on **Friends**. With Friends off, the app never connects to anything. |

---

## 🔒 Privacy

- **Offline by default.** Your screen time, the apps you use, streaks and settings stay on your phone.
- **Friends is optional** and off until you turn it on. Then it stores a nickname, a friend code, your friends list and each day's totals (for the leaderboard). **Which apps you use never leaves your phone.**
- **No email, phone number or contacts.** Friends uses an anonymous account.
- **Turning Friends off deletes everything about you from the server**, including your place in your friends' lists.
- No analytics, no ads, no trackers. The server's [security rules](backend/firestore.rules) are public and tested on every change.
- Full details: [privacy policy](docs/PRIVACY.md).

---

## 🔋 Battery

Guilt Trip was built to be the lightest app on your phone:

- 😴 **Screen off or locked = zero work.** The timer only runs while the phone is unlocked.
- ➕ **Counts only what's new.** Each 30-second update reads the last 30 seconds, not the whole day.
- 🧠 **Remembers instead of re-checking.** App names, your home screen and past days are cached.
- 🖌️ **Redraws only when the text changes.**
- 👀 **Watches app switches closely only when it matters.** Every 2 seconds while you're over your goal or an app's limit (for the "Are you sure?" screen), every 30 seconds otherwise.
- 📦 **~2.1 MB APK.** Almost all of that is the Firebase library for Friends, which does nothing until you turn Friends on.
- 📡 **Friends sync is light.** Today's numbers go up a few times a day (every 3 hours, or when your level changes), not every minute.

---

## ⚙️ How it works

```mermaid
flowchart LR
    U([📱 Phone unlocked]) --> T[⏱️ Every 30 s:<br/>read new usage events]
    T --> C[📊 Today's total,<br/>top app, unlocks]
    C --> L{How far past<br/>your goal?}
    L -->|level 1–5| P[🎲 Pick a roast<br/>language · tone · level ·<br/>app · time of day · streak]
    P --> D{Text changed?}
    D -->|yes| R[💊 Redraw the pill]
    D -->|no| S[Do nothing]
    O([🔒 Screen off / locked]) --> Z[😴 Everything stops]
    F([🎬 Full screen / landscape]) --> H[🙈 Pill hides]
    N([🌙 10 pm]) --> G[📝 Report card A–F]
```

<details>
<summary><b>How a roast is chosen</b></summary>

Every rotation period (default 1 minute) the app builds a set of pools and picks one by weight:

| Pool | When it's eligible | Weight |
|---|---|:-:|
| Phone-down challenge | Challenge armed, just won or just lost | takes over the pill |
| App over its limit | The app on screen is over its daily limit | 12 |
| Doomscroll | Same app open 20+ min nonstop | 9 + 9 |
| Level lines | Always | 6 |
| Late night | 11 pm – 5 am | 4 |
| Morning | 5 am – 9 am | 3 |
| App roast | Top app has 20+ min and you're past level 1 | 3 |
| Streak broken | You had a 2+ day streak and are over goal today | 3 |
| Unlocks | 30+ unlocks today | 2 |
| Friends | Friends on, with 1+ friend, and 1 min+ today | 2 |
| Real-world equivalents | 1 h+ today | 2 |
| Streak going | 2+ day streak and still under goal | 2 |

Then it picks a random line from that pool, skipping the last 40 shown.
Gentle/Honest use the *mild* version of the bonus pools; Savage/Pro Max use the *harsh* one.
</details>

<details>
<summary><b>How the report card is graded</b></summary>

| Grade | Screen time vs goal |
|:-:|---|
| **A** | ≤ 75% (zero goal: ≤ 30 min) |
| **B** | ≤ 100% (zero goal: ≤ 1 h) |
| **C** | ≤ 125% (zero goal: ≤ 2 h) |
| **D** | ≤ 150% (zero goal: ≤ 3 h) |
| **F** | more than 150% (zero goal: over 3 h) |
</details>

<details>
<summary><b>Project structure</b></summary>

```
app/src/main/
├── assets/roasts/
│   ├── en.json            English roasts
│   ├── te.json            Tenglish
│   └── hi.json            Hinglish
├── java/com/guilttrip/app/
│   ├── ui/                    Design system and screens
│   │   ├── Ui.java                Colours, type, cards, buttons
│   │   ├── DashboardScreen.java   Main screen
│   │   ├── SetupScreen.java       First-run permissions
│   │   ├── AllowListScreen.java   Apps that don't count
│   │   ├── RingView.java          Progress ring
│   │   └── Segmented.java         Segmented control
│   │   ├── GateScreen.java        "Are you sure?" screen
│   │   ├── LimitsScreen.java      App limits
│   │   └── ShareCard.java         Draws the shareable roast card
│   ├── MainActivity.java      Switches between setup and dashboard
│   ├── AppLimitsActivity.java Per-app daily limits
│   ├── Challenge.java         Phone-down challenge
│   ├── Share.java             Share sheet + private file provider for the card
│   ├── AllowListActivity.java Apps that don't count
│   ├── OverlayService.java    The pill: draws, hides, updates every 30 s
│   ├── ScreenTime.java        Reads usage, caches, streak history
│   ├── UsageCounter.java      Pure counting logic (testable)
│   ├── RoastPicker.java       Pure roast-picking logic (testable)
│   ├── RoastBook.java         One language's roasts in memory
│   ├── Guilt.java             Loads roast files, gathers today's facts
│   ├── ReportReceiver.java    10 pm report card
│   ├── BootReceiver.java      Restart after reboot / update
│   ├── KeepAlive.java         Battery-saver exemptions per brand
│   └── Prefs.java             Settings
└── AndroidManifest.xml
```
</details>

---

## 🛠️ Build from source

Requirements: JDK 17+ and the Android SDK (platform 34). The only libraries are Firebase Auth and Firestore, for the optional Friends feature.

Friends needs a Firebase config file, `app/google-services.json`, which isn't in git. Without it the app still builds and works; the Friends screen just says it isn't in this build. The backend (security rules, tests, deploy) lives in [`backend/`](backend/).

```bash
git clone https://github.com/latishchaitanya/guilt-trip-android.git
cd guilt-trip-android
echo "sdk.dir=/path/to/Android/sdk" > local.properties
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

Or open the folder in **Android Studio** and press ▶️.

**Screenshots** of every screen are rendered without an emulator using [Paparazzi](https://github.com/cashapp/paparazzi):

```bash
./gradlew recordPaparazziRelease   # images land in app/src/test/snapshots/images
```

<details>
<summary><b>Signing</b></summary>

The signing key is **not** in this repo. To build APKs that install over existing test builds, put these two files in `app/`:

- `guilttrip.keystore`
- `keystore.properties`:
  ```properties
  storePassword=...
  keyAlias=...
  keyPassword=...
  ```

Without them, release builds are signed with the debug key (fine for trying it out, but they won't install over a build signed with the real key).
</details>

---

## ✍️ Add or fix roasts

All roasts live in plain JSON, so **no coding is needed**. Edit `app/src/main/assets/roasts/<lang>.json`:

```jsonc
{
  "tiers": {
    "promax": [
      ["level 1 lines…"],
      ["level 2 lines…"],
      ["%o over. Your excuses are buffering.", "…"],   // level 3
      ["…"], ["…"]
    ]
  },
  "apps":   { "instagram": { "mild": ["…"], "harsh": ["%d on Instagram. …"] } },
  "night":  { "mild": ["…"], "harsh": ["…"] }
}
```

Other sections: `zero` (5 levels of mild/harsh lines used when the goal is zero), `clean` (nothing used yet today), `doom` and `doom_apps` (nonstop scrolling), `limit`, `challenge_armed` / `challenge_fail` / `challenge_win`, `gate` and `gate_title_*` ("Are you sure?" screen), `share_text`, `night`, `morning`, `unlocks`, `equiv`, `streak`, `streak_broken`, `report`.

<details>
<summary><b>Placeholders you can use</b></summary>

| Placeholder | Becomes | Example |
|:-:|---|---|
| `%t` | Today's screen time | `3h 10m` |
| `%o` | Time over goal *(levels 3–5 only)* | `1h 10m` |
| `%g` | Daily goal | `2h` |
| `%a` | Most-used app | `Instagram` |
| `%d` | Time in that app *(app roasts)* | `1h 5m` |
| `%u` | Unlocks today | `64` |
| `%s` | Streak days | `4` |
| `%M` / `%E` | Movies (2.5 h) / episodes (45 min) worth | `2` / `4` |
| `%K` / `%P` | Km you could've walked / pages you could've read | `15` / `95` |
| `%G` | Report card grade | `F` |
| `%c` | App on screen right now | `Instagram` |
| `%n` | How long it's been open nonstop | `26m` |
| `%x` / `%l` | Its time today / its daily limit | `1h 10m` / `45m` |
| `%w` / `%h` | How long a challenge lasted / its length | `12m` / `30m` |

Lines whose placeholders don't make sense right now (e.g. `%a` before any app has 5 minutes) are skipped automatically.
</details>

**House rules for roasts:** brutal is fine, but no swear words, no jokes about looks, and nothing about anyone's family honour. Keep them short enough to fit the pill (about 45 characters).

---

## 🗺️ Roadmap

**v0.1 – v0.3** ✅
- [x] The pill, with today's screen time
- [x] Battery-optimised counting, hides in full screen and on the lock screen
- [x] 726 roasts in English, Tenglish and Hinglish, 4 tones, changing every minute
- [x] App roasts, late-night and morning roasts, unlock counter, real-world equivalents
- [x] Streaks and the nightly report card
- [x] Allow-list and "only when over goal"
- [x] Auto-restart after updates, keep-alive on Xiaomi, Samsung, Oppo, Vivo and more
- [x] Production UI: setup screen, dashboard with progress ring, tone cards
- [x] Zero-goal mode with its own roasts

**v0.4** ✅
- [x] 📸 Shareable roast card for WhatsApp status and Instagram stories
- [x] ⏳ Phone-down challenge
- [x] 🌀 Doomscroll detector
- [x] 💓 Escalating pill: blinks when way over, vibrates when you cross your goal
- [x] ✋ "Are you sure?" screen before time-sink apps once you're over
- [x] ⏱️ Per-app limits
- [x] 📜 MIT licence
- [x] 🗣️ 240 new roasts across the three languages

**v0.5** ✅
- [x] 🎯 Goal coach
- [x] 📊 Hour-by-hour chart
- [x] 🌙 Bedtime mode and 🤫 quiet hours
- [x] ☀️ Morning recap and 📅 weekly report card
- [x] 🏅 Achievements
- [x] 🧩 Home-screen widget
- [x] 🔊 Roasts out loud
- [x] 🐞 Report a problem / suggest a roast, with GitHub issue forms
- [x] ⚙️ Automatic builds on every push (GitHub Actions)
- [x] 🗣️ 156 new roasts; "Telugu in English letters" is now called Tenglish

**v0.7** ✅ *friends*
- [x] 👥 Friends: nickname, 6-letter friend code, add and remove friends
- [x] 🔒 Off by default; turning it off deletes your data from the server
- [x] 🛡️ Server security rules, tested automatically (43 checks) and deployed by GitHub Actions
- [x] 📄 Privacy policy
- [x] 🗣️ 120 new roasts: friend roasts on the pill, empty-list and friend-added lines

- [x] 🏆 Leaderboard: today and this week, least screen time wins; Sunday-night results
- [x] 👉 Nudges and "crossed my goal" alerts (push notifications through a Cloudflare worker)
- [x] 🍽️ Dinner challenge: QR join, 15-second countdown, first to unlock pays, works on bad signal
- [x] 🗣️ 240 more roasts: nudges, alerts, leaderboard, dinner

**v0.6** (planned) 💭
- [ ] 🗣️ Tanglish (Tamil) and Kanglish (Kannada)
- [ ] 🌐 A website
- [ ] 👥 Group limits, unlock limit, quick-settings tile

**Later** 💭
- [ ] Play Store release

---

## ❓ FAQ

<details>
<summary><b>Does listening to music count?</b></summary>

No. Only time with an app **on screen** counts. Music with the screen off, or playing behind another app, doesn't count. Music apps are also on the allow-list by default.
</details>

<details>
<summary><b>Will it drain my battery?</b></summary>

It shouldn't. It does nothing while the screen is off or locked, and each update while you're using the phone takes a few milliseconds. See [Battery](#-battery).
</details>

<details>
<summary><b>The pill disappeared after a few hours</b></summary>

Your phone's battery saver probably killed it. Open Guilt Trip and complete setup steps 4 and 5 (run in the background, plus your brand's autostart setting).
</details>

<details>
<summary><b>Does it show over YouTube or games in full screen?</b></summary>

No. It hides in landscape and whenever an app goes full screen, then comes back when you exit.
</details>

<details>
<summary><b>Why doesn't my number match Digital Wellbeing exactly?</b></summary>

Guilt Trip doesn't count your home screen or allow-listed apps, and counts overlapping screens once. Small differences are normal.
</details>

<details>
<summary><b>Can the pill block my taps?</b></summary>

No. Taps go straight through it.
</details>

<details>
<summary><b>How does the challenge know I picked up my phone?</b></summary>

It starts when your screen goes off and ends at your next unlock. Lighting the screen up for a notification doesn't count; unlocking does. A quick unlock within 10 seconds of locking just restarts it.
</details>

<details>
<summary><b>Can I turn off the "Are you sure?" screen or the vibration?</b></summary>

Yes, both are switches under Settings on the main screen, along with the blinking pill.
</details>

<details>
<summary><b>How does the dinner challenge work?</b></summary>

The host opens Friends › Dinner challenge, picks the stake and length, and shows the QR code. Everyone scans it (or types the 6-letter code). The host taps Start; there are 15 seconds to lock phones and put them face down. After that, the first person to unlock pays. Lighting up the screen for a notification, or answering a call, doesn't count; unlocking does. If there's no signal, the unlock time is saved on the phone and sent as soon as it's back online, so the result is still right. Anyone can end it early when the bill arrives. You need Friends turned on, and the pill running.
</details>

<details>
<summary><b>Does it need the internet?</b></summary>

Only for Friends, and only after you turn it on. Everything else works offline. Your friends never see which apps you use.
</details>

<details>
<summary><b>Is there an iPhone version?</b></summary>

Not yet. iOS doesn't let apps draw over other apps, so an iPhone version would have to work differently (for example, through the Dynamic Island).
</details>

<details>
<summary><b>Telugu in Telugu script?</b></summary>

Not yet. Roasts are in Tenglish, the way most people text. Telugu script could be added as another language file.
</details>

---

## 📜 Version history

<details>
<summary><b>v0.7</b> · leaderboard, nudges, goal alerts, dinner challenge</summary>

- Leaderboard on the Friends screen: today and this week (average per day), least screen time wins, last place roasted; Sunday-night results notification
- Daily totals shared with friends a few times a day (numbers only, never app names), with yesterday's final number at midnight
- Push notifications: nudge a friend, "crossed my goal" alerts with on/off switches; sent through a Cloudflare worker that checks friendship and limits nudges to 5 per friend per day
- Dinner challenge: host or join by QR code, stake and length, 15-second countdown, live standings, works offline, result notifications and a shareable result
- 240 new roasts (80 per language)
- Backend: 76 security-rule checks, deployed automatically along with the worker
</details>

<details>
<summary><b>v0.7a</b> · friends, part 1 (online, optional)</summary>

- Friends screen: turn on with a nickname (anonymous account), share your 6-letter code, add friends by theirs, remove them, get a new code
- "Turn off and delete my data" removes everything from the server, on both sides of every friendship
- Backend: Firebase, with security rules tested on every change (43 checks) and deployed automatically
- Privacy policy (docs/PRIVACY.md)
- 120 new roasts (40 per language): friend roasts on the pill, empty friends list, friend added
</details>

<details>
<summary><b>v0.5</b> · habits: coach, bedtime, recap, weekly report, achievements, widget</summary>

- Goal coach, hour-by-hour chart, bedtime mode (counts double), quiet hours
- Morning recap notification, Sunday weekly report card, 12 achievements
- Home-screen widget, roasts out loud (built-in voice), report-a-problem and suggest-a-roast links
- 156 new roasts (52 per language); "Telugu in English letters" renamed Tenglish
</details>

<details>
<summary><b>v0.4</b> · share card, challenges, doomscroll, app limits</summary>

- Shareable roast card (1080×1920) with a "Share my roast" button and a share action on the report card
- Phone-down challenge: 15 min, 30 min or 1 hour, with win/lose notifications and a record
- Doomscroll detector: roasts after 20 minutes nonstop on one app, and every 10 minutes after
- Per-app daily limits with their own roasts
- "Are you sure?" screen before time-sink apps once you're over your goal or an app's limit
- Escalating pill: vibrates at your goal and at double, blinks when a harsh roast lands
- 240 new roasts (80 per language), including fresh lines for every tone and level
- MIT licence
</details>

<details>
<summary><b>v0.3.1</b> · new design, zero-goal mode</summary>

- Redesigned app: first-run setup screen, dashboard with progress ring, stat tiles, tone cards, grouped settings
- Daily goal can now be set to zero, with its own roasts in all three languages
- "Nothing yet" roasts for the start of the day (never shows "0m")
- Screenshot tests with Paparazzi
</details>

<details>
<summary><b>v0.3</b> · roasts, languages, streaks, report card</summary>

- English, Tenglish and Hinglish, 242 roasts each
- Pro Max tone; roast changes every 30 s / 1 / 2 / 5 min
- App-specific, late-night, morning, unlock, equivalent and streak roasts
- Unlock counter, streaks, nightly report card (A–F)
- Allow-list, "only when over goal"
- Auto-restart after updates, battery-saver exemptions per brand
</details>

<details>
<summary><b>v0.2</b> · battery optimisation</summary>

- Only works while unlocked; reads only new events; caches lookups
- Redraws only on change; hides in landscape and full screen
</details>

<details>
<summary><b>v0.1</b> · first version</summary>

- The pill, today's screen time, 3 tones, daily goal, snooze
</details>

---

## 📄 License

[MIT](LICENSE) © latishchaitanya. Use it, change it, share it; just keep the licence notice.

---

<div align="center">

Made with guilt in India 🇮🇳 · *Now put your phone down.*

</div>
