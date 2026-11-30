# Tid

Android time tracker for billing customers. No backend: data lives on the phone and is exported as one CSV per month (share sheet → email/Drive).

## Open & run

1. Open this folder in Android Studio (Ladybug or newer). It downloads Gradle 8.11.1 from `gradle/wrapper/gradle-wrapper.properties`.
   To get a `gradlew` script for command-line builds, run `gradle wrapper` once (or let Android Studio create it).
2. Run the `app` configuration on a device/emulator (Android 8.0+, API 26).

Unit tests for the time rules: `app/src/test/java/app/tid/domain/TimeRulesTest.kt`.

## Rules

- No rounding: times are stored and exported exactly as entered (whole minutes). Under 1 minute → entry discarded.
- Export columns: `Date;Customer;CVR;Description;Start;End;Minutes;EntryId` — `Minutes` is End − Start.
- ‹ › buttons step 15 min, snapping to the quarter (10:07 → 10:00 → 09:45); « » is a plain ±1h offset.
- No double billing: starting a task for a customer inside their previous entry moves the start to that entry's end.
- Running tasks auto-stop at 23:59 on their start day; the app shows them for review on next start.

## Layout

- `data/` Room entities, DAO
- `domain/TimeRules.kt` pure time logic; `domain/Tracker.kt` start/stop/edit operations
- `export/CsvExporter.kt` Danish-Excel CSV (`;`, UTF-8 BOM)
- `notify/` ongoing notification with Stop, midnight auto-stop alarm
- `ui/` Jetpack Compose screen and dialogs
