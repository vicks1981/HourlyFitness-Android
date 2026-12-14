# HourlyFitness (Android)

Native Kotlin + Jetpack Compose companion to [HourlyFitness (iOS)](https://github.com/vicks1981/HourlyFitness) — turning idle desk hours into 100+ daily bodyweight reps with zero-friction notification actions, Home Screen widgets, and consolidated Health Connect sync.

## Features

- **Hourly Randomized Prompts:** Pushups, Squats, Sit-ups, Burpees, and Jumping Jacks with customizable rep ranges and active hours.
- **One-Tap Notification Actions:** Tap **Done**, **Roll Again**, or **Skip** right from the notification shade or paired Wear OS watch without opening the app.
- **Dashboard, Streaks & Charts:** Daily goal progress bar, active-day streak counter, 2×3 quick-log exercise grid, breakdown bar chart, and 7-day / 14-day trend charts.
- **Jetpack Glance Home Screen Widget:** Glanceable daily rep progress, active streak, and next scheduled prompt.
- **HourlyFitness Pro (Google Play Billing v7):**
  - Unlimited Custom Exercises (reps or timed seconds)
  - Consolidated Daily **Health Connect** Sync (`ExerciseSessionRecord` + MET-based `ActiveCaloriesBurnedRecord`, syncing cleanly to Google Fit, Fitbit, and Samsung Health)
  - Workday & Custom Active Day Schedules (Mon–Fri presets)
  - CSV Workout History Export
- **100% Private & On-Device:** Local SQLite persistence (`hourly_fitness.db`), no accounts, no ads, and zero analytics tracking.

## Tech Stack

- **Language & UI:** Kotlin 2.3, Jetpack Compose (Material 3 Dark), Jetpack Glance Widgets
- **Architecture:** Unidirectional `StateFlow` MVVM (`MainViewModel` + pure testable `domain/` calculators + ACID `SQLiteOpenHelper` store)
- **Android Platform:** `minSdk = 28` (Android 9+), `compileSdk = 36`, `AlarmManager` + `BroadcastReceiver`, Health Connect `1.1.0`, Play Billing `7.1.1`
- **Testing & CI:** JUnit 4 unit test suite (`HourlyFitnessCoreTests`) + GitHub Actions CI

## Build & Test

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
./gradlew testDebugUnitTest assembleDebug
```

## License

MIT License — see [LICENSE](LICENSE).
