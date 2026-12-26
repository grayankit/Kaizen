# Changelog

All notable changes to Kaizen are documented here. Each GitHub release uses the section for its tag as the release notes.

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
