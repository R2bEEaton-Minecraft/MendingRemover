# MendingRemover 2.0

Removes the Mending enchantment from Minecraft, or limits it, on Forge, NeoForge and Fabric.

Original mod by Samxel, Thomsonsamson and catman0221. Ports and config options by R2bEEaton. License: MIT.

## Jars

| Jar | Minecraft | Java | Also needs |
| --- | --- | --- | --- |
| `mendingremover-2.0.0-forge-mc1.20.1+1.20.4.jar` | 1.20.1, 1.20.4 | 17 | Forge 47+ / 49+ |
| `mendingremover-2.0.0-neoforge-mc1.21-1.21.11.jar` | 1.21 - 1.21.11 | 21 | NeoForge |
| `mendingremover-2.0.0-fabric-mc1.21-1.21.11.jar` | 1.21 - 1.21.11 | 21 | Fabric Loader 0.16.14+, no Fabric API |
| `mendingremover-2.0.0-neoforge-mc26.1-26.4.jar` | 26.1 - 26.4 | 25 | NeoForge |
| `mendingremover-2.0.0-fabric-mc26.1-26.4.jar` | 26.1 - 26.4 | 25 | Fabric Loader 0.19+, no Fabric API |

On Forge and NeoForge install the mod on the server and on clients.

## Config

With every option at its default, Mending is removed completely. Each option is opt-in.

| Key | Default | Meaning |
| --- | --- | --- |
| `foundInChests` | `false` | Mending can be found in loot (chests, fishing, mob drops) and works |
| `villagerTrades` | `false` | Librarians may sell Mending books |
| `anvil` | `auto` | Using Mending in an anvil: `auto` (only when Mending is in the game), `on`, `off` |
| `keepExistingMending` | `false` | Gear and books players already have keep their Mending, and it keeps working |
| `slowMending` | `false` | Keep Mending in the game, but make it repair slower |
| `slowMendingPercent` | `50` | Repair speed while `slowMending` is on, 1 to 100 percent of normal |
| `allowedItems` | empty | Keep Mending in the game, only on these items, for example `elytra` |

Files: `config/mendingremover-common.toml` (Forge, NeoForge; under `[general]`), `config/mendingremover.properties` (Fabric).
These are the files the earlier releases wrote, so an existing `foundInChests` setting carries over. Restart after editing.

How the options combine:

* Mending is "in the game" if `foundInChests`, `slowMending`, `villagerTrades` or `allowedItems` is set.
* `slowMending` and `allowedItems` bring Mending back into loot, since it has to be obtainable.
* `villagerTrades` on its own makes librarians the only new source. No other option turns librarian trades on.
* `allowedItems` also takes Mending off other items people already have, unless `keepExistingMending` is on.
* Books are only carriers: an allow list never strips Mending from a book while Mending is in the game.

## What happens when Mending is removed

* It is left out of random loot when the loot is generated, so chests, fishing and mobs roll something else. A check on every
  loot table output catches tables that name Mending directly (a book that held only Mending comes out as a plain Book).
* Items players already have lose it when they join, when they open any container, and every 10 seconds. Tools and armor are
  kept; a book that held only Mending becomes a plain Book.
* XP goes to the player instead of repairing.
* The anvil gives no result for a Mending book, Mending books are hidden from the creative inventory, and an item with only
  Mending has no glint.
* A villager offer that already sells Mending becomes "5 emeralds for a Book" when the trade screen opens.

Cleanup compared with the earlier releases: the inventory is no longer scanned on every damage event. The other checks above
cover the same items. No speed difference has been measured.

On multiplayer the glint and the creative inventory are drawn by the client, so they follow the client's own config file.

On Forge 1.20.1 the earlier release removed Mending from the game's registry. This version keeps it registered and blocks it at
every source, so the options can turn it back on.

## Build

Run Gradle with JDK 25 (the Forge and 1.21 projects still compile for Java 17 and 21 through toolchains).

| Folder | Builds | Jar |
| --- | --- | --- |
| `forge-1.20/` | `gradlew build` | `build/libs/` |
| `neoforge-21/`, `fabric-21/` | `gradlew build` | `build/libs/` |
| `neoforge-26/`, `fabric-26/` | `gradlew build` | `build/libs/` |

`core/` holds every config decision (plain Java, tested by `scripts/test-core.sh`). `common/` holds the code shared by the four
1.21+ jars. `forge-1.20/` has its own code because 1.20 stores enchantments differently.

## Testing

Each jar is booted on a real dedicated server with a self test mod (`selftest/`, not shipped) on the Minecraft versions it
claims. For every combination of options the test checks loot, inventory and container cleanup, glint, creative inventory,
anvil, XP repair and speed, and villager trades; then login and the 10 second check. Two more boots check that a non-default
config file is read and that the experimental `trade_rebalance` pack's Mending trade is handled (not on 1.20.1, which has no
such pack).

```
bash scripts/test-core.sh
bash scripts/build-21.sh neoforge && bash scripts/matrix-21.sh neoforge      # likewise fabric
cd fabric-26 && ./gradlew build selftestJar && cd .. && bash scripts/matrix-26.sh fabric   # likewise neoforge
bash scripts/run-selftest.sh forge 1.20.1 47.4.28 <mod jar> <selftest jar>
bash scripts/package.sh
```

**Not tested:** a real game client. Players in the tests are mock connections, so nothing was checked visually (glint,
creative screen) or over a real network. `docs/client-checklist.md` lists what to click through.

## Test results

Run on 2026-12-16 with the jars named above. Cells are checks passed / failed.

| Jar | Minecraft | Loader (NeoForge, Forge) or Fabric API used | All options | Config file | Trade rebalance |
| --- | --- | --- | --- | --- | --- |
| Forge 1.20 | 1.20.1 | 47.4.28 | 336/0 | 1/0 | no such pack |
| | 1.20.4 | 49.2.13 | 336/0 | 1/0 | 3/0 |
| NeoForge 1.21 | 1.21, 1.21.1 | 21.0.167, 21.1.268 | 326/0 | 1/0 | 3/0 |
| | 1.21.2, 1.21.3, 1.21.4 | 21.2.1-beta, 21.3.100, 21.4.161 | 326/0 | 1/0 | 3/0 |
| | 1.21.5, 1.21.6, 1.21.7, 1.21.8 | 21.5.101, 21.6.20-beta, 21.7.25-beta, 21.8.57 | 326/0 | 1/0 | 3/0 |
| | 1.21.9, 1.21.10, 1.21.11 | 21.9.16-beta, 21.10.64, 21.11.48 | 326/0 | 1/0 | 3/0 |
| Fabric 1.21 (Loader 0.19.5) | 1.21 to 1.21.11, all twelve | 0.102.0 to 0.141.7 | 326/0 | 1/0 | 3/0 |
| NeoForge 26 | 26.1, 26.1.1, 26.1.2 | 26.1.0.19-beta, 26.1.1.15-beta, 26.1.2.116 | 326/0 | 1/0 | 3/0 |
| | 26.2, 26.3, 26.4 | 26.2.0.90, 26.3.0.76, 26.4.0.34-beta | 326/0 | 1/0 | 3/0 |
| Fabric 26 (Loader 0.19.5, 0.20.1 on 26.4) | 26.1, 26.1.1, 26.1.2 | 0.145.1, 0.145.4, 0.155.3 | 326/0 | 1/0 | 3/0 |
| | 26.2, 26.3, 26.4 | 0.161.0, 0.162.0, 0.169.4 | 326/0 | 1/0 | 3/0 |

Older loader builds than the ones listed were not tried. 26.4.1 was still a release candidate and was not tested.
