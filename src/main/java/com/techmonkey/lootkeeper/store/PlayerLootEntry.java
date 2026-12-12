package com.techmonkey.lootkeeper.store;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.techmonkey.lootkeeper.core.LootContainer;

/**
 * One loot container's per-player copies: player to their copy. A player with a copy has opened it;
 * for pots and suspicious blocks an empty copy means they have claimed their find. From SlashLoot
 * (CC-BY-4.0).
 */
public class PlayerLootEntry {
    private final Runnable onDirty;
    private final Map<UUID, LootContainer> perPlayer = new HashMap<>();

    public PlayerLootEntry(Runnable onDirty) {
        this.onDirty = onDirty;
    }

    public LootContainer newContainer(int slots) {
        return new LootContainer(Math.max(1, slots), onDirty);
    }

    public LootContainer get(UUID player) {
        return perPlayer.get(player);
    }

    public LootContainer put(UUID player, LootContainer container) {
        perPlayer.put(player, container);
        return container;
    }

    public boolean removePlayer(UUID player) {
        return perPlayer.remove(player) != null;
    }

    public int playerCount() {
        return perPlayer.size();
    }

    public Map<UUID, LootContainer> entries() {
        return Collections.unmodifiableMap(perPlayer);
    }
}
