---
name: Gothic Lock Picking lock profiles
description: >-
  Creates and validates JSON chest profiles for the gothiclockpicking mod: easy,
  medium, hard and extremely hard locks, including locks that are nearly
  impossible to open at stat_lockpicking = 0. Counts the minimum number of moves
  and accounts for links removed by skill.
---

# Lock profiles for chests

Use this skill when you need to design or validate a JSON lock profile for `gothiclockpicking:lockpick_chest`. The result is a datapack file with a verified minimum move count, not just a "nice looking" set of numbers.

## Read before starting

1. `../../../README.md` — profile, configuration, and lockpicking mechanics sections.
2. `../../../src/main/java/ru/b4lmor/lockpick/profile/LockpickProfile.java` — exact move rules, limits, and BFS.
3. Ready-made examples: `../../../src/main/resources/data/gothiclockpicking/lockpick_profiles/`.

If the user asks to change the mechanic itself or add a JSON field, read the code and clarify the intent first: this skill is about authoring profiles, not editing the mod's Java code.

## Workflow

1. Ask or infer from context: the desired difficulty (easy / medium / hard / extremely hard), shared or personal loot, and roughly how many moves it should take.
2. Create `data/<namespace>/lockpick_profiles/<name>.json`. The profile id will be `<namespace>:<name>`; use lowercase `snake_case`.
3. Validate the file:

   ```sh
   python3 scripts/check_profile.py path/to/profile.json
   ```

   The script mirrors the mod's logic: it checks ranges, counts the minimum moves to the solved state, reports the number of independent plates, and shows the minimum moves after skill 1/2 removes links.

4. Adjust `start` and links until the target minimum is reached. If the script says "start is unreachable", the profile is unusable — do not put it in a datapack.
5. Tell the user to run `/reload`, then `/lockpick set <namespace>:<name>` while looking at the target (operator level 2 required). If loading fails, check the server log for `Bad lockpick profile ...` or `Lockpick profile ... is NOT solvable`.

## File format

```json
{
  "start": [0, -2, 1, 1],
  "links": { "0": { "1": 1, "3": -1 } },
  "mode": "shared",
  "xp": { "min": 10, "max": 30 },
  "loot_table": "minecraft:chests/simple_dungeon",
  "loot_rolls": 1,
  "luck_bonus": 0.5,
  "loot": [
    { "id": "minecraft:gold_ingot", "count": 3, "slot": 0 }
  ]
}
```

| Field | Required | Rules |
|-------|----------|-------|
| `start` | yes | Array of 2–8 integers in `-3..3`. Length = plate count; array index = plate number in `links` (zero-based) |
| `links` | no | `"from": {"to": factor}`. By default each plate only moves itself by `±1`; you do not need to write that |
| `mode` | no | `shared` or `personal`. **Always specify it explicitly**: JSON defaults to `personal`, while generated chests default to shared (`dungeon.mode = SHARED`) |
| `xp` | no | A number or `{"min": ..., "max": ...}` |
| `loot` | no | Array of items; `slot` is 0–26; if omitted, the item goes into the first free slot |
| `loot_table` | no | Loot table id; the table must exist on the server |
| `loot_rolls` | no | How many times to roll `loot_table` (default 1). Fixed items from `loot` are not multiplied |
| `luck_bonus` | no | Added to the player's luck for the table roll |

## Mechanics that matter for balance

- The goal is to bring **all** plates to `0`. Each plate ranges from `-3` to `3`.
- A move of plate `i` by `dir` changes every plate `j` by `links[i][j] * dir` at the same time. If any affected plate goes outside `-3..3`, the whole move is rejected.
- At skill 0, any rejected move or Enter on an unfinished lock breaks the pick **and resets the plates to their start**. Closing the screen with moved plates also costs one pick. So skill 0 cannot "probe" the lock with mistakes.
- Skill 1 removes 1 link, skill 2 removes 2 links, but only while the lock stays solvable. Self-links are never removed. Removing a link can either lower or raise the minimum move count — trust the checker's output, not intuition.
- The minimum move count is computed by BFS from the solved state; the start is chosen so a path is guaranteed to exist. The sum of `|start[i]|` is a minimum only for a lock with no links: one linked plate can move several plates at once.

