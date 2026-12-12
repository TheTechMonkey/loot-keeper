# Attribution

Loot Keeper is a modified version of **SlashLoot** by **The Block Academy**
(https://github.com/slashdaemon/SlashLoot), used under the
[Creative Commons Attribution 4.0 International License (CC-BY-4.0)](https://creativecommons.org/licenses/by/4.0/).
Loot Keeper is released under the same license. SlashLoot and The Block Academy do not endorse this version.

## Changes from SlashLoot 0.6.0

- Fabric only, for Minecraft 26.4. The NeoForge and Forge builds, the multi-version build bands and the loader abstraction are gone.
- Renamed to Loot Keeper (mod id `lootkeeper`, command `/lootkeeper`, config `config/lootkeeper.json`, save data `lootkeeper`).
- No advancement trigger: opening a loot container no longer fires `player_generates_container_loot`.
- Removed the import of loot data from other per-player loot mods, the pre-rename save and config migration, and the Cobblemon gilded chest support.
- Added per-player loot for suspicious sand and gravel, and for dispensers and droppers that generate with loot.
- Added break protection: loot containers can't be mined normally; sneaking breaks one and drops only your own loot. Explosions leave them standing.
- Added a looted marker: loot chests and shulker boxes are tinted gold until you open them, and containers you haven't looted give off sparkles. Trial chamber vaults sparkle until you've claimed them. Players install the mod for this; the marker is drawn on each player's own game.
- The open animation is always passed to the real container (the `delegateContainerAnimation` and `playOpenCloseSounds` options are gone).
