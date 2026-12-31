# Changelog

## [2.11.0](https://github.com/rmnaderdev/Whitelist-Sync-2/compare/v2.10.0...v2.11.0) (2026-12-31)


### Features

* add bukkit-family plugin modules ([141c15a](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/141c15a17d9b994fa8dfbc1561b2beb093e25a8a))
* add Forge 1.7.10 support ([30e96d4](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/30e96d46075184b7fea47f6b32cec715aa73b874))
* add Forge 1.7.10 support ([47deb25](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/47deb257cb2c24f361438e5894618fe5db2c17a5))
* add support for Minecraft 26.4 and 26.4.1 ([35d17df](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/35d17dfb8103e0385a006f90fb60c8ae002ca7d5))
* add support for Minecraft 26.4 and 26.4.1 ([91a5f04](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/91a5f04c1e0829dc16eb5f5096969c9520ebee21))
* Bukkit-family plugin modules, core sync refactor, JPMS/classloader fixes ([15630d6](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/15630d679a3ea24a3e870f9990b968ea53ad993a))
* command sync honors permissions granted by permission plugins ([39fb00f](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/39fb00f0816423089d0df375d83fa3014d86c46b))


### Bug Fixes

* add missing ban sync and MySQL SSL settings to default config ([baf6856](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/baf6856c854ad947cb55229f343b8cffe970fd5c))
* apply synced changes on the main thread on Fabric and NeoForge ([4862bab](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/4862bab7e759b7e7e43299f9208693b3a352538c))
* apply synced changes on the main thread on Fabric and NeoForge ([2aca202](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/2aca202df51b80449c26dfc90ef3659e90b01072))
* **ci:** make publishing a release safe to retry ([4e2fba2](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/4e2fba23ea51edffdf920a3c9a907a57054d7958))
* **ci:** make publishing a release safe to retry ([cf0ff62](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/cf0ff62c89f0274b57a2f12c38364160d551270f))
* config file could be saved incomplete on first start ([b460910](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/b460910964fdbca6bad536c7f489d6b823364f20))
* correct the outdated mod description ([7c20892](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/7c20892a68ec48dff4371feb1eb5e843b8b839cc))
* correct the outdated mod description ([b6f6be0](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/b6f6be0838471e768d19bcaff23c41fd3e299093))
* document sync settings in the README and default config ([fce71dc](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/fce71dcf51db27d57d824764818ac9e8401ec35b))
* Forge 1.7.10 module failed to build from a clean checkout ([ce1536d](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/ce1536d1c5a4a482d02011d3b439f71cc565fd3e))
* github release job no longer collides with release-please ([350019f](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/350019fa7fe486d21eefce25ff93e85d6b0a56ce))
* jar destinationDirectory broke with module dir restructure ([5a8fe58](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/5a8fe58fe0831db052112d56cd0df0d10b6f14a6))
* keep player names when syncing large lists to Bukkit and Paper ([b164a21](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/b164a214682a36e2d4724ad38a1ca1d58dc17b6d))
* keep player names when syncing large lists to Bukkit and Paper ([32368ac](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/32368acaf217b91927000d68ac1f612793b80373))
* keep shaded deps from clashing with NeoForge JPMS modules ([728bdcc](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/728bdcc3ec8668e971b1eca272525ba04bbc4eb9))
* large syncs no longer freeze Forge 1.7.10 servers ([b615510](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/b61551081e9618570a916be6af1b535d693c8d06))
* large syncs no longer freeze Forge 1.7.10 servers ([5cbd121](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/5cbd121d1bdd650905d6cf8a017912f1bdcf2ff2))
* op and ban sync no longer stops on 1.7.10 servers with an op ([cc1d8b4](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/cc1d8b4e227a0a14d24c4b13e9a249ad2fec86b2))
* release-please fails on forks without PAT secret ([a6972e7](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/a6972e730f05aa52a89b3d7a7937f5f97ce94a76))
* **sqlite:** load bundled driver via isolated classloader ([0a942ec](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/0a942eccaa37ddab8177b7e2b8fddd80c69a2178))
* **sqlite:** use platform/extension parent for isolated driver loader ([4805d37](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/4805d37874aa6317ec2647e5a66814aecb7d50ab))
* stop Bukkit and Paper servers freezing when a command runs during a sync ([5bef40d](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/5bef40d23d764f3419ebc13c556de1504bae1fd0))
* stop Bukkit and Paper servers freezing when a command runs during a sync ([51ee390](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/51ee39093f9e4f0c2822323b7924978e20a781ee))
* sync vanilla commands sent over RCON on Bukkit and Paper ([6b1e9bd](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/6b1e9bdf0214aece7cd3bdfc2a765c59509ea882))
* synced entries for unknown players lost their names and broke on restart ([f46828e](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/f46828efa501af823917b85f90efd916aa0f1436))
* three sync bugs (RCON commands, 1.7.10 ops, incomplete config) ([244235e](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/244235e68fd67722fbe1833dd1ef5e9b0c519726))

