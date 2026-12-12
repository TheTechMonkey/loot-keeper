package com.techmonkey.lootkeeper.core;

import java.util.UUID;

/**
 * Per-player loot seed: same player and same container give the same loot, different players get
 * different loot. From SlashLoot (CC-BY-4.0).
 */
public final class SeedDeriver {
    private SeedDeriver() {
    }

    public static long derive(long containerSeed, UUID player) {
        return containerSeed ^ player.getMostSignificantBits() ^ Long.rotateLeft(player.getLeastSignificantBits(), 17);
    }
}
