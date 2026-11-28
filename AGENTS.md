# AGENTS.md

## Project shape
- Single-module NeoForge 1.21.1 mod: ModDevGradle 2.0.149, Gradle 9.2.1, Java 21 toolchain (auto-provisioned via the foojay resolver in `settings.gradle`). No CI, lint/format config, or unit test sources.
- Only Java source is `src/main/java/ru/b4lmor/lockpick/GothicLockPicking.java`: `@Mod` class holding `MODID` and an empty FML-injected constructor. Base package `ru.b4lmor.lockpick` should match `mod_group_id` in `gradle.properties`.
- Lombok is applied via the `io.freefair.lombok` plugin in `build.gradle`; do not add Lombok `compileOnly`/`annotationProcessor` entries to the `dependencies` block.

## Commands
- `sh gradlew build` — full build. The wrapper is checked out without the execute bit, so `./gradlew` fails with permission denied.
- Dev runs: `sh gradlew runClient`, `runServer`, `runData`, `runGameTestServer`; default game directory is `run/`.
- `runGameTestServer` exits after tests and crashes when no gametests are registered (currently none). The other runs enable gametests for namespace `gothiclockpicking` (usable via `/test`).
- `generateModMetadata` expands `src/main/templates/META-INF/neoforge.mods.toml` using `gradle.properties` into `build/generated/sources/modMetadata`; edit the template, not the generated file. IDE sync runs this task automatically.
- `sh gradlew generateModels` runs `scripts/generate_models.py` with Python 3 and writes `plate.json`/`pin.json` into `src/main/resources/assets/gothiclockpicking/models/lockpick/`. It is a manual task (not part of `build`) and is up-to-date checked against the script and output dir.

## Gotchas
- `mod_id=gothiclockpicking` in `gradle.properties` must stay in sync with `GothicLockPicking.MODID`, `gothiclockpicking.mixins.json`, and the `assets/gothiclockpicking` / lang namespaces; the mixin config is declared by the mods.toml template.
- Data generation writes to `src/generated/resources`, which is a main resource root; `*.bbmodel` files are excluded from jars.
- Declare optional runtime-only mod dependencies via the `localRuntime` configuration, not `runtimeOnly`, so they are not published as dependencies.
- `README.md`, the lang file, and the mods.toml template still contain MDK example text; don't treat them as project-specific requirements.
