# Gothic Lock Picking

[![Release](https://img.shields.io/github/v/release/tenebrosa-project/gothic-lock-picking?label=version)](https://github.com/tenebrosa-project/gothic-lock-picking/releases)
[![Build](https://github.com/tenebrosa-project/gothic-lock-picking/actions/workflows/build.yml/badge.svg)](https://github.com/tenebrosa-project/gothic-lock-picking/actions/workflows/build.yml)
[![License](https://img.shields.io/github/license/tenebrosa-project/gothic-lock-picking)](LICENSE)
[![CurseForge](https://img.shields.io/badge/CurseForge-Download-orange?logo=curseforge)](https://www.curseforge.com/minecraft/mc-mods/gothic-lock-picking)

Turns structure chests into Gothic-style plate locks: pick the right positions with your lockpick to open them and claim better loot. The mod adds `gothiclockpicking:lockpick_chest`, a chest with a plate-based lockpicking minigame inspired by Gothic 1 Remake.

[Changelog](CHANGELOG.md)

## Overview

There are two scenarios:

1. **Structure chests.** Untouched vanilla chests in generated structures have a **66%** chance to become locked. The lock layout is generated randomly; difficulty and loot depend on where the chest is.
2. **Custom chests.** A map author describes the lock, loot, and XP in a JSON profile and assigns it to a chest with a command or block NBT.

Locked chests appear on their own; map authors can define their own lock profiles and assign them with commands. All mod items are in their own creative tab, **Gothic Lock Picking**.

### Features

- Plate-based lockpicking minigame with linked plates and a configurable skill system.
- Both `gothiclockpicking:lockpick` and `gothiclockpicking:lockpick_default` are accepted by locks.
- Shared (global) or personal loot modes; extra loot rolls scale with difficulty.
- Deterministic, solvable-by-construction generation for structure chests, with structure-based difficulty weighting.
- In-game operator editor (`/lockpick config`) for plates, links, start positions, loot mode, and fixed loot, with optional named profile saving.
- JSON lock profiles in datapacks and a small API for other mods.

## Requirements

- Minecraft **1.21.1**
- NeoForge **21.1.268** (loader range `[1,)`)
- No other mods are required. The mod runs on both client and server; the rules are sent to the client when the lock screen opens.

## Usage

### For Players

- **Lockpicks:** `gothiclockpicking:lockpick` (crafted in a 3×3 grid: emerald at bottom-left, stick in the center, iron ingot at top-right; yields 2) and `gothiclockpicking:lockpick_default`. Both are accepted by locks; with neither in inventory, the lock screen shows the default lockpick icon with `x0`.
- **Goal:** set all plates to position `0` and press Enter. Moving a plate also moves its linked plates; hitting a wall or pressing Enter on an unsolved lock is a mistake. Closing the screen with moved plates also costs one pick.
- **Lockpicking skill** comes from the scoreboard objective `stat_lockpicking` by default (levels 0/1/2):

  | Skill | Mistakes before a pick breaks | Links removed | On pick break |
  | --- | --- | --- | --- |
  | 0 | 1 | 0 | plates reset to their start |
  | 1 | 2 | 1 | progress is kept |
  | 2 | 3 | 2 | progress is kept |

  Only links whose removal keeps the lock solvable are removed. The skill level is not shown on screen; with `mistakes = 1` the mistake counter is hidden too. Set it with `/scoreboard objectives add stat_lockpicking dummy` and `/scoreboard players set <player> stat_lockpicking <0|1|2>`.
- **Loot mode:** by default, chests are **shared** — the first player to unlock it turns it into a normal chest, loot stays inside, and it can be closed and reopened without picking again. In `personal` mode a separate loot window opens and unclaimed items return to the player on close.
- **Loot rolls:** loot is one roll of the chest's original loot table; x2 has a 15/20/20% chance and x3 a 1/3/3% chance for easy/medium/hard. The roll count is stored in the chest profile when it is generated.
- **Breaking chests:** an unopened locked chest cannot be broken in survival (by hand, tool, or explosion); creative-mode players can remove it directly. After unlocking, breaking it drops a normal `minecraft:chest` with the remaining contents. A chest without a profile behaves normally.

### Controls

Five actions can be remapped in **Controls → Gothic Lock Picking**:

| Action | Default |
| --- | --- |
| Move plate left / right | `←` / `→` |
| Select previous / next plate | `↑` / `↓` |
| Try to open | `Enter` |
| Close the screen | `Esc` |

The player's current movement keys **also always work** (WASD by default): A/D move the plate, W/S select it. These are the keys assigned in Controls, not hardcoded `W/A/S/D`; remapping movement applies here automatically. The hints show pretty arrow glyphs until a key is remapped, then the real key name is shown. All hint texts, key names, the screen title, and the mistake counter are localized in English and Russian.

### Commands

Commands require operator level 2:

```sh
/lockpick set <namespace>:<name>           # assign a profile to the chest under the crosshair (range 6), reset its state
/lockpick config                           # in-game editor for the targeted chest
/lockpick reset                            # forget unlockers / close a shared chest and clear it
/lockpick spawn                            # place a locked chest in front of the player
/lockpick spawn hard                       # with a fixed difficulty (easy|medium|hard)
/lockpick spawn table <loot_table>         # with a custom loot table
/lockpick spawn hard table <loot_table>    # both difficulty and table specified
```

`/lockpick config` edits plate count (2–8), plate links (none / same / opposite), start positions (manual or random solvable), loot mode (**Individual** / **Global**), and fixed loot in a 27-slot grid. The loot editor uses ghost slots (items are copied, not moved) to avoid loss/duplication; shift-click copies from player inventory to the first free loot slot. If fixed loot is set, random loot-table rolling is disabled for that chest; if the loot grid is left empty, the existing loot table is kept. Saving applies the profile and resets the lock state; vanilla chests are converted to lockpick chests on save.

Entering a name (`a-z`, `0-9`, `_`) on the first step saves the setup as a named profile in `config/gothiclockpicking/data/<namespace>/lockpick_profiles/<name>.json` and binds the chest to `<namespace>:<name>`; saved profiles include fixed loot with slot indices and item components and load on `/reload`/restart. An empty name keeps the configuration inline in the block NBT (`InlineProfile` + `InlineLoot`).

`spawn` uses the same generator as natural conversion and is available only when `[debug].testChestCommand = true` (requires free space with support underneath). The same can be done with block NBT: `/data merge block <x> <y> <z> {Profile:"gothiclockpicking:easy"}`.

## Configuration

`config/gothiclockpicking-common.toml` is created on first launch and read by the server; the rules are sent to the client when the lock screen opens. Existing config files are not overwritten with new defaults — after updates, delete the file or add new fields manually. The old `lockpickItems` key is no longer read and can be removed.

```toml
[skill]
    objective = "stat_lockpicking"
    [skill.level0]  mistakes = 1   removedLinks = 0   resetOnBreak = true
    [skill.level1]  mistakes = 2   removedLinks = 1   resetOnBreak = false
    [skill.level2]  mistakes = 3   removedLinks = 2   resetOnBreak = false

[dungeon]
    enabled = true
    chance = 0.66
    mode = "SHARED"                  # or "PERSONAL" for per-player loot
    lootTablePrefixes = "minecraft:chests/"
    xpMin = 5
    xpMax = 15
    [dungeon.easy]    weight = 60  rolls = 1  roll2Chance = 15  roll3Chance = 1   luckBonus = 0.0  minMoves = 5
    [dungeon.medium]  weight = 30  rolls = 1  roll2Chance = 20  roll3Chance = 3   luckBonus = 1.0  minMoves = 8
    [dungeon.hard]    weight = 10  rolls = 1  roll2Chance = 20  roll3Chance = 3   luckBonus = 2.0  minMoves = 11
    [dungeon.location]
        enabled = true
        easyStructures = "#minecraft:village"
        mediumStructures = "minecraft:desert_pyramid,minecraft:jungle_pyramid,minecraft:mineshaft,minecraft:mineshaft_mesa,minecraft:swamp_hut,minecraft:trail_ruins"
        hardStructures = "minecraft:ancient_city,minecraft:stronghold,minecraft:mansion,minecraft:end_city,minecraft:trial_chambers,minecraft:monument,minecraft:fortress,minecraft:bastion_remnant"
        easyWeights = "80,15,5"
        mediumWeights = "20,60,20"
        hardWeights = "5,15,80"

[debug]
    testChestCommand = true
    testChestLootTable = "minecraft:chests/simple_dungeon"
```

There is no config entry or tag for custom lockpick items: only `gothiclockpicking:lockpick` and `gothiclockpicking:lockpick_default` are accepted. A custom skill source can be installed through `LockpickApi.setSkillProvider(...)`.

## Data-driven customization

### Profiles / JSON formats

Profile path: `data/<namespace>/lockpick_profiles/<name>.json` in the mod's resources or a world datapack. Profile id: `<namespace>:<name>`. Built-in examples: `data/gothiclockpicking/lockpick_profiles/{easy,linked,chain5,wide6}.json`.

```json
{
  "start": [2, -1, 1, -2],
  "links": { "0": { "1": 1, "2": 1, "3": -1 } },
  "mode": "personal",
  "xp": { "min": 15, "max": 30 },
  "loot": [
    { "id": "minecraft:gold_ingot", "count": 4 },
    { "id": "minecraft:diamond", "count": 1, "slot": 13 }
  ]
}
```

| Field | Required | Description |
| --- | --- | --- |
| `start` | yes | Starting plate positions (-3..3). Array length = plate count (2–8, usually 4–6). Goal: bring all to 0. |
| `links` | no | `"0": {"1": 1, "3": -1}`: moving plate 0 by +1 also moves plate 1 by +1 and plate 3 by -1. If any affected plate hits a wall, the move is rejected. |
| `mode` | no | `personal` (JSON default): each player gets their own loot; `shared`: first opener unlocks a shared chest. Generated chests use `dungeon.mode` from the config. |
| `xp` | no | A number or `{"min": 10, "max": 30}`. |
| `loot` | no | Fixed items: `id`, `count` (default 1), `slot` (0–26, optional). |
| `loot_table` | no | Loot table id for random loot, added to fixed loot. |
| `loot_rolls` | no | How many times to roll `loot_table` (default 1). |
| `luck_bonus` | no | Bonus luck for the loot table roll. |

XP goes to the player who picked the lock (the first one in `shared`). A profile with an unsolvable layout still loads, but `is NOT solvable` appears in the log. Datapack changes are picked up by `/reload`; datapack entries override code-registered profiles with the same id.

## API / For Mod Developers

### Public API

API classes are in `ru.b4lmor.lockpick.api`. Depend on `gothiclockpicking` with `ordering = "AFTER"`.

- `LockpickApi.registerProfile(id, profile)` — register a lock profile from code.
- `LockpickApi.profile(plates)` — builder for a profile (`start`, `link`, `mode`, `xp`, `loot`, ...).
- `LockpickApi.setSkillProvider(player -> ...)` — custom skill source (0..2).
- `LockpickApi.lockChest(level, pos, profileId)` — lock a chest from code.
- `LockpickSuccessEvent` (`NeoForge.EVENT_BUS`, server) is posted before loot is granted: `getXp()` / `setXp(0)` lets you replace the vanilla XP reward.

### Usage examples

```java
@SubscribeEvent
static void onCommonSetup(FMLCommonSetupEvent event) {
    event.enqueueWork(() -> LockpickApi.registerProfile(
        ResourceLocation.fromNamespaceAndPath("your_mod_id", "vault"),
        LockpickApi.profile(5)
            .start(1, -2, 0, 3, -1)
            .link(0, 1, 1).link(0, 2, -1)
            .mode(LootMode.SHARED)
            .xp(20, 40)
            .loot(new ItemStack(Items.DIAMOND, 2), -1)
            .build()));
}
```

## How it works

**Structure chest conversion** happens on the first click on an untouched vanilla chest that still has a loot table. The decision is stable: it depends on position and world seed. Player-placed chests, double chests, and chests without a loot table starting with one of `dungeon.lootTablePrefixes` are ignored.

Difficulty (easy/medium/hard) determines plate count (4/5/6), loot quality, and the number of linked plates. `xpMin`/`xpMax` are multiplied by 1, 2, or 3; `rolls`, `roll2Chance`, `roll3Chance`, `luckBonus`, and `minMoves` come from the matching `[dungeon.*]` section.

The generator builds at most two outgoing links per plate, then BFS from the solved state picks a start with distance at least `minMoves` and at most `minMoves + 4`, so every generated layout is solvable by construction. An "independent" plate does not drive any other plate; the base layout (skill 0) has at most two (easy: 0 or 1; medium/hard: usually 0 or 1, rarely 2). Skill 1/2 remove some links, so experienced players see more independent plates.

**Location affects difficulty** when `[dungeon.location].enabled = true`: the mod checks which generated structure the chest is in (`StructureManager.getStructureWithPieceAt`). Matching `[dungeon.location]` lists replace the global 60/30/10 weights with their own easy/medium/hard weights (villages 80/15/5, medium structures 20/60/20, hard structures 5/15/80); lists are checked easy → medium → hard, first match wins, and no category is forced. Biome, height, and distance to spawn are not checked. `/lockpick spawn hard` sets difficulty explicitly and ignores location.

## Limitations & compatibility

- Network payload registrar version is `3`: client and server must use the same mod version.
- An unopened locked chest cannot be broken in survival; creative mode bypasses the lock.
- Only `gothiclockpicking:lockpick` and `gothiclockpicking:lockpick_default` work, even if another item is added by a datapack.

### Common mistakes

| Symptom | What to check |
| --- | --- |
| `/lockpick set` cannot find a profile | Path `data/<ns>/lockpick_profiles/<name>.json`, `/reload`, `Bad lockpick profile` and `Loaded N lockpick profiles` in the log. |
| Chest opens as a normal chest | No profile, or the crosshair is on another block. |
| `is NOT solvable` in the log | Change the profile's `start` or `links`. |
| No lockpicks visible | Inventory must contain `gothiclockpicking:lockpick` or `gothiclockpicking:lockpick_default`. |
| Skill is always 0 | Missing `stat_lockpicking` objective (or the one configured). |
| `/lockpick spawn` is unknown or says `No free space` | `[debug].testChestCommand`; placement needs free space with support underneath. |
| Chest cannot be broken | Survival mode with the lock not picked yet; switch to creative to remove it. |

## License

MIT — see [LICENSE](LICENSE).
