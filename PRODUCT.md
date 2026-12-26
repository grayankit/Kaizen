# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

Primary users are personal self-trackers on Android phones: people keeping an eye on their own daily phone habits who want a private, no-account tool for quick, repeated check-ins. They use Kaizen for themselves, not for managing other people or devices.

## Product Purpose

Kaizen is a local-first Android screen-time tracker. It shows today's usage and most-used apps, makes longer-term patterns visible through daily, weekly, monthly, hourly, and calendar views, counts short-form reel swipes, and lets users put key numbers on their home screen.

Success means helping someone notice where their time goes and reflect on it without needing an account, cloud service, ads, or an internet connection. Kaizen informs and supports reflection; it does not block apps, shame the user, or turn habits into a punitive competition.

## Positioning

Private insight, including short-form video habits. Kaizen pairs Android screen-time history with reel/short-swipe counting in one local-only app, and it does not request internet access. Its value comes from trustworthy on-device data and fast personal check-ins—through the app and home-screen widgets—rather than from blocking, social features, or cloud sync.

## Operating Context

- Used repeatedly on a personally owned Android phone: checking today's total against a daily target, browsing installed apps and per-app histories, reviewing reel counts, and glancing at home-screen widgets.
- Screen-time tracking depends on Android Usage Access. Reel counting is an optional accessibility service that counts view scroll events while Kaizen is closed.
- Day-to-day data lives in the on-device Room database. Users can explicitly export and import a versioned JSON backup through the system file picker.
- The app ships with a small set of durable product surfaces: Overview, Apps, History, Reel history, App details, Manage categories, Settings, two home-screen widgets, static launcher shortcuts, and a themed launch screen.

## Capabilities and Constraints

- **Screen time:** Reconstructed from `UsageEvents` (resume/pause and screen interactive), not `queryUsageStats`. Launchers, phone/system UI, and in-call time are excluded. A quiet observed day is a real zero; days before the event log's earliest observation are unknown and must not be stored as zero. Weeks start Monday.
- **History:** Stored locally in Room after it leaves Android's event-log window. Views include day/week/month charts, hourly detail, period summaries, most-used apps, and a 12-week or monthly calendar heatmap that jumps to a selected day. History uses existing daily data with no separate storage.
- **Reels:** Counts accessibility scroll events rather than app opens. Supports Instagram, YouTube and patched YouTube clients (Morphe, ReVanced), TikTok, and TikTok Lite. The feature is off until the user enables and permits the accessibility service and battery use.
- **Organization:** Default categories plus user-created categories and per-app overrides.
- **Personalization:** Daily screen-time target; Material You and curated theme palettes; System, Light, and Dark modes; optional OLED black; splash screen follows the active theme.
- **Widgets:** Two separate, resizable, theme-aware Glance widgets—one for screen time against the target and one for today's reel count—with configurable background opacity.
- **Backups:** Export/import a versioned JSON file covering every Room table plus screen-time target, reel app selection, theme, and widget opacity. Import validates the whole file first, confirms replacement, rejects malformed/newer files, and does not change system permissions or the accessibility service.
- **Privacy/security constraints:** No `INTERNET` permission, no account, no analytics/ads, and no cloud backup of local app data. No cross-device sync is part of the product today.
- **Platform constraints:** Native Android app (`me.ankitgrai.kaizen`), Jetpack Compose/Material 3, single `:app` module. Supports Android 10+ (minSdk 29). Room migrations are hand-written with no destructive fallback. Non-screen packages and launchers stay excluded from totals.
- **Open decision:** Expanded-width/tablet layout behavior is not yet established.

## Brand Commitments

- **Name:** Kaizen, with the understated continuous-improvement spirit reflected in the splash subtitle “改善 · continuous improvement”.
- **Voice:** Calm, direct, and non-judgmental. Copy should help users understand and reflect; avoid guilt, shaming, punitive streaks, or pressure.
- **Privacy as identity:** Local-only operation and the absence of internet access are core promises, not incidental implementation details.
- **Existing identity assets:** Adaptive app icon and store icon exist under `app/src/main/res/mipmap-*` and `app/store/kaizen_icon_square.svg`. Curated theme palettes are credited as inspired by Dartotsu (see `README.md`).

## Evidence on Hand

- Product description and feature overview: `README.md`.
- Shipped release history: `CHANGELOG.md`; latest release at time of writing is v0.3.3.
- Real app screenshots: `docs/screenshots/overview.png`, `apps.png`, `history.png`, `history-day.png`, `settings.png`.
- Existing brand assets: `app/src/main/res/mipmap-*`, `app/src/main/res/drawable/ic_launcher_*.xml`, and `app/store/kaizen_icon_square.svg`.
- Implementation truth and constraints: `AGENTS.md`, `app/src/main/AndroidManifest.xml`, and the `app/src/main/java/me/ankitgrai/kaizen/` source tree.
- Automated JVM unit tests exist under `app/src/test/java/me/ankitgrai/kaizen/`. There are no user testimonials, press quotes, or formal user-research studies on hand; future work should not invent them.

## Product Principles

1. **Privacy is architectural.** Keep tracking and history on-device, avoid accounts/cloud/network dependencies, and make backups explicit user-controlled files.
2. **Show, don't judge.** Present habits honestly and calmly; never use shame, punitive streaks, or manipulative pressure to drive engagement.
3. **Make reflection fast.** A user should be able to check today's usage, their target, or their reel count from the app or home screen in seconds, then dig deeper only when they want to.
4. **Trustworthy data over convenient guesses.** Preserve the distinction between unobserved days and real zero-use days, exclude non-screen time correctly, and validate imports before replacing anything.
5. **Personal Android craft.** Lean on native Material 3 structure and Android expectations, with theming, widgets, accessibility, and device fit treated as part of the product rather than afterthoughts.

## Accessibility & Inclusion

No formal accessibility standard or audit target has been confirmed. The existing app already makes accessibility part of its baseline: labeled controls, 48dp touch targets, semantic descriptions for charts and actions, and light/dark contrast checks. Preserve and improve those guarantees as the product evolves, including support for system font scaling.
