package com.techmonkey.lootkeeper.client;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import it.unimi.dsi.fastutil.ints.Int2BooleanMap;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

/**
 * This player's markers: which loot containers nearby they have and haven't looted. Filled from the
 * server's marker packets; forgotten when chunks unload or the block or entity is gone.
 */
public final class ClientMarkers {
    /** Loot chests and shulker boxes you haven't opened: warm gold. Once opened they look normal. */
    public static final int UNLOOTED_TINT = 0xFFFFD36B;
    public static final int NO_TINT = -1;

    /** Packed light for "fully lit", whatever the light around it. */
    public static final int FULL_BRIGHT = LightCoordsUtil.pack(15, 15);

    private static final Long2BooleanMap BLOCKS = new Long2BooleanOpenHashMap();
    /** The unlooted ones from BLOCKS, readable from chunk-building threads. */
    private static final Set<Long> GLOWING = ConcurrentHashMap.newKeySet();
    static final Int2BooleanMap ENTITIES = new Int2BooleanOpenHashMap();

    private ClientMarkers() {
    }

    public static int tintFor(BlockPos pos) {
        return glows(pos) ? UNLOOTED_TINT : NO_TINT;
    }

    /** Whether this player still has loot to take from the block here. Safe on any thread. */
    public static boolean glows(BlockPos pos) {
        return !GLOWING.isEmpty() && GLOWING.contains(pos.asLong());
    }

    public static boolean glows(Entity entity) {
        int id = entity.getId();
        return ENTITIES.containsKey(id) && !ENTITIES.get(id);
    }

    static void markBlock(long key, boolean looted) {
        BLOCKS.put(key, looted);
        if (looted ? GLOWING.remove(key) : GLOWING.add(key)) {
            redraw(key);
        }
    }

    static void forgetGone(ClientLevel level) {
        BLOCKS.keySet().removeIf((long key) -> {
            if (level.getBlockEntity(BlockPos.of(key)) != null) {
                return false;
            }
            if (GLOWING.remove(key)) {
                redraw(key);
            }
            return true;
        });
        ENTITIES.keySet().removeIf((int id) -> level.getEntity(id) == null);
    }

    /** Rebuilds the chunk section, since block models are baked into it. */
    private static void redraw(long key) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            int x = SectionPos.blockToSectionCoord(BlockPos.getX(key));
            int y = SectionPos.blockToSectionCoord(BlockPos.getY(key));
            int z = SectionPos.blockToSectionCoord(BlockPos.getZ(key));
            level.setSectionRangeDirty(x, y, z, x, y, z);
        }
    }

    static void forgetChunk(ChunkPos chunk) {
        BLOCKS.keySet().removeIf((long key) -> {
            boolean inChunk = (BlockPos.getX(key) >> 4) == chunk.x() && (BlockPos.getZ(key) >> 4) == chunk.z();
            if (inChunk) {
                GLOWING.remove(key);
            }
            return inChunk;
        });
    }

    static void clear() {
        BLOCKS.clear();
        GLOWING.clear();
        ENTITIES.clear();
    }
}
