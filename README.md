# Gothic Lock Picking

Turns structure chests into Gothic-style plate locks: pick the right positions with your lockpick to open them and claim better loot.

This NeoForge mod adds `gothiclockpicking:lockpick_chest`, a chest with a plate-based lockpicking minigame inspired by Gothic 1 Remake. You can only open it with a lockpick by setting all plates to the correct positions; mistakes break picks, and lockpicking skill makes the mechanism more forgiving.

Locked chests appear on their own: untouched vanilla chests in generated structures have a **66%** chance to become locked. Difficulty and loot depend on where the chest is. Map authors can also define their own lock profiles and assign them with commands.

## Requirements

- Minecraft **1.21.1**
- NeoForge **21.1.268** (loader range `[1,)`)
- Java **21** — only for building from source; players just need NeoForge

No other mods are required. The mod runs on both client and server; the rules are sent to the client when the lock screen opens.

## Installation

1. Build the mod: `sh gradlew build` (this repository's `gradlew` has no execute bit, so `sh` is required).
2. Take `build/libs/gothiclockpicking-1.0.1-1.21.1.jar`.
3. Put the jar into the `mods` folder on both the client and the server.

Prebuilt releases are not published yet — install by building from the repository.

## What players should know

- Lockpicks are `gothiclockpicking:lockpick` (crafted in a 3x3 grid: emerald at bottom-left, stick in the center, iron ingot at top-right; yields 2) and `gothiclockpicking:lockpick_default`. Both are accepted by locks; with neither in inventory, the lock screen shows the default lockpick icon with `x0`.
- All mod items are in their own creative tab, **Gothic Lock Picking**.
- Lockpicking skill comes from the scoreboard objective `stat_lockpicking` by default (levels 0/1/2). Higher levels allow more mistakes and remove some links between plates.
- Level 0: 1 mistake; breaking a pick resets all plates to their start. Levels 1 and 2: 2 and 3 mistakes; progress is kept.
- By default, chests are **shared**: the first player to unlock it turns it into a normal chest, loot stays inside, and it can be closed and reopened without picking again. An unopened locked chest cannot be broken in survival; creative-mode players can remove it directly. After unlocking, breaking it drops a normal `minecraft:chest` with the remaining contents.
- Loot is one roll of the chest's original loot table; x2 has a 15/20/20% chance and x3 a 1/3/3% chance for easy/medium/hard. The roll count is stored in the chest profile when it is generated.

### Controls

Five actions can be remapped in **Controls → Gothic Lock Picking**:

| Action | Default |
|---|---|
| Move plate left / right | `←` / `→` |
| Select previous / next plate | `↑` / `↓` |
| Try to open | `Enter` |
| Close the screen | `Esc` |

The player's current movement keys **also always work** (WASD by default): A/D move the plate, W/S select it. These are the keys assigned in Controls, not hardcoded `W/A/S/D`. The hints show pretty arrow glyphs until a key is remapped, then the new key name is shown.

## Configuration

The file is created on first launch: `config/gothiclockpicking-common.toml`. The main options:

```toml
[skill]
    objective = "stat_lockpicking"   # scoreboard objective holding the skill level
    [skill.level0]  mistakes = 1   removedLinks = 0   resetOnBreak = true
    [skill.level1]  mistakes = 2   removedLinks = 1   resetOnBreak = false
    [skill.level2]  mistakes = 3   removedLinks = 2   resetOnBreak = false

[dungeon]
    enabled = true
    chance = 0.66                    # chance that a structure chest becomes locked
    mode = "SHARED"                  # or "PERSONAL" for per-player loot
    lootTablePrefixes = "minecraft:chests/"
    xpMin = 5
    xpMax = 15
    [dungeon.location]
        enabled = true               # structure biases difficulty weights
        easyWeights = "80,15,5"
        mediumWeights = "20,60,20"
        hardWeights = "5,15,80"

[debug]
    testChestCommand = true          # enables /lockpick spawn
    testChestLootTable = "minecraft:chests/simple_dungeon"
```

All fields, weights, and profile formats are described in [`GUIDE.MD`](GUIDE.MD). If a config file already exists, NeoForge does not overwrite old values — after updates, delete the file or add the new fields manually. The old `lockpickItems` key is no longer used and can be removed.

## Commands

Commands require operator level 2:

```sh
/lockpick set <namespace>:<name>           # assign a profile to the targeted chest
/lockpick config                           # edit plates and loot of the targeted chest in game
/lockpick reset                            # reset the targeted chest's state
/lockpick spawn                            # place a locked chest in front of the player
/lockpick spawn hard                       # with a fixed difficulty (easy|medium|hard)
/lockpick spawn table <loot_table>         # with a custom loot table
/lockpick spawn hard table <loot_table>    # both difficulty and table specified
```

`/lockpick config` first step also has a loot-mode toggle (**Individual** = per-player loot, **Global** = first opener unlocks a shared chest) and a name field: enter a name (a-z, 0-9, `_`) to also save the setup as a profile in `config/gothiclockpicking/data/gothiclockpicking/lockpick_profiles/<name>.json`. The chest is then bound to `gothiclockpicking:<name>`, and the same profile can be assigned to other chests with `/lockpick set gothiclockpicking:<name>` (saved profiles load on `/reload`/restart). Leave the name empty to store the configuration inline in the chest.

`spawn` is available only when `[debug].testChestCommand = true`.

## Development

```sh
sh gradlew build          # full build; jar in build/libs/
sh gradlew runClient      # client, game directory run/
sh gradlew runServer      # server
sh gradlew runData        # data generation into src/generated/resources
sh gradlew generateModels # regenerate plate models from scripts/generate_models.py
```

Architecture, profile and NBT formats, lock and loot generation details are in [`GUIDE.MD`](GUIDE.MD). Datapack authors can use the OpenCode skill `@lockpick-profiles`, which includes ready-made lock recipes and a minimum-move checker. License: MIT (see `LICENSE`; `mod_license=MIT` in `gradle.properties`).
