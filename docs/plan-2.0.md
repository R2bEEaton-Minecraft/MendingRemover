# MendingRemover 2.0 - plan

Order: Thomsonsamson, $300, agreed 2026-12-16. Jars ready Thu 2026-12-17 evening, finished Fri 2026-12-18.
Versions: `reference/client/Mod_Versionen.docx`, plus 26.4, which Ryan added on 2026-12-16.

## Jars

| Jar | Built against | Claims | Mappings at runtime |
| --- | --- | --- | --- |
| forge-1.20 | 1.20.1 | 1.20.1, 1.20.4 (if it boots and passes; else a second jar) | SRG |
| neoforge-1.21 | 1.21.1 | 1.21, 1.21.1, 1.21.4, 1.21.11 (+ others only if tested) | Mojang |
| fabric-1.21 | 1.21.1 | 1.21, 1.21.1, 1.21.4 (+ others only if tested) | intermediary |
| neoforge-26 | 26.1.2 | 26.1 - 26.4 | Mojang |
| fabric-26 | 26.1.2 | 26.1 - 26.4 | Mojang |

## Code layout

- `core/` - pure Java: `MendingRules` (every config decision) and the Fabric `.properties` loader. Used by all five jars.
- `common/` - item helpers and mixins on the data-component API, shared by the four 1.21+ jars. No class that was renamed
  in 1.21.11 (`ResourceLocation`, `Util`, villager package).
- one thin folder per jar: entrypoint + config.
- `forge-1.20/` has its own helpers and mixins (NBT enchantments).

## Config (all loaders; defaults = Mending fully removed)

| Key | Default | Meaning |
| --- | --- | --- |
| `foundInChests` | false | (existing key) Mending appears in loot and works |
| `villagerTrades` | false | librarians may sell Mending |
| `anvil` | "auto" | auto = usable whenever Mending is in the game; "on" / "off" force it |
| `keepExistingMending` | false | gear and books people already have keep it, and it keeps working |
| `slowMending` | false | keep Mending, but repair slower |
| `slowMendingPercent` | 50 | 1-100 |
| `allowedItems` | [] | keep Mending, only on these items (e.g. `minecraft:elytra`) |

"In the game" = `foundInChests`, `villagerTrades`, `slowMending` or a non-empty `allowedItems`.
Loot has Mending with any of those except `villagerTrades` alone.

Existing files keep working: `mendingremover-common.toml` (Forge, NeoForge), `mendingremover.properties` (Fabric).

## Behaviour decisions

- Mending-only books become plain books (what their released NeoForge 1.21 jar does).
- Mending stays registered on 1.20.1 and is blocked at every source (their old jar unregistered it).
- Loot: excluded from the random enchantment pools, plus a safety net on every loot table output.
- The inventory scan on each damage event is dropped; login, every 200 ticks, menu open and XP pickup remain.

## Order of work

1. `core` + unit tests. 2. `common` + 26.x jars (existing harness). 3. 1.21 NeoForge and Fabric. 4. Forge 1.20.
5. Self test every claimed version: all option combinations, plus a boot that reads a non-default config file.
6. README, dist jars, client-side checklist for Ryan.
