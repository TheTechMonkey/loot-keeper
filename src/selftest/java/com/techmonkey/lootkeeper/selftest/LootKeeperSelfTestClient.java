package com.techmonkey.lootkeeper.selftest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import com.techmonkey.lootkeeper.LootKeeper;

/**
 * Dev-only: once the showcase row exists, takes screenshots of it (into run/screenshots) and closes.
 * Left to right: unopened loot chest, opened loot chest, unopened loot shulker box, unopened loot
 * barrel, plain chest.
 */
public final class LootKeeperSelfTestClient implements ClientModInitializer {
    private int ticksInWorld;

    @Override
    public void onInitializeClient() {
        if (LootKeeperSelfTest.MODE.equals("client")) {
            ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        }
    }

    private void tick(Minecraft client) {
        if (client.player == null || client.level == null || client.getSingleplayerServer() == null) {
            return;
        }
        ticksInWorld++;
        MinecraftServer server = client.getSingleplayerServer();
        BlockPos s = LootKeeperSelfTest.SHOWCASE;
        if (ticksInWorld == 150) {
            command(server, "time set noon");
            command(server, "weather clear");
            command(server, "gamemode spectator @a");
            command(server, String.format("tp @a %.1f %.1f %.1f 0 35", s.getX() + 4.5, s.getY() + 2.5, s.getZ() - 4.5));
        }
        if (ticksInWorld == 300) {
            shot(client, "lootkeeper-row.png");
        }
        if (ticksInWorld == 310) {
            command(server, String.format("tp @a %.2f %.2f %.2f 0 40", s.getX() + 1.5, s.getY() + 1.6, s.getZ() - 1.8));
        }
        if (ticksInWorld == 420) {
            shot(client, "lootkeeper-chests.png");
        }
        if (ticksInWorld == 440) {
            LootKeeper.LOGGER.info("SELFTEST client done");
            client.stop();
        }
    }

    private static void command(MinecraftServer server, String command) {
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
    }

    private static void shot(Minecraft client, String name) {
        Screenshot.grab(client.gameDirectory, name, client.gameRenderer.mainRenderTarget(), 1,
                message -> LootKeeper.LOGGER.info("SELFTEST screenshot: {}", message.getString()));
    }
}
