# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Whitelist Sync 2 is a Minecraft mod that synchronizes whitelists, ops, and bans across multiple servers via MySQL, PostgreSQL, SQLite, or a proprietary cloud web service (Whitelist Sync Web).

**Supported loaders:** Fabric, NeoForge, Forge (1.7.10 only — newer Forge versions were removed because ForgeGradle can't run on Gradle 9), plus two Bukkit-family plugins: `bukkit/` (universal jar for Spigot, Paper, Purpur & forks, MC 1.7.10 through latest) and `paper/` (Paper-exclusive API, Paper+Purpur, MC 1.21+)
**MC versions (mods):** 1.7.10 (Forge only), 1.20.1 (Fabric only), 1.21.x and 26.x, one subproject per version — `versions.properties` is the authoritative list
**Current version:** see `version.txt` (managed by release-please — don't edit it by hand or add `mod_version` to `gradle.properties`)

## Build Commands

```bash
./gradlew build                                      # Latest Fabric and NeoForge + bukkit + paper + core tests
./gradlew build -Pmc=all                             # Everything in versions.properties (slow)
./gradlew :fabric-1.21.8:build -Pmc=fabric-1.21.8    # One subproject
./gradlew :forge-1.7.10:build -Pmc=forge-1.7.10      # Forge
./gradlew :WhitelistSyncCore:test                    # Core unit tests only
./gradlew :e2e:test -Pmc=fabric-1.21.8 -Pe2e=fabric-1.21.8  # Real-server tests (needs Docker)
./gradlew :e2e:test -Pmc=bukkit -Pe2e=bukkit-1.8.8   # Same, universal plugin on a 1.8.8 server
./gradlew serversUp "-Pservers=fabric-1.21.8,bukkit-1.8.8"  # Local test servers to join by hand (needs Docker)
./gradlew serversDown                                # Stop them (-Pwipe also deletes worlds and databases)
./gradlew verifyPublishing -PwithoutTokens           # Check publishing settings against Modrinth, uploads nothing
./gradlew clean                                      # Delete /target
./gradlew copyConfigToRun                            # Copy default config into run/config of selected mod modules (overwrites)
```

**Module selection:** `settings.gradle` only includes the modules picked by `-Pmc=...`, else `mc=...` in the gitignored `local.properties`, else `latest`. Values: `latest`, `all`, `bukkit`, `paper`, MC versions (`1.21.8,26.2`) or exact modules (`fabric-1.21.8`). `latest` leaves out Forge, which needs Gradle itself to run on JDK 25 (so `all` needs it too). Running a task on an unselected module fails with "project not found". In PowerShell, quote the argument: `"-Pmc=1.21.8,26.2"`.

**Tests:** JUnit 5 tests in `WhitelistSyncCore/src/test` cover parts of the core (config, API client, SSL, blank player names, main-thread changes). Building a single module does not run the core tests.

**End-to-end tests:** `e2e/` runs a built jar on a real server in Docker (Testcontainers + `itzg/minecraft-server`) against PostgreSQL: boot, vanilla commands from console and RCON, database changes pulled to the server, and `/wl`. `-Pe2e` takes `fabric-<mc>`, `neoforge-<mc>`, `forge-<mc>`, `paper-<mc>` or `bukkit-<mc>` (for the plugins the version only picks the server; both run on Paper). Needs Docker and network access; server logs land in `e2e/build/server-logs/`. If the module isn't selected with `-Pmc`, the jar already in `/target` is tested. Not covered, so verify in-game: commands typed by players, kicking online players, online-mode servers (tests run in offline mode to use made-up names), and MySQL, SQLite and Web modes.

**Local test servers:** `serversUp` (`gradle/test-servers.gradle`) builds the jars and runs one server per selected module in Docker, all syncing through one database: `-Pdb=postgresql` (default), `mysql`, `sqlite` or `web` (needs `webApiHost`/`webApiKey` in `local.properties`). `-Pservers` takes the `-Pmc` values plus plugin server versions (`bukkit-1.8.8`) and replaces `-Pmc`; `-Poffline` allows made-up names. Use them for what e2e doesn't cover. The Compose file is generated into `build/test-servers/`. How a target maps to a jar, image and server settings lives in `gradle/server-targets.gradle`, shared with e2e. Details: `CONTRIBUTING.md`.

**Toolchains:** the Fabric/NeoForge/Forge modules declare a Java toolchain per generation (1.20.1/1.21.x → Java 21, 26.x → Java 25; Forge 1.7.10 → Java 8), auto-provisioned via the foojay resolver. `WhitelistSyncCore`, `bukkit` and `paper` declare none and compile with the JDK running Gradle. Gradle itself runs on JDK 25 (Loom 1.18+ and the Forge plugin require it): `gradle/gradle-daemon-jvm.properties` makes it find or download one, so launching from JDK 21 works. Produced jars land in `/target/WhitelistSync-<version>-<loader>-<mcver>.jar` (plugins: `-bukkit-universal.jar`, `-paper-universal.jar`).

## Architecture

### Core / Platform Split

`WhitelistSyncCore` is a platform-agnostic shadow JAR (**Java 8 bytecode** — it ships inside the Bukkit plugin jar which must load on legacy JVMs; `--release 8` rejects newer JDK APIs, so keep core code Java-8-compatible). Its dependencies are relocated under `net.rmnad.core.shade.*` to avoid conflicts (see `WhitelistSyncCore/build.gradle`), except `org.sqlite`, which must **not** be relocated (its native libraries look up classes by original name). Platform modules implement the `IServerControl` callback interface and wire up Minecraft events.

```
WhitelistSyncCore/src/main/java/net/rmnad/core/
  services/      — DB and sync logic (MySqlService, PostgreSqlService,
                   SqLiteService, WebService — all implement BaseService)
                   + threads (WhitelistPollingThread, WhitelistSocketThread)
  sync/          — SyncActions (vanilla-command intercepts → DB writes, incl.
                   feature-flag checks), SyncCommands (/wl implementation) and
                   MainThreadChanges/MainThreadServerControl (see below);
                   platform files are thin adapters that call into these
  config/        — TOML config parsing (config/ by default, plugins/<name>/ on Bukkit)
  models/        — DTOs: WhitelistedPlayer, OppedPlayer, BannedPlayer, BannedIp, PlayerRef
                   (models/api/ — web service payloads)
  json/          — Vanilla JSON file readers for the server's .json save files
  logging/       — Shared log and command message texts
  callbacks/     — IServerControl interface (platform abstraction boundary)
  WhitelistSyncCore.java  — Orchestrator; initializes service and starts threads
```

### Sync Mechanisms

Two strategies, selected by config:
1. **WebService** → `WhitelistSocketThread` — real-time via SignalR WebSocket (cloud service)
2. **MySqlService / PostgreSqlService / SqLiteService** → `WhitelistPollingThread` — periodic DB polling

### Main thread

Changes from the database must run on the server's main thread: neither the Bukkit API nor Minecraft's player lists are thread-safe, and the core calls `IServerControl` from its sync threads. The mod loaders wrap their `ServerControl` in the core's `MainThreadServerControl` (in `WhitelistSync2`), so `ServerControl` itself just makes the change. It runs them through the server's own task queue, not tick events: Minecraft 1.21.2+ stops ticking while nobody is online, and a newly whitelisted player could then never join. Forge 1.7.10 has no such queue and never pauses, so its `WhitelistSync2` runs them from a tick event. The Bukkit plugins use `MainThreadChanges` directly, because they look players up before queueing. Both spread large syncs over many ticks and never wait for the main thread: the caller can hold the sync service's lock, which a command on the main thread needs, so waiting deadlocks the server.

### Multi-version layout (IMPORTANT)

Each `fabric-<mcver>` / `neoforge-<mcver>` / `forge-<mcver>` is a separate Gradle subproject living in `<loader>/<mcver>/` (project name keeps the `<loader>-<mcver>` form via projectDir mapping in settings.gradle). Because Mojang changes APIs almost every point release, the setup is deliberately split into **shared** vs **per-version** parts. Know which bucket a file is in before editing:

**Shared build logic** — `gradle/fabric.gradle`, `gradle/neoforge.gradle`, `gradle/forge.gradle`.
Each subproject `build.gradle` is only a `plugins {}` block + `apply from: "$rootDir/gradle/<loader>.gradle"`. The shared script reads per-version values and a generation flag from that subproject's `gradle.properties`:
- Fabric: `fabric_gen=yarn` (Java 21, `net.fabricmc.fabric-loom-remap`, yarn mappings, publishes `remapJar`) or `fabric_gen=mojmap` (Java 25, `net.fabricmc.fabric-loom`, no mappings, publishes `shadowJar`).
- NeoForge: `java_version=21|25`; `parchment{}` is applied only when `parchment_mappings_version` is set.

**Shared sources** (byte-identical across all versions) — edit these ONCE:
- `common/fabric/` — `WhitelistSync2`, `FabricLogger`, `logo.webp`
- `common/neoforge/` — `WhitelistSync2`, `neoforge.mods.toml`, `pack.mcmeta`
- `common/log4j/` — `ForgeLogger`, used by both NeoForge and Forge

**Per-version sources** (genuinely differ per MC version — kept in each subproject's own `src/`) — a fix here may need repeating across the affected versions:
- Fabric: `ServerControl`, `WhitelistSyncCommands`, `mixin/MinecraftCommandMixins`, `fabric.mod.json`, `whitelistsync2.mixins.json`
- NeoForge: `ServerControl`, `WhitelistSyncCommands`, `CommandsListener`

**Forge 1.7.10** — `forge/1.7.10/` holds all its sources, since it is the only Forge version. It builds with RetroFuturaGradle, declared in the module's own `build.gradle` because it needs Gradle on JDK 25. The released jar is `reobfJar`, not `shadowJar`. Only active on dedicated servers.

**Bukkit-family plugins** — `bukkit/` and `paper/` are single modules (no versions): the Bukkit API is stable across MC releases, so plain `compileOnly` + shaded core produces one jar each — no per-version modules. `bukkit/` compiles against `spigot-api:1.8.8` + `--release 8` for Spigot/Paper/Purpur 1.7.10 through latest (no `api-version` in plugin.yml, pre-1.13 compat). `paper/` compiles against `paper-api:1.21.8` + `--release 21`, declares `api-version: '1.21'`, and uses Paper-exclusive APIs (`ProfileBanList` profile bans storing uuid+name, adventure kicks) for Paper/Purpur 1.21+.

`common/bukkit/java/` holds the sources shared by both modules (plugin wiring `AbstractWhitelistSyncPlugin`, `CommandListener`, `WhitelistSyncCommand`, `BukkitLogger`, `OfflinePlayerResolver`) — each module only provides its `IServerControl` impl, a thin plugin subclass, and `plugin.yml`. Both `*ServerControl`s apply every `IServerControl` change on the main thread through the core's `MainThreadChanges` (see "Main thread" above). Vanilla command interception uses `PlayerCommandPreprocessEvent`/`ServerCommandEvent`; `/wl` is a `plugin.yml` command. Both jars share plugin name `WhitelistSync2` (same `plugins/WhitelistSync2/` config folder, can't co-install). settings.gradle includes them for `mc=latest|all|<module>`; versions.properties carries `universal` markers for the CI matrix.

### Adding a new MC version

```bash
./gradlew addMinecraftVersion -PnewLoader=fabric -PnewMc=<new> -PfromMc=<closest existing>
```

This copies the module, rewrites `minecraft_version*`, and appends the version to `versions.properties` (ordered oldest → newest; the last entry is `latest`). Then update the remaining `gradle.properties` values (mappings/loader/API versions, `fabric_gen` or `java_version`), reconcile the per-version source files against the new MC API, add the version to `gameVersions` in `gradle/bukkit.gradle` once the plugin is tested on it, and add it to the README. `settings.gradle` and the workflows read `versions.properties` and need no edits; shared scripts and sources normally don't either. Full steps: `.github/skills/add-minecraft-version/SKILL.md`.

## CI

`build.yml` and `publish.yml` generate their job matrix from `versions.properties`, one job per module, on `ubuntu-latest`.

- **PR builds:** `.github/workflows/build.yml` runs `./gradlew :<module>:build -Pmc=<module>` for every module, plus a `core-tests` job running `:WhitelistSyncCore:test`.
- **Real-server tests:** `.github/workflows/e2e.yml` runs `:e2e:test` on the latest mod versions and the oldest/newest plugin servers for PRs, and on everything nightly, on the release PR and before publishing. `e2e/targets.sh` builds the list from `versions.properties` (all loaders) and the `gameVersions` in `gradle/bukkit.gradle` and `gradle/paper.gradle`.
- **Publishing check:** `.github/workflows/verify-publishing.yml` runs `verifyPublishing` on PRs (not from forks, which have no tokens), nightly and before publishing. It checks both API tokens, every module's Minecraft versions and loaders on Modrinth and CurseForge, and that `version.txt`, the release-please manifest and `CHANGELOG.md` agree. The task and what each module is published as both live in `gradle/publishing.gradle`.
- **Gradle cache:** `.github/workflows/gradle-cache.yml` builds `latest` on pushes to `master` (and twice a week, since GitHub drops caches unused for 7 days) and saves the shared Gradle cache. Build, real-server test and publish jobs only read it. Per-version Minecraft files are excluded to stay under GitHub's 10 GB limit. Keep plugin versions in `settings.gradle` exact (no `-SNAPSHOT` or `+`), or Gradle re-checks them online despite the cache.
- **Published version:** `version.txt` on the `published` branch is the version Whitelist Sync Web tells servers to update to. The `announce` job in `publish.yml` changes it after `confirm` passes, and never to an older version. `version.txt` on `master` is already bumped when the release PR merges, before anything can be downloaded. Don't delete that branch or merge it: it holds only this file.
- **Versioning:** `.github/workflows/release-please.yml` runs on pushes to `master` and maintains the release PR (`version.txt`, `CHANGELOG.md`) from Conventional Commits; merging that PR creates the tag.
- **Releases:** `.github/workflows/publish.yml` triggers on `v*` tags, builds every module, attaches the jars to the GitHub release, and runs `publishUnified` per module (Modrinth + CurseForge; the Bukkit-family plugins go to Modrinth only). The upload waits for the real-server tests to pass on those jars; the GitHub release does not. `publishUnified` uploads the jar already in `/target` (in CI the one the real-server tests ran), never builds one, and fails without a tag, `MODRINTH_TOKEN` or `CF_TOKEN`. Publishing stops at the first failed module; continue with "Re-run failed jobs", which skips what is already uploaded. Modrinth goes first because CurseForge can't be asked what it already has. The last job, `confirm`, runs `confirmPublished`, which checks that every jar is on Modrinth.
