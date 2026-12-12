package com.techmonkey.lootkeeper.client;

/** Added to chest and shulker box render states: the loot tint to draw with, or -1 for none. */
public interface LootTintState {
    int lootkeeper$tint();

    void lootkeeper$setTint(int tint);
}