## [2.10.0](https://github.com/rmnaderdev/Whitelist-Sync-2/compare/v2.9.0...v2.10.0) (2026-10-22)


### Features

* add ban sync for mysql and sqlite ([a045ada](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/a045ada35090bc8bfda495bd540f35dd4580d045))
* Add Fabric 26.3 module ([8a3784a](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/8a3784a1a6cc54b43f8002c234e26f9a888fd456))
* add Gradle task to scaffold new MC versions ([7457db8](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/7457db875e819be341d3a402089e7bb1327b557c))
* Add NeoForge 26.3 module ([c80e22d](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/c80e22d63d3100ec59ead1c8af2e0e9661234b48))
* added postgres db support ([5147ea1](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/5147ea1174c18bf529813a54e5f2f490e08f6707))
* centralize supported versions and dynamic module selection ([473a85f](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/473a85f9fb889ea3b1744f81383c184d8712c8fb))


### Bug Fixes

* Concurrency ([bfb44d2](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/bfb44d260b50ec67a4ca33fe5b0c610c37136634))
* Correct version string conversion in NeoForge ServerControl ([8a772fc](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/8a772fc10b5909b0ca78926c3fab7c1fe423da98))
* Enable and fix version checking for existing Fabric modules ([9e9ce98](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/9e9ce983c879015098b39ea76509fa1d38f190c3))
* gate bans by active mode not web only ([bb1f403](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/bb1f4033f3d98495654380497f785c8a9e551b15))
* Incorrect logging ([a3d7dd9](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/a3d7dd925e32aed93707c586ecaa7a75f44d46c3))
* json reader crash on shaded gson 2.8.5 ([7a4310f](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/7a4310f5c3c5468c9a8ada0cb1b2cdaf7ed80714))
* **postgres:** need to use rs.getBoolean instead of rs.getInt for binary column ([74870fb](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/74870fb29dc5c18b1a709d9071325d40e942c9c4))
* Removed hardcoded useSSL url parameter from mysql connection string. Make it configurable. ([0da98ef](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/0da98eff4b913d2792f717b7bf1ac0ff8df4e3c2))
* Unperforming O(n2) sync logic. Use hash set instead of scanning entire list each loop ([e2a0206](https://github.com/rmnaderdev/Whitelist-Sync-2/commit/e2a0206467a74d15824354568dc4347af54d266f))

## [2.9.0] - 2026-07-06
- Added support for new Minecraft versions for NeoForge and Fabric:
  - fabric-26.1.2
  - fabric-26.2
  - neoforge-26.1.2
  - neoforge-26.2
- Removed Forge subprojects — ForgeGradle is not compatible with Gradle 9.
- Deduplicated multiversion sources and build scripts into shared Fabric/NeoForge build logic.
- Reworked CI into a per-subproject matrix build on Java 21 + 25 to fix OOM and support MC 26.x.
- Fixed NeoForge 26.2 coremod conflict by relocating the bundled Gson.

## [2.8.3] - 2025-12-14
- Added support for new Minecraft versions for NeoForge and Fabric:
  - fabric-1.21.11
  - neoforge-1.21.11
- Added SQLite and MySQL database drivers back into the mod jar. **External connector mod jars are no longer required.**
- Refactored package names to be consistent across all versions and loaders.
- Fixed bug with command mixin not casting to correct object type causing error on command execution.
- Fixed version checker not working.
- Fixed issue reading banned player and ip json when it contains a record with no reason.

## [2.8.2] - 2025-10-17
Added support for new Minecraft versions for NeoForge and Fabric:
- fabric-1.21.6
- fabric-1.21.7
- fabric-1.21.8
- fabric-1.21.10
- neoforge-1.21.8
- neoforge-1.21.9
- neoforge-1.21.10

Bug fixes:
- Fixes [#33](https://github.com/rmnaderdev/Whitelist-Sync-2/issues/33) [MySQL] Unable to create database when database name contains '-' character

*Forge is no longer going to be actively supported due to ForgeGradle not being compatible with Gradle v9.*
