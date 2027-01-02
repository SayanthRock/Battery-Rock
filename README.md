# Battery-Rock

A real battery companion for Android (OPPO / realme / OnePlus and others).
Version 2.0.0 is a complete rewrite: the old app code was removed entirely.

## Honest by design

- Every number is **real device data** from Android, a **labelled
  calculation** (for example wattage from voltage × current), or an honest
  **"Unknown / Not provided"**. No fake percentages, no assumed 5000 mAh
  capacity, no hard-coded widget values, no dead buttons.
- Android does not give per-app mAh to normal apps, so the Apps tab shows
  real foreground time and share of screen time instead of inventing mAh.
- Without root, no app can magically improve backup. The Improve tab shows
  your phone's **live** settings (Battery Saver, refresh rate, screen
  timeout, Data Saver, location mode, …) and opens the real system
  Settings screen for each one.

## Features

- **Home** — live level ring, status, power source, temperature, health,
  voltage, current, calculated wattage, charge counter, cycle count
  (Android 14+), Android's own time-to-full estimate.
- **Improve** — live checks with one-tap system Settings for Battery Saver,
  battery usage/standby bucket, Data Saver, screen timeout, brightness,
  refresh rate, dark theme, Wi-Fi, Bluetooth, location, auto-sync.
- **Apps** — real 24-hour foreground time per app (Usage Access), share of
  screen time, last used, tap through to App info.
- **History** — real recorded samples, drain %/hour and charging %/hour
  measured on your phone, level chart. Measure overnight drain before and
  after a change to see what actually helped.
- **Monitoring & alerts** — optional event-driven foreground service (no
  polling), charge alert (50–100%), temperature alert (35–50 °C).
- **Widget** — real level, status and temperature; tap opens the app.
- **Appearance** — Material 3, dynamic colour, System/Light/Dark,
  bottom navigation on phones and a navigation rail on wide screens,
  proper dp/sp scaling and large touch targets.

## Optional root / LSPosed hooks

Battery-Rock is also an LSPosed module. **Every hook is off by default**
and has its own switch in Settings:

1. **Block telemetry jobs** — drops background jobs from telemetry
   packages (Oplus/Realme/OnePlus analytics).
2. **Throttle telemetry alarms** — those packages can wake the phone at
   most once every 30 minutes.
3. **Cap telemetry wakelocks** — inside telemetry apps only, wakelocks
   longer than 10 minutes are capped at 10 minutes.

Safety: SystemUI is never hooked (calls/notifications must not break),
ROM-update packages are never blocked (system updates must arrive), and
each hook is isolated so a ROM change skips only that hook.
Recommended scope is in `app/src/main/res/xml/scope.xml`.
Restart the scoped apps (or reboot) after changing hook switches.

Without root + LSPosed the switches do nothing, and the app says so.
Everything else works without root.

## Build

- Android Studio, or Gradle 8.9+ with JDK 17:
  `gradle :app:assembleDebug`
- CI (`.github/workflows/android.yml`) builds a debug APK artifact on
  every pull request.
- The release build type is signed with the debug key because no release
  keystore is stored in this repository. The owner must add a real
  keystore through GitHub Secrets before publishing anywhere.

## Permissions

- `POST_NOTIFICATIONS` — monitoring/alert notifications (asked only when
  you turn them on).
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_DATA_SYNC` — the optional
  monitoring service.
- `PACKAGE_USAGE_STATS` — special access you grant in Settings, only for
  the Apps tab's real foreground times.

No internet permission, no Bluetooth permissions, no exact-alarm
permission, no analytics.
