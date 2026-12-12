package com.techmonkey.lootkeeper.handler;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import com.techmonkey.lootkeeper.config.LootKeeperConfig;
import com.techmonkey.lootkeeper.core.DebugLog;
import com.techmonkey.lootkeeper.core.Handling;
import com.techmonkey.lootkeeper.store.LootKeeperState;

/**
 * Keeps the save from growing forever: drops saved copies whose container is gone. Player breaks are
 * re-checked on the next tick, destroyed minecarts are handled by a mixin, and a slow background sweep
 * catches everything else. From SlashLoot (CC-BY-4.0).
 */
public final class CleanupHandler {
    private static final Map<ResourceKey<Level>, Deque<Long>> PENDING = new HashMap<>();
    private static int tickCounter;
    private static int totalPruned;

    private CleanupHandler() {
    }

    public static void onBlockBroken(ServerLevel level, BlockPos pos) {
        if (!LootKeeperConfig.get().cleanupOnBreak || !LootKeeperState.get(level).hasBlockEntry(pos.asLong())) {
            return;
        }
        PENDING.computeIfAbsent(level.dimension(), key -> new ArrayDeque<>()).addFirst(pos.asLong());
    }

    public static void onEntityDestroyed(ServerLevel level, UUID entityId) {
        if (!LootKeeperConfig.get().cleanupOnBreak) {
            return;
        }
        LootKeeperState store = LootKeeperState.get(level);
        if (store.hasEntityEntry(entityId)) {
            store.forgetEntity(entityId);
            DebugLog.action("[Loot Keeper] forgot loot for destroyed entity " + entityId);
        }
    }

    public static void onServerTick(MinecraftServer server) {
        LootKeeperConfig config = LootKeeperConfig.get();
        tickCounter++;
        boolean startNewPass = config.pruneIntervalTicks > 0 && tickCounter % config.pruneIntervalTicks == 0;
        for (ServerLevel level : server.getAllLevels()) {
            Deque<Long> queue = PENDING.get(level.dimension());
            if (startNewPass && (queue == null || queue.isEmpty())) {
                long[] keys = LootKeeperState.get(level).blockKeys();
                if (keys.length == 0) {
                    continue;
                }
                queue = new ArrayDeque<>(keys.length);
                for (long key : keys) {
                    queue.add(key);
                }
                PENDING.put(level.dimension(), queue);
            }
            if (queue != null && !queue.isEmpty()) {
                drain(level, queue, config.pruneBatchSize);
            }
        }
    }

    private static void drain(ServerLevel level, Deque<Long> queue, int budget) {
        LootKeeperState store = LootKeeperState.get(level);
        for (int i = 0; i < budget && !queue.isEmpty(); i++) {
            long packed = queue.poll();
            BlockPos pos = BlockPos.of(packed);
            if (!level.isLoaded(pos) || Handling.stillPhysicallyPresent(level, pos, level.getBlockEntity(pos))) {
                continue;
            }
            store.forgetBlock(packed);
            totalPruned++;
        }
    }

    /** A full sweep of one dimension, for {@code /lootkeeper prune}. */
    public static int pruneNow(ServerLevel level) {
        LootKeeperState store = LootKeeperState.get(level);
        int removed = 0;
        for (long packed : store.blockKeys()) {
            BlockPos pos = BlockPos.of(packed);
            if (level.isLoaded(pos) && !Handling.stillPhysicallyPresent(level, pos, level.getBlockEntity(pos))) {
                store.forgetBlock(packed);
                removed++;
            }
        }
        PENDING.remove(level.dimension());
        totalPruned += removed;
        return removed;
    }

    public static int totalPruned() {
        return totalPruned;
    }
}
