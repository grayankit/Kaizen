# Changelog

All notable changes to Kaizen are documented here. Each GitHub release uses the section for its tag as the release notes.

## [0.4.3] - 2026-12-30

### Added
- Target lines on usage and reel charts in both Line and Bar styles, with scale headroom so daily targets remain readable.
- Weekly check-in card in History comparing this week so far with the previous week across average screen time, pickups, reel swipes, and most-used app.

### Changed
- Refined the Overview Pickups card into a compact summary with an icon, emphasized values, and a layout that adapts cleanly at enlarged text sizes.
- Charts now trace their data on entry or period change, bars grow from the baseline, and pickup counts tick to updated values; selection changes stay still and the system Remove animations setting is respected.

## [0.4.2] - 2026-12-28

### Added
- Opt-in local goal alerts for the screen-time target, category goals, and a configurable reel swipe target, with quiet once-per-day notifications.
- Per-category daily goals with Overview progress, goal editing, and Undo when removing a goal.
- Daily pickup metrics on Overview (unlocks today, first pickup time, and average over recorded days), backed by Room version 8 with migration 7→8.
- Settings → Backup & restore CSV export: a ZIP of per-table CSV files for spreadsheets.
- Backup format version 3 covering device metrics, category goals, and alert settings; version 1 and 2 backups remain importable.

### Changed
- Reordered Overview to keep Reels near the top with compact Pickups and Category goals cards; Edit on Category goals opens goal settings directly.
- Settings shows effective alert status (`On`, `Off`, or `Needs permission`), disables OLED black outside dark mode, and uses continuous snapping sliders.
- Trimmed verbose helper copy across Overview, Apps, History, Settings, dialogs, widgets, and notifications.
- Large-text Pickups labels stack cleanly, and average labels show recorded-day coverage.

### Fixed
- Reel counting now excludes YouTube Music and YouTube Kids, including stored selections.
- Category goal progress bars expose descriptive semantics and an explicit Goal reached state.
- Denied notification permission now shows recovery feedback with an Open settings action.
- Goal and alert durations omit zero minutes, and removing a category goal can be undone.

## [0.4.1] - 2026-12-27

### Added
- Adaptive layouts for tablets and foldables: a navigation rail on medium and expanded widths and centered content with an 840dp max width.
- Line graphs for day, week, and month usage with selectable points and horizontal scrolling.
- Settings → Graph chart style with Line/Bar preview cards, Line as the default, persisted preference, and backup support.
- Unit tests for width breakpoints, graph style defaults, and fallback app accent contrast.

### Changed
- Restored 48dp minimum touch targets for chart bars, the month heatmap, and the period picker.
- Added edge-to-edge handling and app-theme-aware system bars across API 29+.
- Improved accessibility semantics for switches, search fields, headings, and decorative icons.
- Cached installed-app scans, skipped widget updates for unchanged usage snapshots, and moved Reel app discovery off the main thread.
- Removed unused template colors, dead settings rows, and duplicate Compose dependencies.
- Bumped the backup format to version 2 with graph style; version 1 backups remain importable with Line as the default.

### Fixed
- Enforced contrast for fallback app accents and initials in light and dark themes.

## [0.4.0] - 2026-12-27

### Added
- Motion pass with a usage ring and count-up on Overview, eased chip/theme/navigation feedback, Reel counting crossfade, subtle list entrances, and a reduced-motion splash path.
- Usage access prompts and clear error states with Retry across screens, plus Undo for category assignments, resets, and create-and-assign flows.
- Category management improvements: search, an "Edited only" filter, and a 24-character name limit with validation.

### Changed
- Filters, selected periods, and the Overview day now persist across navigation.
- Unified search fields, added selected-state accessibility semantics, restored 48dp touch targets, and improved large-text navigation and gesture-nav insets.
- Refined light, dark, and OLED surface contrast, theme-aware widget previews, and shared motion timings.

### Fixed
- Preserved stored usage history when observed data is empty or implausible, and included Kaizen in displayed totals.
- Refreshed Reel history on resume, gated App details behind usage access, cleared validation errors while typing, and suppressed zero-value chart bars.
- Added friendly load errors, sub-minute duration formatting, and widget/theme preview consistency.

## [0.3.3] - 2026-12-26

### Added
- Export and import app data from Settings → Data. Backups are versioned JSON files containing usage history, hourly details, reel counts, categories, and app settings; imports validate the file, confirm before replacing local data, and refresh the UI and widgets.
- Calendar heatmap in History with 12-week and monthly screen-time intensity views. Tapping a day jumps to that day in History using existing daily history.

### Fixed
- Launcher shortcut icons now use adaptive icons so they display properly instead of blank white squares.

## [0.3.2] - 2026-12-26

### Added
- Theme-aware Screen time and Reels widgets using the selected app theme, mode, and OLED palette.
- Responsive widget layouts for compact, square, and wide sizes, with horizontal and vertical resizing.
- Static launcher shortcuts for Overview, History, Reels, and Settings.
- Theme-aware splash screen, including the native launch screen, matching the selected theme, mode, and OLED setting, with automatic day/night colors in System mode.
- Unit tests for usage accumulation, history calculations, and light-theme contrast.

### Changed
- Reworked all light themes with complete Material color roles, readable contrast, matching surfaces, and visible chart cards.
- System status and navigation bar icons now adapt to light and dark themes.
- Split the History and Settings screens into smaller files and extracted history period/average calculations into domain code.

### Fixed
- Fixed stale installed-app data and app-detail refresh/navigation.
- Improved usage recovery after resume and pull-to-refresh, date rollover handling, chart navigation/accessibility, and widget updates.
- Restored 48dp touch targets and added a labeled App info button.
- Excluded app data from cloud backup and improved reel-hour query scoping.
- Release notes now include a changelog for every tagged release.
