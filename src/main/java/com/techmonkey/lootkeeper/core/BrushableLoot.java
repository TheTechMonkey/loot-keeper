package com.techmonkey.lootkeeper.core;

import org.jspecify.annotations.Nullable;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

/** Added to suspicious sand and gravel: the loot table they were generated with, which Loot Keeper never clears. */
public interface BrushableLoot {
    @Nullable ResourceKey<LootTable> lootkeeper$lootTable();

    long lootkeeper$lootSeed();
}
