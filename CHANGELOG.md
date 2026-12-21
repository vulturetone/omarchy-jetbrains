# Changelog

## [Unreleased]

## [0.5.5] - 2026-12-21

### Fixed

- The editor no longer turns plain Darcula or light gray after removing another plugin, or
  installing one without a restart.

## [0.5.4] - 2026-12-18

### Fixed

- The editor no longer turns plain Darcula or light gray after installing or updating another
  plugin, which made the IDE rebuild its color schemes.

## [0.5.3] - 2026-12-17

### Fixed

- The font settings preview, and anything else that asks for the UI theme's editor scheme, now
  uses the Omarchy colors instead of plain Darcula or the default light scheme.

## [0.5.2] - 2026-12-12

### Fixed

- UI colors that the stock themes inherit as fixed Darcula or IntelliJ Light grays now follow the
  Omarchy theme too.
- The mouse shortcut area of the keymap's Find Shortcut popup is no longer a fixed gray.

## [0.5.1] - 2026-12-11

### Fixed

- The completion and documentation popups, inactive selection, separators, indent guides, VCS file
  status and annotation colors, bookmarks and terminal blocks now follow the Omarchy theme instead
  of keeping the stock Darcula or light scheme grays.

## [0.5.0] - 2026-12-10

### Changed

- The plugin now ships two themes, Omarchy Dark and Omarchy Light, and recolors them from the
  current Omarchy theme, instead of generating and loading an "Omarchy (Theme Name)" theme plugin
  on every change. It only uses public IntelliJ Platform API.
- The editor colors live in a regular editor color scheme, "Omarchy Dark" or "Omarchy Light".
- Omarchy Light is based on the stock Light with Light Header theme, so light themes get a light
  main toolbar instead of a dark one.

## [0.4.0] - 2026-12-10

### Added

- Follows the current Omarchy theme: on every `omarchy theme set` the IDE switches to a
  matching "Omarchy (Theme Name)" UI theme and editor color scheme, without a restart.
- Light and dark Omarchy themes, with editor syntax, diff, search and console ANSI colors.
- Supports JetBrains IDEs 2026.2 and 2026.3.
