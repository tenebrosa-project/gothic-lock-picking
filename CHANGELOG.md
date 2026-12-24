# Changelog

All notable changes to Gothic Lock Picking will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1/), and this project adheres to
[Semantic Versioning](https://semver.org/spec/v2.0.0.html). Version-only suffixes (like `-1.21.1`) are the Minecraft
version on the jar file, not part of the semver version.

## [Unreleased]

### Documentation

- Standardized `README.md` and `CHANGELOG.md` to the workspace documentation format; merged `GUIDE.MD` into
  `README.md` and removed it.
- Added the GitHub Actions `build.yml` workflow and build badge to `README.md`.

## [1.0.1]

### Added

- Added `/lockpick config` (operator level 2): in-game editor for the single chest under the crosshair (vanilla or lockpick chest):
  - Configure plate count (2-8).
  - Configure plate links step by step (which plates move when a plate is moved right: none / same / opposite).
  - Configure start positions manually or generate a random solvable layout.
  - Configure fixed loot in a 27-slot grid (slot positions and item NBT are preserved).
- Loot editor uses ghost slots: items are copied, not moved, to avoid loss/duplication. Shift-click copies from player inventory to the first free loot slot.
- Added a loot-mode toggle to `/lockpick config`: Individual (per-player loot) or Global (shared chest after first unlock). It is saved in both inline and named profiles.
- Added named profile saving to `/lockpick config`: enter a name on the first step to save the setup under `config/gothiclockpicking/data/gothiclockpicking/lockpick_profiles/<name>.json` and bind the chest to `gothiclockpicking:<name>`. Saved profiles include loot slots/NBT and load on `/reload`/restart. Empty name keeps the configuration inline in the chest.
- Added `gothiclockpicking:lockpick_default` as a separate lockpick item; both lockpick items work, and the lock screen shows the default one with `x0` when no pick is carried.
- Moved all mod items into a dedicated **Gothic Lock Picking** creative tab.

### Changed

- Saving in `/lockpick config` applies the configured profile to the chest and resets its lock state; vanilla chests are converted to lockpick chests on save.
- If fixed loot is set, random loot-table rolling is disabled for that chest. If the loot grid is left empty, the existing loot table is kept.
- Changed lockpick recipe to shaped: emerald at bottom-left, stick in the center, iron ingot at top-right (result: 2 lockpicks).
- Updated lockpick texture (emerald accent on the handle).
- Styled loot/inventory slots with an inventory-like frame.
- Bumped network payload registrar version to `3` (client and server must use the same mod version).

### Fixed

- Fixed the loot-mode toggle in `/lockpick config`: it now shows readable "Individual/Global" text (not "loot {0}") and is clickable on the first step.
- Fixed the profile-name field: typing `E` no longer closes the editor window.

### Removed

- Removed the "Items are copied, not taken" hint from the loot editor.

## [1.0.0]

### Added

- Initial release.
