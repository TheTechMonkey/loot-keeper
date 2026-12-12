package com.techmonkey.lootkeeper.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import com.techmonkey.lootkeeper.LootKeeper;
import com.techmonkey.lootkeeper.core.DebugLog;

/**
 * {@code config/lootkeeper.json}. Every field has a safe default, and missing or unknown keys are
 * fine. From SlashLoot (CC-BY-4.0), with the new kinds and protections added.
 */
public final class LootKeeperConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static LootKeeperConfig instance = new LootKeeperConfig();
    private static Path path;

    /** False turns Loot Keeper off: every container behaves like vanilla. */
    public boolean enabled = true;

    /** Dimensions (e.g. {@code minecraft:the_nether}) left to vanilla shared loot. */
    public Set<String> dimensionBlocklist = new HashSet<>();

    /** Loot tables (e.g. {@code minecraft:chests/buried_treasure}) left to vanilla shared loot. */
    public Set<String> lootTableBlocklist = new HashSet<>();

    /** Per-player decorated pots: hitting one drops your own find, and the pot stays for everyone else. */
    public boolean instancePots = true;

    /** Per-player suspicious sand and gravel: brushing gives your own find, and the block stays for everyone else. */
    public boolean instanceSuspiciousBlocks = true;

    /** Per-player dispensers and droppers that generate with loot. A trap firing them uses the shared loot, as in vanilla. */
    public boolean instanceDispensers = true;

    /** Loot containers can't be mined normally. Sneaking breaks one and drops only your own loot. Creative mode is never blocked. */
    public boolean breakProtection = true;

    /** Explosions leave loot containers standing. */
    public boolean explosionProtection = true;

    /** Drop the saved copies when a loot container is broken. */
    public boolean cleanupOnBreak = true;

    /** Ticks between checks for saved copies whose container is gone (TNT, pistons, edits). 0 turns it off. */
    public int pruneIntervalTicks = 6000;

    /** Saved positions checked per tick during that sweep. */
    public int pruneBatchSize = 256;

    /** Log every per-player or vanilla decision. */
    public boolean debugLogging = false;

    public static LootKeeperConfig get() {
        return instance;
    }

    public static void load(Path configDir) {
        path = configDir.resolve("lootkeeper.json");
        reload();
    }

    public static void reload() {
        if (path == null) {
            return;
        }
        try {
            if (Files.exists(path)) {
                LootKeeperConfig loaded = GSON.fromJson(Files.readString(path), LootKeeperConfig.class);
                instance = loaded == null ? new LootKeeperConfig() : loaded.withDefaults();
            } else {
                instance = new LootKeeperConfig();
            }
            // Write back so new options show up in an older file.
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(instance));
        } catch (IOException | RuntimeException e) {
            LootKeeper.LOGGER.warn("Couldn't read lootkeeper.json, using defaults", e);
            instance = new LootKeeperConfig();
        }
        DebugLog.reset();
    }

    private LootKeeperConfig withDefaults() {
        if (dimensionBlocklist == null) {
            dimensionBlocklist = new HashSet<>();
        }
        if (lootTableBlocklist == null) {
            lootTableBlocklist = new HashSet<>();
        }
        if (pruneBatchSize <= 0) {
            pruneBatchSize = 256;
        }
        return this;
    }

    public boolean isDimensionBlocked(String dimensionId) {
        return dimensionBlocklist.contains(dimensionId);
    }

    public boolean isLootTableBlocked(String lootTableId) {
        return lootTableBlocklist.contains(lootTableId);
    }
}
