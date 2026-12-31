_Are you a server owner who is sick of adding individual players to each of your 100 Minecraft servers? Wait you only have 2 servers? Well this mod can help you still!_

Introducing Whitelist Sync!
===========================


### A mod that allows you to sync the whitelists, ops list, banned players, and banned IPs from multiple Minecraft servers together using one MySQL db, PostgreSQL db, SQLite db, or the NEW [Whitelist Sync Web](https://whitelistsync.com/getting-started) service!
This mod listens for whitelist, op, ban, and ban-ip changes (using the normal Minecraft commands) on all of your servers and will update all other servers connected to the same database. It runs on Fabric, NeoForge, Forge 1.7.10, and the whole Bukkit family (Spigot, Paper, Purpur & forks).

## Whitelist Sync Web
Whitelist Sync Web is a new service that allows you to sync your whitelist, ops, banned players, and banned IPs across all of your servers in real-time. This service is a paid service, but it does have a free tier for you to try out. This service is the easiest way to sync your servers and requires no setup on your end other than installing the mod and setting the API key. Interested in learning more? [Click here](https://whitelistsync.com/getting-started).

## Support the project
If you like this project and want to support it, consider donating [using this link](https://whitelistsync.com/supporters). Any amount is appreciated!

## Download
All releases can be found on the [Modrinth](https://modrinth.com/mod/wlsync2) page, on [CurseForge](https://www.curseforge.com/minecraft/mc-mods/whitelistsync2), or on the [GitHub releases page](../../releases) (every jar for every loader + MC version). The Bukkit/Paper plugin jars are not published on CurseForge.

## Support/Questions/Feedback
For issues with the mod please open an issue on [GitHub](https://github.com/rmnaderdev/Whitelist-Sync-2/issues). For other support requests, feature requests, or other general discussion. Please join the [Discord Server](https://discord.gg/7FMJN4kurr).

## Supported Forge Versions
- 1.7.10 (the server must run on Java 8; only needed on the server, not by players)

Other Forge versions were dropped because their toolchain (ForgeGradle) does
not run on Gradle 9. Use the Fabric or NeoForge builds, or the Bukkit-family
plugin instead.
- ~~1.21.x~~
- ~~1.20.x~~
- ~~1.19.x~~
- ~~1.18.2~~
- ~~1.16.5~~
- ~~1.12.2~~

## Supported Fabric Versions
Requires [Fabric API](https://modrinth.com/mod/fabric-api). On 1.20.1 the server must run on Java 21 or newer.

- 26.4.1
- 26.4
- 26.3
- 26.2
- 26.1.2
- 1.21.11
- 1.21.10
- 1.21.8
- 1.21.7
- 1.21.6
- 1.21.5
- 1.21.4
- 1.21.3
- 1.21.2
- 1.21.1
- 1.21
- 1.20.1

## Supported NeoForge Versions
- 26.4.1
- 26.4
- 26.3
- 26.2
- 26.1.2
- 1.21.11
- 1.21.10
- 1.21.9
- 1.21.8
- 1.21.5
- 1.21.4
- 1.21.3
- 1.21.1
- 1.21

## Supported Bukkit Plugin Versions (Spigot, Paper, Purpur & forks)
Two plugin jars, pick one:
- `WhitelistSync-<version>-bukkit-universal.jar` — **universal**: Spigot,
  Paper, Purpur & every other Bukkit fork, MC **1.7.10 through the latest
  release** (verified end-to-end on Paper 1.7.10 through 26.4.1).
- `WhitelistSync-<version>-paper-universal.jar` — **Paper/Purpur only, MC
  1.21+**: same plugin built on the modern Paper API (profile bans store
  uuid + name).

Drop the jar into `plugins/`; the config lands in
`plugins/WhitelistSync2/whitelistsync2-common.toml`.

*Versions not listed above can be requested as an issue. I will try my best to accommodate. Whitelist Sync Web subscribers take priority.*

## Installation

*Note: This mod does not support servers running in offline mode.*

#### For Web Sync (Recommended, easiest setup):
- See the Whitelist Sync Web setup on the [dedicated page](https://whitelistsync.com/getting-started)

#### For SQLite database config (Requires self-hosted SQLite database):
- Download this mod/plugin and add it to your `mods/` folder (Fabric/NeoForge/Forge) or `plugins/` folder (Bukkit-family).
- Run your server once and set up the config (`whitelistsync2-common.toml` in `config/`, or `plugins/WhitelistSync2/` on Bukkit) and configure your database settings and timers.
- NOTE: Be sure to make the database path the same for all the servers you want to link together!
- SQLite is the default mode (`databaseMode = "SQLITE"`).
- When the server runs it is going to make a new database unless one already exists. If you want to push your current whitelist to the new database use `/wl push` then you can start all of your other servers and they will sync to the database.

#### For MySQL database (Requires self-hosted MySQL database):
- Download this mod/plugin and add it to your `mods/` folder (Fabric/NeoForge/Forge) or `plugins/` folder (Bukkit-family).
- Run your server once and set up the config (`whitelistsync2-common.toml` in `config/`, or `plugins/WhitelistSync2/` on Bukkit) and configure your database settings and timers.
- Set `databaseMode = "MYSQL"` and fill in the `[mySQL]` section of the config.
- Set up your mySQL database IP, port, and authentication as well as the Sync Timer.
- Run server and make sure the database connects. **Note:** Mod will make its own database and table for you or connect to an existing one.
- Push your existing whitelist to the database (`/wl push`) or pull changes from your database (`/wl sync`).
- Enjoy!

#### For PostgreSQL database (Requires self-hosted PostgreSQL database):
- Set `databaseMode = "POSTGRESQL"` and fill in the `[postgresql]` section of the config (IP, port, database name, schema, username, password).
- **Note:** The database itself must already exist. The mod creates the schema and tables for you.
- Push your existing whitelist to the database (`/wl push`) or pull changes (`/wl sync`).

## Choosing what to sync
The whitelist is always synced. Everything else is off by default and is turned on in `whitelistsync2-common.toml` (restart the server after changing it):

| List | MySQL / PostgreSQL / SQLite | Web |
|------|-----------------------------|-----|
| Ops | `syncOpList` in `[general]` | `syncOpList` in `[general]` |
| Banned players | `syncBannedPlayers` in `[general]` | `webSyncBannedPlayers` in `[web]` |
| Banned IPs | `syncBannedIps` in `[general]` | `webSyncBannedIps` in `[web]` |

With a self-hosted database, the mod polls for changes and updates the local server lists accordingly. The interval is `syncTimer` in `[general]` (in seconds, 60 by default). Whitelist Sync Web updates in real time instead.

## Commands
These require operator permission level 3 on Fabric/NeoForge/Forge, or the `whitelistsync2.admin` permission (given to ops by default) on Bukkit-family servers. Without a list name, `sync` and `push` cover every list enabled in the config.

- /wl sync [whitelist|ops|banned-players|banned-ips] | Refreshes local synced data from database.
- /wl push [whitelist|ops|banned-players|banned-ips] | Pushes local server data to the database. Use this if you want to update the database with the current server data.
- /wl restart | Restarts the sync thread. Useful if the sync thread stops or has issues.

## Legacy Commands (For v2.6.0 and below ONLY!)

#### Whitelist Control
- /wl add &lt;player&gt; | Adds a specified player to whitelist. (**Use this instead of /whitelist add**)
- /wl remove &lt;player&gt; | Removes a specified player from the whitelist. (**Use this instead of /whitelist remove**)
- /wl list | Lists users whitelisted across all servers.
- /wl sync | Pulls whitelist from the database and updates the local server whitelist.
- /wl push | Pushes local server whitelist to the database and merges them in. (Versions before v1.5.0 use /wl copyServerToDatabase)

#### Op Control
- /wlop op &lt;player&gt; | Ops a specified player. (**Use this instead of /op**)
- /wlop deop &lt;player&gt; | De-ops a specified player. (**Use this instead of /deop**)
- /wlop list | Lists users who are ops across all servers.
- /wlop sync | Pulls list of ops from the database and updates local server ops.
- /wlop push | Pushes local server ops to database and merges them in. (Versions before v1.5.0 use /wlop copyServerToDatabase)

Please post your bugs to [GitHub](https://github.com/rmnaderdev/Whitelist-Sync-2/issues "GitHub") or better yet make a pull request!