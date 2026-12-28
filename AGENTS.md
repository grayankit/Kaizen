# Kaizen

Local-first Android screen-time tracker. One module, `:app`. Application id `me.ankitgrai.kaizen`. No DI, no CI, no ktlint/detekt. Do not add `INTERNET`.

## Commands

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:testDebugUnitTest --tests me.ankitgrai.kaizen.data.reel.ReelDetectorTest
./gradlew :app:assembleDebug
```

Unit tests are JVM-only (reel swipe heuristics, category rules, duration formatting). `androidTest` is a stub; do not treat connected tests as the suite. Quiet builds: `./gradlew <task> -q > <log> 2>&1`.

Signed install over the phone (do not uninstall or `pm clear` on a signature or version error):

```bash
~/.agents/skills/android-install/scripts/kaizen-release.sh [serial]
```

Run it from this checkout. It signs with `~/Downloads/safekeeping/` and sets `RELEASE_TAG` from the latest git tag. Never print `key.properties`.

## Toolchain

AGP 9.4.1 owns Kotlin. Plugins are `com.android.application`, `org.jetbrains.kotlin.plugin.compose`, and KSP. Do not add `org.jetbrains.kotlin.android`.

Keep `android.disallowKotlinSourceSets=false` in `gradle.properties`. KSP 2.2.10 registers Room sources through `kotlin.sourceSets`; AGP 9 rejects that without the flag. Configuration cache is on. Gradle daemon JDK is 25 (`gradle/gradle-daemon-jvm.properties`); app bytecode is Java 11.

## Version and signing

`versionName` / `versionCode` come from `RELEASE_TAG` (`vMAJOR.MINOR.PATCH`). Unset, both fall back to `1.0` / `1`. That downgrade fails `adb install -r` over a real release. `versionCode = major * 10000 + minor * 100 + patch`; minor and patch must be `< 100`.

Release signing is applied only when `KEYSTORE_FILE` is set. Then `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` are required. Keystores are gitignored.

Every tagged release needs a matching section in `CHANGELOG.md` (`## [X.Y.Z] - YYYY-MM-DD`). The release workflow publishes that section as the GitHub release notes and falls back to commit history if the section is missing. Push a `vMAJOR.MINOR.PATCH` tag to trigger a release; do not create the tag before the changelog and `main` are pushed.

## Usage data

`AppGraph` is the process-wide `UsageRepository` and `CategoryRepository`. Screens and widgets must use it. A second repository walks `UsageStats` on its own and splits the 60s snapshot.

Screen time is reconstructed from `UsageEvents` (resume/pause + screen interactive), not `queryUsageStats`. `observeRecentUsage` only covers days still in the event log. A quiet observed day is a real zero. A day before `earliestObserved` was not seen and must not be written as zero. History older than that window lives only in Room (`kaizen.db`).

Weeks start Monday (`domain/UsageCalendar.kt`). Launchers and `NON_SCREEN_TIME` (phone, systemui, in-call) are excluded from totals.

## Room

Database version is 8. Migrations are hand-written in `KaizenDatabase.kt`. There is no destructive fallback and `exportSchema = false`. A version bump without a new `Migration` crashes existing installs. `daily_device_metrics` stores per-day unlock counts and first pickup minute reconstructed from `SCREEN_INTERACTIVE` events.

## Backups

`data/backup` exports and imports a versioned JSON file (`kaizen-backup` version 3; version 1 and 2 backups remain importable with defaults for new settings). A backup covers every Room table plus screen-time target, reel app selection, theme, widget opacity, graph style, category goals, and local alert settings (alerts are off by default). Import validates the whole file before replacing local data in one transaction, then applies settings and updates the UI/widgets. It does not change system permissions or the accessibility service. Bump `BACKUP_VERSION` and keep `BackupCodecTest` green if the format or database schema changes. Settings → Backup & restore also exports a ZIP of per-table CSV files (`data/export/CsvExport.kt`) for spreadsheets; CSV export stays local.

## Goals and alerts

Category goals are optional per-day minute targets stored in `kaizen_goals` SharedPreferences (`settings/GoalSettings.kt`), with progress on Overview. Opt-in local goal alerts (`alerts/GoalAlerts.kt`) use WorkManager (30-minute periodic + immediate checks) and `NotificationManagerCompat` on a low-importance silent channel to remind once per day per threshold: screen-time target, category goals, and a configurable reel swipe target. `POST_NOTIFICATIONS` is requested on Android 13+; there is still no `INTERNET` permission. Never make alerts judgmental or network-based.

## Reels

Counts are accessibility `TYPE_VIEW_SCROLLED` events, not app opens. `ReelApps.family` matches substrings, so patched clients (Morphe, ReVanced) share the YouTube detector. `res/xml/reel_accessibility_service.xml` is only the initial package list; `ReelAccessibilityService.applyPackageFilter` overwrites `serviceInfo.packageNames` from settings. Change a detector only with `ReelDetectorTest` green. Raw scroll logs: `adb shell setprop log.tag.ReelCounter DEBUG`.

## Widgets

Two Glance widgets (`ScreenTimeWidget`, `ReelCountWidget`). Do not merge them. Glance sessions stay alive and do not rerun `provideGlance` on `update()`. Opacity is `WidgetSettings.opacityPercent` Compose state so a slider republishes immediately.
