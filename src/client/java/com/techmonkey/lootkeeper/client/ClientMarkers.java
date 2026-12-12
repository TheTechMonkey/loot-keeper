package com.techmonkey.lootkeeper.client;

import it.unimi.dsi.fastutil.ints.Int2BooleanMap;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

/**
 * This player's markers: which loot containers nearby they have and haven't looted. Filled from the
 * server's marker packets; forgotten when chunks unload or the block or entity is gone.
 */
public final class ClientMarkers {
    /** Loot chests and shulker boxes you haven't opened: warm gold. Once opened they look normal. */
    public static final int UNLOOTED_TINT = 0xFFFFD36B;
    public static final int NO_TINT = -1;

    static final Long2BooleanMap BLOCKS = new Long2BooleanOpenHashMap();
    static final Int2BooleanMap ENTITIES = new Int2BooleanOpenHashMap();

    private ClientMarkers() {
    }

    public static int tintFor(BlockPos pos) {
        long key = pos.asLong();
        if (!BLOCKS.containsKey(key)) {
            return NO_TINT;
        }
        return BLOCKS.get(key) ? NO_TINT : UNLOOTED_TINT;
    }

    static void forgetChunk(ChunkPos chunk) {
        BLOCKS.keySet().removeIf((long key) -> {
            BlockPos pos = BlockPos.of(key);
            return (pos.getX() >> 4) == chunk.x() && (pos.getZ() >> 4) == chunk.z();
        });
    }

    static void clear() {
        BLOCKS.clear();
        ENTITIES.clear();
    }
}
