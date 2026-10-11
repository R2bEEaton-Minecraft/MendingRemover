# MendingRemover (26.1 - 26.3 port, Fabric and NeoForge)

Removes the Mending enchantment from the game.

Original mod by Samxel, Thomsonsamson. Ported to Minecraft Java 26.1, 26.2 and 26.3 for Fabric and NeoForge by R2bEEaton
(client: TrailforgeSTU). License: MIT (as in the original NeoForge source).

## What it does

Config `foundInChests` (default `false`):

| Behavior | `foundInChests=false` (hard removal) | `foundInChests=true` |
| --- | --- | --- |
| Mending stripped from player inventories (login, every 200 ticks, on damage) | yes | no |
| Mending stripped from player inventory and container slots when a container opens | yes | no |
| Enchanted books that held only Mending are deleted, tools/armor just lose Mending | yes | no |
| Mending book in an anvil gives no result | yes | no |
| XP orbs do not repair gear via Mending (XP goes to the player instead) | yes | no |
| Items with only Mending lose the enchant glint | yes | no |
| Mending books hidden from creative tabs and search | yes | no |
| Fishing loot stripped of Mending | yes | no |
| Librarians never offer a Mending trade | yes | yes (always) |

### How villager trades work in 26.x

Trades are data driven since 26.1 (`villager_trade` / `trade_set`), so the old `VillagerTradesEvent` approach is gone. Two layers:

1. The mod ships `data/minecraft/tags/enchantment/tradeable.json` which removes `minecraft:mending` from `#minecraft:tradeable`
   (the pool random librarian books are drawn from). Fabric uses the Fabric API tag key `fabric:remove`, NeoForge uses `remove`.
2. A mixin on `VillagerTrade.getOffer` replaces any offer that still sells a Mending book with a plain Book for 5 emeralds
   (what the original did). This catches trades that name Mending directly, e.g. the experimental `trade_rebalance` data pack
   (swamp librarian level 5), and covers old Fabric API versions that do not support `fabric:remove`.

### Config

* Fabric: `config/mendingremover.json`, `{ "foundInChests": false }` (created on first start).
* NeoForge: `config/mendingremover-startup.toml`, `[general] foundInChests = false`.

## Supported versions

One jar per loader covers 26.1 through 26.3 (compiled against 26.1.2, the oldest; Mojang names, no obfuscation mappings, so the
same mixin targets exist in all three).

"Server booted + self test" means a dedicated server started with the final jar, no mixin/registry errors, plus the in-server
self test described below passed in all three scenarios (hard removal, `foundInChests=true`, hard removal with the `trade_rebalance` data pack).
"Built" only means it compiled. See "Testing" for what was not tested.

| Loader | Minecraft | Loader / API version used | Tested |
| --- | --- | --- | --- |
| Fabric | 26.1.2 | Loader 0.19.5, Fabric API 0.155.3+26.1.2 | server booted + self test (compile target) |
| Fabric | 26.2 | Fabric API 0.161.0+26.2 | server booted + self test |
| Fabric | 26.3 | Fabric API 0.162.0+26.3 | server booted + self test |
| Fabric | 26.1, 26.1.1 | Fabric API 0.145.1 / 0.145.4 | server booted + self test, with one known difference (see results) |
| NeoForge | 26.1.2 | 26.1.2.116 (stable) | server booted + self test (compile target) |
| NeoForge | 26.2 | 26.2.0.90 (stable) | server booted + self test |
| NeoForge | 26.3 | 26.3.0.76 (stable; earlier 26.3.0.x builds were betas) | server booted + self test |
| NeoForge | 26.1, 26.1.1 | 26.1.0.19-beta / 26.1.1.15-beta (only betas exist) | server booted + self test |

Forge is not supported (not requested).

## Build

Needs JDK 25 (26.x requires Java 25). JDK 21 may be your default `JAVA_HOME`, so set it explicitly:

```
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-25.0.0.36-hotspot
cd fabric   && gradlew.bat build     (jar in fabric/build/libs)
cd neoforge && gradlew.bat build     (jar in neoforge/build/libs)
```

Two standalone Gradle projects (Gradle 9.8.0 wrappers, Fabric Loom 1.18.4, ModDevGradle 2.0.148). To compile/run against another
version: `gradlew build -Pminecraft_version=... -Pfabric_version=...` (Fabric) or `-Pminecraft_version=... -Pneo_version=...` (NeoForge).

## Testing

`scripts/` boots real dedicated servers (port 25601, offline mode, RCON 25611) with the built jar plus a self test mod
(`selftest/`, not shipped). The self test runs on the server at startup and logs `SELFTEST PASS/FAIL` lines:

