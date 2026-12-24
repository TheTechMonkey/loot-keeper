# Loot Keeper

A Fabric mod for Minecraft 26.4. Every player gets their own loot from naturally generated containers, nobody can break a loot container out from under everyone else, and each player can see which ones they've already looted.

Loot Keeper is based on [SlashLoot](https://github.com/slashdaemon/SlashLoot) by The Block Academy, used under CC-BY-4.0. See [NOTICE.md](NOTICE.md) for what changed.

## Per-player loot

The first time you open a loot container, you get your own roll of its loot table. Other players get their own. Close it with items left inside and they're still there next time.

- **Chests, trapped chests, barrels and shulker boxes:** you get your own copy. Double chests show both halves as usual.
- **Chest minecarts, hopper minecarts and chest boats:** your own copy, same as chests.
- **Dispensers and droppers:** your own copy. If a trap fires one with redstone, it shoots the shared loot like vanilla, and from then on it's an ordinary dispenser.
- **Decorated pots:** hitting one, or right-clicking it with an empty hand, drops your find once. The pot stays for everyone else.
- **Suspicious sand and gravel:** brushing gives you your own find, and the block stays suspicious so others can brush it too.
- **Trial chamber vaults** are already per-player in vanilla. Loot Keeper only adds the marker.

Containers you place yourself are never touched. Hoppers can't pull from loot containers, since each player's loot only exists when they open it.

## Break protection

- Mining a loot container normally is refused with a message.
- Sneaking breaks it, and only your own loot drops (rolled on the spot if you never opened it). Everyone else's share is gone with it, so it takes a deliberate sneak.
- Pots are claimed by hitting them, so hitting one claims your find and the pot stays unless you sneak.
- Explosions leave loot containers standing.
- Creative mode is never blocked.

## Looted marker

- **Anything you haven't looted yet glows**, drawn at full brightness however dark it is: chests, barrels, shulker boxes, dispensers, pots, suspicious sand and gravel, loot minecarts and boats, and vaults you haven't claimed. It looks normal once you've looted it.
- **Loot chests and shulker boxes** are also tinted gold until you open them.

The marker is per player: you see your own state, not anyone else's.

## Install

Install on the server and on every player's game. The loot works from the server alone; the marker needs the client.

## Commands

Operators only:

- `/lootkeeper forget here`, `forget at <pos>`: everyone's loot at that container rolls fresh next time.
- `/lootkeeper forget player <player>`: that player's loot everywhere rolls fresh.
- `/lootkeeper forget all`: everything in this dimension.
- `/lootkeeper prune`: drop saved loot for containers that are gone.
- `/lootkeeper stats`, `/lootkeeper reload`.

## Config

`config/lootkeeper.json`: turn off pots, suspicious blocks, dispensers, break or explosion protection; block dimensions or loot tables (they go back to vanilla shared loot); debug logging.

## License

[CC-BY-4.0](LICENSE), like SlashLoot. Loot Keeper copyright TechMonkey; SlashLoot copyright The Block Academy.
