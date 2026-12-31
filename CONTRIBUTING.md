# Contributing

## Contribution policy: a human in the loop

Contributions are welcome, including ones made with AI tools. What this project needs is a person who
is responsible for each contribution and who does the talking.

### What's fine

- Using AI tools (Copilot, Claude, ChatGPT, etc.) to write, refactor, or debug code.
- Using AI to draft or summarize an issue or pull request description, **as long as you have read it and
  it is accurate**. Please mention briefly that the description was AI-assisted.
- Using AI to help you understand the codebase or a review comment.

### What's required

- **A real person submits and owns the contribution.** You must understand every change you submit, be able
  to explain why it's there, and have built and tested it yourself (see the commands below; in-game testing
  is expected for gameplay-facing changes).
- **All conversation is with you, not a bot.** Replies to review comments, questions, and follow-up
  discussion on issues and pull requests must be written by you, in your own words. Short and imperfect is
  far better than polished and generated.
- **Changes made in response to feedback are reviewed by you** before you push them, even if an AI tool
  made the edit.

### What's not allowed

- Bots, agents, or automations that open issues or pull requests, or that post comments, replies, or
  reviews on their own.
- Pasting AI-generated replies into a review conversation in place of your own response.
- Submitting changes you haven't read, built, or tested.

### Enforcement

Issues and pull requests that appear to be driven by an unattended bot, or where review feedback is answered
by generated text, may be closed without further review. Repeated violations may result in being blocked
from the repository. If you're unsure whether something is OK, ask in the issue or pull request.

Dependency and release automation configured by the maintainer (for example, release-please) is exempt.

---

# Local development

## Fast setup (IntelliJ IDEA)

Only the modules you select are loaded, so import doesn't decompile every Minecraft version.
By default **only the latest** Fabric and NeoForge modules and the two plugins are included.

1. Open the repo root as a Gradle project (launching Gradle from JDK 21 is fine: it runs itself on JDK 25, and the Java 8/21/25 toolchains are auto-provisioned).
2. To work on another version, create `local.properties` (gitignored) in the repo root:
   ```properties
   mc=1.21.8
   ```
3. In IntelliJ, click **Reload All Gradle Projects** (Gradle tool window). Only the selected modules appear.

`mc` values (command line `-Pmc=...` overrides `local.properties`):

| Value | Modules loaded |
|-------|----------------|
| `latest` (default) | newest version of Fabric and NeoForge, plus `bukkit` and `paper` |
| `1.21.8` or `1.21.8,26.2` | those versions, for every loader that has them |
| `fabric-1.21.8,neoforge-26.2` | exact modules |
| `forge-1.7.10` | the Forge module |
| `bukkit`, `paper` | the universal Bukkit plugin, the Paper/Purpur plugin |
| `all` | everything in `versions.properties` (slow; only needed to build everything) |

Tip: IntelliJ's Gradle run configurations accept `-Pmc=...` in "Run" arguments; PowerShell users must quote args containing commas/dots, e.g. `"-Pmc=1.21.8,26.2"`.

## Common commands

```sh
./gradlew :fabric-1.21.8:build -Pmc=fabric-1.21.8
./gradlew :neoforge-26.2:runServer -Pmc=neoforge-26.2
./gradlew :WhitelistSyncCore:test
./gradlew :e2e:test -Pmc=fabric-1.21.8 -Pe2e=fabric-1.21.8   # real server, needs Docker
./gradlew copyConfigToRun
```

A project must be selected via `mc` before you can run tasks on it (`:fabric-1.21.8:build` with the default `latest` fails with "project not found").

## Local test servers

Runs the mod on real Minecraft servers in Docker, all syncing through one shared database, so you can join
them with a normal client. Needs Docker running.

```sh
./gradlew serversUp                                              # one server per selected module (see mc above)
./gradlew serversUp "-Pservers=fabric-1.21.8,forge-1.7.10,bukkit-1.8.8"   # exactly these servers
./gradlew serversUp -Pdb=mysql                                   # sync through another database
./gradlew serversDown                                            # stop, keeping worlds and databases
./gradlew serversDown -Pwipe                                     # stop and delete them
```

`serversUp` builds the jars, waits until every server is healthy and prints their addresses
(`localhost:25565` and up, only reachable from your PC). Run it again with the same options after
a code change: only servers whose jar changed restart. Servers no longer in the list are stopped.

| Option | Meaning |
|--------|---------|
| `-Pservers=...` | Same values as `mc`, plus the server version for a plugin (`paper-1.21.4`, `bukkit-1.8.8`; default is the newest it supports). Replaces `-Pmc`. |
| `-Pdb=...` | `postgresql` (default), `mysql`, `sqlite` or `web`. |
| `-Poffline` | Turn online mode off, to join with made-up names or `runClient`. |

Each server uses about 1-2 GB of memory. The whitelist is on, so add yourself on one server first; the others
sync within 5 seconds:

```sh
docker exec whitelistsync-fabric-1.21.8 rcon-cli whitelist add <name>
docker logs -f whitelistsync-fabric-1.21.8
```

Changing `-Pdb` keeps each server's own lists but starts with that database's data. Use `/wl push whitelist` (or `ops`, ...) to fill it.

For `-Pdb=web`, put the address and API key of the web service in `local.properties` (gitignored). A service
running on your own PC works too, with `localhost` in the address. Use a test account: the servers change its
real lists.

```properties
webApiHost=https://localhost:7000
webApiKey=...
```

## Supported versions list

`versions.properties` is the single list of supported versions per loader (oldest -> newest; the last is "latest").
CI and release workflows build/publish one module per entry using `-Pmc=<loader>-<version>`.

## Adding a new Minecraft version

```sh
./gradlew addMinecraftVersion -PnewLoader=fabric -PnewMc=<new> -PfromMc=<closest existing>
```

This copies the closest module, updates `minecraft_version*` and registers it in `versions.properties`.
You then still need to update loader/mappings/API versions in `gradle.properties`, fix per-version sources
for API changes, add the version to `gameVersions` in `gradle/bukkit.gradle` once the Bukkit plugin is tested
on it, and update the README. In Copilot CLI/Chat, the `add-minecraft-version` skill
(`.github/skills/add-minecraft-version/SKILL.md`) automates this using the upstream Fabric/NeoForge templates.
