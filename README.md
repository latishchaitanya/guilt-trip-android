# Guilt Trip (Android)

Shows a small pill just under the status bar with today's screen time and a guilt
message that gets harsher the further past your daily goal you are.

## v0.3
- Roasts live in `app/src/main/assets/roasts/{en,te,hi}.json` (English, Telugu in English
  letters, Hinglish): 4 tones (gentle/honest/savage/promax) x 5 levels, plus app roasts,
  late-night/morning, unlocks, real-world equivalents, streaks and report-card lines.
  Placeholders: %t total, %o over goal, %g goal, %a top app, %d its time, %u unlocks,
  %s streak days, %M movies, %E episodes, %K km, %P pages, %G grade.
- `RoastPicker` (plain Java) picks a new line every rotation period (default 1 min),
  weighted across pools, skipping the last 40 shown.
- Unlocks = KEYGUARD_HIDDEN usage events. Streak = finished days under goal, cached in
  the "history" prefs. Allow-listed apps are ignored when counting.
- Nightly report card: inexact alarm at 22:00 (`ReportReceiver`).
- Restarts after updates (MY_PACKAGE_REPLACED) and asks for battery-optimisation exemption,
  with brand-specific autostart screens in `KeepAlive`.

## How it works
- `ScreenTime.java`: reads today's foreground time since midnight from `UsageStatsManager`
  events (needs Usage Access). Home screen time isn't counted, and overlapping activities are counted once.
- `Guilt.java`: message lines per tone (Gentle / Honest / Savage) and tier
  (<50%, <100%, <150%, <200%, 200%+ of goal). Edit the `LINES` table to change the copy.
- `OverlayService.java`: foreground service that draws the pill with
  `TYPE_APPLICATION_OVERLAY` (needs "Display over other apps"), refreshes every 30 s,
  pauses when the screen is off, and has a "Hide 15 min" notification action.
  The pill is set to not take touches, with alpha 0.8, so Android 12+ lets taps pass through it.
- `MainActivity.java`: setup screen (permissions, goal slider, tone, on/off). The UI is built in code.
- `BootReceiver.java`: restarts the pill after a reboot if it was on.

## Battery design (v0.2)
- Runs only while the phone is unlocked: screen off or lock screen = timer stopped, pill removed.
- Updates every 30 s, but `ScreenTime` reads only the events since the last update
  (`UsageCounter` keeps running totals); a full recount runs once an hour as a safety net.
- Home-screen apps and app names are looked up once a day and cached.
- The pill and notification are redrawn only when their text changes.
- The pill hides in landscape, and when the status bar is hidden (full-screen video/games),
  detected by an invisible 1x1 overlay listening to window insets.

## Build
Open in Android Studio, or: `./gradlew assembleRelease` (set `sdk.dir` in local.properties).
minSdk 26, targetSdk 34. No third-party dependencies.

The signing key is not in this repo. To build APKs that install over existing test builds,
put `guilttrip.keystore` and a `keystore.properties` file (storePassword, keyAlias,
keyPassword) in `app/`. Without them, release builds are signed with the debug key.

## Before Play Store
Google reviews apps that use Usage Access and overlay permissions. Expect to fill in
a permissions declaration and to justify the `specialUse` foreground service.
