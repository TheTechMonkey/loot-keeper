package com.techmonkey.lootkeeper.core;

import java.util.LinkedHashMap;
import java.util.Map;

import com.techmonkey.lootkeeper.LootKeeper;
import com.techmonkey.lootkeeper.config.LootKeeperConfig;

/**
 * Opt-in decision logging ({@code "debugLogging": true}). Hoppers ask about a container every few
 * ticks, so a repeated identical line is skipped. From SlashLoot (CC-BY-4.0).
 */
public final class DebugLog {
    private static final int MAX_TRACKED = 512;
    private static final Map<String, String> LAST_LINE = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
            return size() > MAX_TRACKED;
        }
    };

    private DebugLog() {
    }

    public static boolean enabled() {
        return LootKeeperConfig.get().debugLogging;
    }

    public static void decision(String key, String line) {
        if (!enabled()) {
            return;
        }
        synchronized (LAST_LINE) {
            if (line.equals(LAST_LINE.put(key, line))) {
                return;
            }
        }
        LootKeeper.LOGGER.info("{}", line);
    }

    public static void action(String line) {
        if (enabled()) {
            LootKeeper.LOGGER.info("{}", line);
        }
    }

    public static void reset() {
        synchronized (LAST_LINE) {
            LAST_LINE.clear();
        }
    }
}