* mixin target classes load (all mixins transform) and no startup errors
* `#minecraft:tradeable` excludes Mending but keeps other enchantments
* 2800 librarian villagers (all types, levels 1-5) never offer Mending; `trade_rebalance` swamp level 5 Mending trade becomes a Book trade
* `hasFoil`, creative tab and creative search contents (via `CreativeModeTabs.tryRebuildTabContents`)
* anvil with a Mending book (and a Sharpness book as control)
* XP orb on a damaged Mending sword (gear not repaired, XP still given)
* a mock player joining through `PlayerList.placeNewPlayer` (the real login path) with Mending in saved player data
* opening a chest menu, taking damage, and the 200 tick periodic strip on a player that is in the player list and ticking
* fishing loot (test data pack forces a Mending book + a cod)
* the same checks inverted for `foundInChests=true`

Run: `scripts/run-fabric-selftest.sh` and `scripts/run-neoforge-selftest.sh` (JDK 25 path is hardcoded in `scripts/lib-server.sh`).

Not tested: a real game client (client run in this environment hung at resource loading without a usable display), so the
creative-tab and glint mixins were only exercised through the same server-side code paths, not visually.
Fabric `ServerPlayConnectionEvents.JOIN`/NeoForge `PlayerLoggedInEvent` were exercised through a mock connection, not a real network client.

## Final test results (final 1.0.0 jars, each cell = self test checks passed / failed)

Scenarios: hard = `foundInChests=false`, chests = `foundInChests=true`, rebalance = hard + experimental `trade_rebalance` data pack.
Every run: dedicated server booted with no mixin/registry errors and shut down cleanly via RCON.

| Loader | MC | hard | chests | rebalance |
| --- | --- | --- | --- | --- |
| Fabric (API 0.155.3) | 26.1.2 | 34/0 | 34/0 | 35/0 |
| Fabric (API 0.145.1) | 26.1 | 33/1 (*) | 33/1 (*) | 34/1 (*) |
| Fabric (API 0.145.4) | 26.1.1 | 33/1 (*) | 33/1 (*) | 34/1 (*) |
| Fabric (API 0.161.0) | 26.2 | 34/0 | 34/0 | 35/0 |
| Fabric (API 0.162.0) | 26.3 | 34/0 | 34/0 | 35/0 |
| NeoForge 26.1.0.19-beta | 26.1 | 34/0 | 34/0 | 35/0 |
| NeoForge 26.1.1.15-beta | 26.1.1 | 34/0 | 34/0 | 35/0 |
| NeoForge 26.1.2.116 | 26.1.2 | 34/0 | 34/0 | 35/0 |
| NeoForge 26.2.0.90 | 26.2 | 34/0 | 34/0 | 35/0 |
| NeoForge 26.3.0.76 | 26.3 | 34/0 | 34/0 | 35/0 |

(*) The only failing check is "tag `tradeable` excludes Mending": Fabric API 0.145.x ignores `fabric:remove`. Librarians still never
offer Mending because the `VillagerTrade` mixin swaps those offers for Book trades. Use a newer Fabric API on 26.1.x for the tag edit.


## Changes vs the original

* Villager trades: `VillagerTradesEvent` (NeoForge) and the 1.20 Fabric trade mixins do not exist in 26.x; replaced by the tag edit + `VillagerTrade.getOffer` mixin described above.
* Only-Mending enchanted books are now actually deleted. In the original NeoForge source the "only Mending" check ran after Mending was stripped, so it never fired and left empty enchanted books behind. Tools and armor with Mending are kept (they only lose the enchantment), which matches the original behavior.
* Fishing stripping respects `foundInChests` (the original NeoForge handler ignored the config) and handles every caught item, not only the first.
* The XP orb mixin still targets `ExperienceOrb.repairPlayerItems(ServerPlayer, int)`, unchanged in 26.1 - 26.3.
* Fabric config is a plain JSON file (no config library). Fabric rewritten from scratch for 26.x (Mojang names, Loom without remapping).

## Known issues

* Fabric API older than the one that added `fabric:remove` to tag files (checked: 0.145.x does not have it, 0.155.3+ does): Mending can still be rolled for librarian books and is then replaced by a Book trade instead of another random enchantment.
* The Armorer swamp trade in the experimental `trade_rebalance` pack sells armor with Mending; the mod does not touch that trade, the Mending is stripped from the item in your inventory at the next check.
* Hard removal also covers loot generated by structure chests only when a player opens them or picks the item up (same as the original).
