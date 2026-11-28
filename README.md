# Tid

Android time tracker for billing customers. No backend: data lives on the phone and is exported as one CSV per month (share sheet → email/Drive).

## Open & run

1. Open this folder in Android Studio (Ladybug or newer). It downloads Gradle 8.11.1 from `gradle/wrapper/gradle-wrapper.properties`.
   To get a `gradlew` script for command-line builds, run `gradle wrapper` once (or let Android Studio create it).
2. Run the `app` configuration on a device/emulator (Android 8.0+, API 26).

Unit tests for the rounding rules: `app/src/test/java/app/tid/domain/TimeRulesTest.kt`.

## Rules

- Rounding: duration rounded **up** to the granularity (default 15 min). Under 1 minute → entry discarded.
- Granularity is frozen on each entry when it is stopped; editing an entry re-rounds it with the current setting.
- ±granularity buttons snap to the grid (10:07 → 10:00 → 09:45); ±1h is a plain offset.
- No overbilling: starting a task for a customer whose previous entry is still covered by rounding moves the start to the rounded end.
- Running tasks auto-stop at 23:59 on their start day; the app shows them for review on next start.

## Layout

- `data/` Room entities, DAO, settings
- `domain/TimeRules.kt` pure time/rounding logic; `domain/Tracker.kt` start/stop/edit operations
- `export/CsvExporter.kt` Danish-Excel CSV (`;`, decimal comma, UTF-8 BOM)
- `notify/` ongoing notification with Stop, midnight auto-stop alarm
- `ui/` Jetpack Compose screen and dialogs
