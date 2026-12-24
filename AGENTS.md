# AGENTS.md

## Project shape
- Single-module NeoForge 1.21.1 mod: ModDevGradle 2.0.149, Gradle 9.2.1, Java 21 toolchain (auto-provisioned via foojay in `settings.gradle`), `.github/workflows/build.yml`. No lint/format config or unit test sources.
- `@Mod` entrypoint is `src/main/java/ru/b4lmor/lockpick/GothicLockPicking.java` with `MODID = "gothiclockpicking"`. Code is split by domain: `api`, `config`, `profile`, `skill`, `registry`, `block`, `blockentity`, `loot`, `network`, `command`, `dungeon`, `client` (`gui`, `render`). Keep common code out of `client`; client-only subscribers use `Dist.CLIENT`.
- Lombok is applied via `io.freefair.lombok` in `build.gradle`; do not add Lombok `compileOnly`/`annotationProcessor` entries to `dependencies`.
- Old `lockpickchest` drafts are not part of the build (the `tmp/` folder is no longer present). All documentation is in `README.md` (standard structure, English) and `CHANGELOG.md`; separate documentation files such as `GUIDE.MD` are forbidden. See root `AGENTS.md` for the workspace standard.

## Commands
- `sh gradlew build` — full build. The wrapper is checked out without the execute bit, so `./gradlew` fails with permission denied.
- Dev runs: `sh gradlew runClient`, `runServer`, `runData`, `runGameTestServer`; default game directory is `run/`.
- `runGameTestServer` exits after tests and crashes when no gametests are registered (currently none). Other runs enable gametests for namespace `gothiclockpicking` (`/test`).
- `generateModMetadata` expands `src/main/templates/META-INF/neoforge.mods.toml` using `gradle.properties` into `build/generated/sources/modMetadata`; edit the template, not the generated file. IDE sync runs it automatically.
- `sh gradlew generateModels` runs `scripts/generate_models.py` with Python 3 into `src/main/resources/assets/gothiclockpicking/models/lockpick/`. It is manual (not part of `build`) and up-to-date checked against the script and output dir.

## Gotchas
- `mod_id=gothiclockpicking` in `gradle.properties` must stay in sync with `GothicLockPicking.MODID`, `gothiclockpicking.mixins.json`, resource/lang namespaces, config file name, and the mods.toml template. Old drafts used `lockpickchest`; do not reintroduce that namespace.
- Data generation writes to `src/generated/resources`, a main resource root; `*.bbmodel` files are excluded from jars. Generated lock models are tracked resources, not ignored.
- Declare optional runtime-only mod dependencies via `localRuntime`, not `runtimeOnly`, so they are not published as dependencies.
- Payload handlers never trust client moves: the server replays them against the profile. `UnlockAttemptPayload`/`LockpickFailPayload` are the only client -> server inputs.
