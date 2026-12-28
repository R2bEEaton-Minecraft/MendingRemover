# Real-client check (for Ryan)

Nothing has been run in a real game client; all testing was on dedicated servers. These are the parts only a client can show.
A creative world with cheats is enough. Do it on at least Forge 1.20.1 (their biggest platform), then one NeoForge and one Fabric jar.

With the default config:

1. The game starts, and Mods (Forge/NeoForge, or Mod Menu) lists MendingRemover 2.0.0 with its icon and the four authors.
2. Creative inventory, search "mending": no Mending book.
3. Hold an iron sword, `/enchant @s mending`. The sword should not glint, and the enchantment should be gone within 10 seconds.
4. `/enchant @s sharpness` on another sword still glints and stays (control).
5. Place a lectern next to a villager and look at a few librarians' books: no Mending.

Then set `keepExistingMending=true` (restart):

6. `/enchant @s mending` on a damaged sword: it keeps the glint and XP repairs it (`/summon experience_orb ~ ~ ~ {Value:100}`).
7. Anvil: that Mending sword plus an iron ingot still repairs it. A `/give` Mending book plus a clean sword gives no result.

Then `keepExistingMending=false`, `allowedItems` = elytra (restart):

8. `/enchant @s mending` on an elytra stays. On a sword it disappears.

Config files: `config/mendingremover-common.toml` (Forge, NeoForge), `config/mendingremover.properties` (Fabric).
On Fabric write `allowedItems=elytra`; on Forge/NeoForge write `allowedItems = "elytra"`.

Multiplayer note: the glint and the creative list are drawn by the client, which reads its own config file.