## Recipes by difficulty

The numbers below assume the default config (1/2/3 mistakes, 0/1/2 links removed). If the config changed, re-run the checker.

### Easy: 4 plates, no links, 4–6 moves

```json
{
  "start": [0, -2, 1, 1],
  "mode": "shared",
  "xp": 8,
  "loot": [{ "id": "minecraft:bread", "count": 4 }]
}
```

Verified: `4` moves; skill 1/2 also `4`. This is the "you can learn it" baseline: every plate moves independently and it is immediately clear what each key does.

### Medium: 5 plates, two links, 8–10 moves

```json
{
  "start": [1, -3, 0, 0, -3],
  "links": {
    "0": { "1": 1 },
    "2": { "3": -1 }
  },
  "mode": "shared",
  "xp": { "min": 12, "max": 20 },
  "loot_table": "minecraft:chests/simple_dungeon",
  "loot_rolls": 1
}
```

Verified: `8` moves; `7` after links are removed. Two pairs of plates are linked, the fifth stays independent — the player now has to think about move order.

### Hard: 6 plates, a chain of 5 links, 11–14 moves

```json
{
  "start": [0, -1, -3, 3, -2, -2],
  "links": {
    "0": { "1": 1 },
    "1": { "2": 1 },
    "2": { "3": -1 },
    "3": { "4": 1 },
    "4": { "5": -1 }
  },
  "mode": "shared",
  "xp": { "min": 25, "max": 40 },
  "loot_table": "minecraft:chests/ancient_city",
  "loot_rolls": 1,
  "luck_bonus": 1.0
}
```

Verified: `12` moves; skill 1 — `12`, skill 2 — `10`. Alternating `+/-` signs make plates move in opposite directions; almost every plate is dependent.

### Extremely hard: 8 plates, 20+ moves, "nearly impossible" at skill 0

```json
{
  "start": [0, -3, 3, 2, 0, 2, -1, -2],
  "links": {
    "0": { "1": 1, "2": -1 },
    "1": { "3": 1, "4": -1 },
    "2": { "5": 1, "6": -1 },
    "3": { "6": 1 },
    "4": { "7": -1 },
    "5": { "7": 1 }
  },
  "mode": "shared",
  "xp": { "min": 60, "max": 100 },
  "loot_table": "minecraft:chests/ancient_city",
  "loot_rolls": 2,
  "luck_bonus": 2.0
}
```

Verified: `22` moves at skill 0, `22` at skill 1 and `22` at skill 2 — removing the first two links does not make it easier. Only the two tail plates (`6` and `7`) are independent.

Why it is nearly impossible without skill: you must make 22 exact moves in a row without a single rejected move or premature Enter. At skill 0 one mistake resets all plates to the start and breaks the pick; there is no room for trial and error.

## How to make a lock even tougher

- Keep 7–8 plates and at most 1–2 independent ones: the fewer plates you can "set and forget", the harder the lock.
- Give plates two outgoing links and alternate signs (`1` / `-1`). One move then shifts several plates in different directions.
- Tune `start` so the sum of `|start[i]|` is at least 12 and the checker reports a minimum of `20+`. One large `±2` factor usually does not help: it quickly hits a wall and turns the lock into a random-mistake trap.
- Watch the "skill 1/2" columns: if they drop sharply, a spectacular skill-0 lock becomes a toy for an experienced picker. That can be a deliberate skill reward, but make it consciously.
- Use `mode: personal` for personal loot; `mode: shared` for a shared chest. JSON defaults to personal.

## Common mistakes

- Forgot `mode` — the profile silently becomes `personal` even though a shared chest was expected.
- All-zero `start` — the lock is already open, no picking needed.
- Start unreachable because of linearly dependent links (for example, two plates with identical link columns) — the checker says "unreachable", the server only logs a warning.
- `links` keys start at `1` — plates are zero-based; a `"4"` link on a 4-plate lock is ignored as nonexistent.
- Link factor greater than 2 — almost every move hits a wall; the checker warns about it.
- No `/reload` after editing JSON — the server keeps using the old profile.
- Filename with uppercase letters or a hyphen — the profile id may not match what the user types.
